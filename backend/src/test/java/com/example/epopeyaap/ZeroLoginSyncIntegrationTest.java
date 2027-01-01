package com.example.epopeyaap;

import com.example.epopeyaap.dto.*;
import com.example.epopeyaap.dto.SyncPushRequest.*;
import com.example.epopeyaap.enums.*;
import com.example.epopeyaap.model.entity.Jugador;
import com.example.epopeyaap.repository.JugadorRepository;
import com.example.epopeyaap.service.OnboardingService;
import com.example.epopeyaap.service.SnapshotService;
import com.example.epopeyaap.service.SyncService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ZeroLoginSyncIntegrationTest {

    @Autowired
    private OnboardingService onboardingService;

    @Autowired
    private SyncService syncService;

    @Autowired
    private SnapshotService snapshotService;

    @Autowired
    private JugadorRepository jugadorRepository;

    private SyncMutationDto mut(TipoMutacion tipo) {
        return new SyncMutationDto(
                UUID.randomUUID(), tipo, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null
        );
    }

    @Test
    void flujoCompletoZeroLoginOfflineSyncCalendarioIncidenciasYAislamiento() {
        // 1. Capitán crea el equipo EPOPEYA
        TeamSnapshotResponse altaEquipo = onboardingService.crearEquipo(new CrearEquipoRequest(
                null,
                "EPOPEYA",
                "https://liga-padel.example.com",
                null,
                "Carlos",
                "Capitán",
                LocalDate.now().minusYears(34).minusDays(10).toString(),
                Posicion.REVES
        ));

        assertEquals("EPOPEYA", altaEquipo.equipo().nombre());
        assertEquals(Rol.CAPITAN, altaEquipo.jugadorActual().rol());
        assertEquals(34, altaEquipo.jugadorActual().edad());
        String codigoCapitan = altaEquipo.jugadorActual().codigoAcceso();
        assertNotNull(codigoCapitan);
        assertTrue(codigoCapitan.startsWith("EPOP-"));

        Jugador capitanEntity = jugadorRepository.findById(altaEquipo.jugadorActual().id()).orElseThrow();

        // 2. Capitán da de alta 2 jugadores offline
        UUID jugador1Id = UUID.randomUUID();
        UUID jugador2Id = UUID.randomUUID();
        UUID mutCrearJ1 = UUID.randomUUID();
        UUID mutCrearJ2 = UUID.randomUUID();

        SyncPushResponse pushJugadores = syncService.procesarMutaciones(capitanEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        mutCrearJ1, TipoMutacion.CREAR_JUGADOR, null, null,
                        new JugadorPayload(jugador1Id, "Laura", "Drive", "1996-05-15", Posicion.DRIVE, "EPOP-LAU9"),
                        null, null, null, null, null, null, null, null, null, null, null, null
                ),
                new SyncMutationDto(
                        mutCrearJ2, TipoMutacion.CREAR_JUGADOR, null, null,
                        new JugadorPayload(jugador2Id, "Miguel", "Volea", "1994-03-20", Posicion.AMBOS, null),
                        null, null, null, null, null, null, null, null, null, null, null, null
                )
        )));

        assertEquals(2, pushJugadores.appliedMutationIds().size());
        assertTrue(pushJugadores.conflicts().isEmpty());
        assertEquals(3, pushJugadores.snapshot().jugadores().size());

        // Idempotencia
        SyncPushResponse reintentoIdempotente = syncService.procesarMutaciones(capitanEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        mutCrearJ1, TipoMutacion.CREAR_JUGADOR, null, null,
                        new JugadorPayload(jugador1Id, "Laura", "Drive", "1996-05-15", Posicion.DRIVE, "EPOP-LAU9"),
                        null, null, null, null, null, null, null, null, null, null, null, null
                )
        )));
        assertEquals(3, reintentoIdempotente.snapshot().jugadores().size());

        // 3. Laura accede con su código Zero-Login
        TeamSnapshotResponse vistaLaura = onboardingService.accederConCodigo(new AccederConCodigoRequest("epop-lau9"));
        assertEquals(jugador1Id, vistaLaura.jugadorActual().id());
        TeamSnapshotResponse.JugadorDto capitanVistoPorLaura = vistaLaura.jugadores().stream()
                .filter(j -> j.id().equals(capitanEntity.getId()))
                .findFirst().orElseThrow();
        assertNull(capitanVistoPorLaura.codigoAcceso());

        Jugador lauraEntity = jugadorRepository.findById(jugador1Id).orElseThrow();

        // 4. Laura intenta crear jornada -> conflicto sin romper sync
        SyncPushResponse intentoNoAutorizado = syncService.procesarMutaciones(lauraEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CREAR_JORNADA, null, null,
                        null, null,
                        new JornadaPayload(UUID.randomUUID(), "2026/2027", 1, "EPOPEYA", "Rival Club", true, "2027-01-15", "2027-01-17", null, null, null),
                        null, null, null, null, null, null, null, null, null, null
                )
        )));
        assertEquals(1, intentoNoAutorizado.conflicts().size());
        assertEquals(0, intentoNoAutorizado.snapshot().jornadas().size());

        // 5. Capitán crea Jornada 1 con rango de calendario de temporada y convoca jugadores
        UUID jornada1Id = UUID.randomUUID();
        UUID partido1Id = UUID.randomUUID();
        UUID partido2Id = UUID.randomUUID();
        UUID partido3Id = UUID.randomUUID();

        syncService.procesarMutaciones(capitanEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CREAR_JORNADA, null, null,
                        null, null,
                        new JornadaPayload(
                                jornada1Id, "2026/2027", 1, "EPOPEYA", "Club Padel Sur", true,
                                "2027-01-15", "2027-01-17", "2027-01-17T10:00", "2027-01-15T20:00",
                                List.of(
                                        new PartidoCreatePayload(partido1Id, UUID.randomUUID(), 1, "Pista Central", "2027-01-17T10:00", capitanEntity.getId(), jugador1Id),
                                        new PartidoCreatePayload(partido2Id, UUID.randomUUID(), 2, "Pista 2", "2027-01-17T10:00", jugador2Id, null),
                                        new PartidoCreatePayload(partido3Id, UUID.randomUUID(), 3, "Pista 3", "2027-01-17T11:30", null, null)
                                )
                        ),
                        null, null, null, null, null, null, null, null, null, null
                )
        )));

        // 5b. Capitán registra incidencia por lluvia en Jornada 1 y verifica que pasa a APLAZADA con motivo
        SyncPushResponse conLluvia = syncService.procesarMutaciones(capitanEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.GESTIONAR_INCIDENCIA_JORNADA, null, null,
                        null, null, null, null,
                        new IncidenciaJornadaPayload(jornada1Id, true, "Suspendido por lluvia", "2027-01-31T10:00"),
                        null, null, null, null, null, null, null, null
                )
        )));
        TeamSnapshotResponse.JornadaDto j1Aplazada = conLluvia.snapshot().jornadas().get(0);
        assertEquals(EstadoJornada.APLAZADA, j1Aplazada.estado());
        assertEquals("Suspendido por lluvia", j1Aplazada.motivoIncidencia());
        assertEquals("2027-01-15", j1Aplazada.fechaInicioRango());

        // 6. Laura responde disponibilidad SÍ, confirma convocatoria y se registran los 3 resultados -> pasa a FINALIZADA limpiando incidencia
        syncService.procesarMutaciones(lauraEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.RESPONDER_DISPONIBILIDAD, null, null,
                        null, null, null, null, null, null, null, null, null,
                        new DisponibilidadPayload(UUID.randomUUID(), jornada1Id, jugador1Id, true),
                        null, null, null
                ),
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CONFIRMAR_CONVOCATORIA, null, null,
                        null, null, null, null, null, null,
                        new ConfirmarConvocatoriaPayload(partido1Id, 2, true),
                        null, null, null, null, null, null
                )
        )));

        SyncPushResponse cierreJornada = syncService.procesarMutaciones(capitanEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CONFIRMAR_CONVOCATORIA, null, null,
                        null, null, null, null, null, null,
                        new ConfirmarConvocatoriaPayload(partido1Id, 1, true),
                        null, null, null, null, null, null
                ),
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.REGISTRAR_RESULTADO, null, null,
                        null, null, null, null, null, null, null, null,
                        new ResultadoPayload(partido1Id, "6-3 6-4", true),
                        null, null, null, null
                ),
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.REGISTRAR_RESULTADO, null, null,
                        null, null, null, null, null, null, null, null,
                        new ResultadoPayload(partido2Id, "4-6 2-6", false),
                        null, null, null, null
                ),
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.MARCAR_NO_PRESENTADO, null, partido3Id,
                        null, null, null, null, null, null, null, null, null, null, null, null, null
                )
        )));

        TeamSnapshotResponse.JornadaDto j1Final = cierreJornada.snapshot().jornadas().get(0);
        assertEquals(EstadoJornada.FINALIZADA, j1Final.estado());
        assertNull(j1Final.motivoIncidencia());

        // 7. Votación de fecha para Jornada 2 como visitante
        UUID eleccionId = UUID.randomUUID();
        UUID opcion1Id = UUID.randomUUID();
        UUID opcion2Id = UUID.randomUUID();

        syncService.procesarMutaciones(capitanEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CREAR_ELECCION_FECHA, null, null,
                        null, null, null, null, null, null, null, null, null, null, null,
                        new EleccionFechaPayload(eleccionId, null, 2, "Padel Norte", List.of(
                                new OpcionFechaPayload(opcion1Id, "2027-01-24T11:00"),
                                new OpcionFechaPayload(opcion2Id, "2027-01-24T17:30")
                        )),
                        null
                )
        )));

        syncService.procesarMutaciones(lauraEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.VOTAR_FECHA, null, null,
                        null, null, null, null, null, null, null, null, null, null, null, null,
                        new VotoFechaPayload(UUID.randomUUID(), opcion2Id, true)
                )
        )));
        SyncPushResponse cierreVotacion = syncService.procesarMutaciones(capitanEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CERRAR_ELECCION_FECHA, null, eleccionId,
                        null, null, null, null, null, null, null, null, null, null, null, null, null
                )
        )));

        TeamSnapshotResponse.JornadaDto j2 = cierreVotacion.snapshot().jornadas().stream()
                .filter(j -> j.numero() == 2)
                .findFirst().orElseThrow();
        assertEquals("2027-01-24T17:30", j2.fechaHoraElegida());

        // 8. Aislamiento Multi-Equipo
        TeamSnapshotResponse otroEquipo = onboardingService.crearEquipo(new CrearEquipoRequest(
                null, "TITANES", null, null, "Ana", "Capitana", "1992-08-10", Posicion.DRIVE
        ));
        assertEquals(1, otroEquipo.jugadores().size());
        assertEquals(0, otroEquipo.jornadas().size());
    }
}
