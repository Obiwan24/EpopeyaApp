package com.example.epopeyaap;

import com.example.epopeyaap.dto.*;
import com.example.epopeyaap.dto.SyncPushRequest.*;
import com.example.epopeyaap.enums.*;
import com.example.epopeyaap.exception.ForbiddenOperationException;
import com.example.epopeyaap.model.entity.Jugador;
import com.example.epopeyaap.repository.*;
import com.example.epopeyaap.service.OnboardingService;
import com.example.epopeyaap.service.SnapshotService;
import com.example.epopeyaap.service.SyncService;
import org.junit.jupiter.api.BeforeEach;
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

    @Autowired
    private VotoFechaRepository votoFechaRepository;

    @Autowired
    private OpcionFechaRepository opcionFechaRepository;

    @Autowired
    private EleccionFechaRepository eleccionFechaRepository;

    @Autowired
    private DisponibilidadRepository disponibilidadRepository;

    @Autowired
    private ConvocatoriaRepository convocatoriaRepository;

    @Autowired
    private PartidoRepository partidoRepository;

    @Autowired
    private JornadaRepository jornadaRepository;

    @BeforeEach
    void limpiarEstado() {
        votoFechaRepository.deleteAll();
        opcionFechaRepository.deleteAll();
        eleccionFechaRepository.deleteAll();
        disponibilidadRepository.deleteAll();
        convocatoriaRepository.deleteAll();
        partidoRepository.deleteAll();
        jornadaRepository.deleteAll();
        jugadorRepository.deleteAll();
    }

    @Test
    void flujoCompletoAutoCapitanInicialCesionDeCapitaniaYOfflineSync() {
        // 1. Al entregarse la app al cliente, aún no hay capitán
        EstadoOnboardingResponse estadoInicial = onboardingService.obtenerEstadoInicial();
        assertEquals("EPOPEYA", estadoInicial.nombreEquipo());
        assertFalse(estadoInicial.capitanAsignado());

        // 2. El primero en abrir la aplicación recibe automáticamente el rol de CAPITAN
        TeamSnapshotResponse altaPrimerCapitan = onboardingService.activarCapitanInicial(new ActivarCapitanInicialRequest(
                "Carlos",
                "Capitán",
                LocalDate.now().minusYears(34).minusDays(10).toString(),
                Posicion.REVES
        ));

        assertEquals("EPOPEYA", altaPrimerCapitan.equipo().nombre());
        assertEquals(Rol.CAPITAN, altaPrimerCapitan.jugadorActual().rol());
        assertEquals(34, altaPrimerCapitan.jugadorActual().edad());
        assertTrue(onboardingService.obtenerEstadoInicial().capitanAsignado());

        // Si un segundo usuario intenta activar capitanía inicial, se rechaza
        assertThrows(ForbiddenOperationException.class, () ->
                onboardingService.activarCapitanInicial(new ActivarCapitanInicialRequest(
                        "Intruso", "Segundo", "1995-01-01", Posicion.DRIVE
                ))
        );

        Jugador carlosEntity = jugadorRepository.findById(altaPrimerCapitan.jugadorActual().id()).orElseThrow();

        // 3. Carlos (Capitán) da de alta a Laura y Miguel
        UUID lauraId = UUID.randomUUID();
        UUID miguelId = UUID.randomUUID();
        UUID mutCrearLaura = UUID.randomUUID();

        SyncPushResponse pushJugadores = syncService.procesarMutaciones(carlosEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        mutCrearLaura, TipoMutacion.CREAR_JUGADOR, null, null,
                        new JugadorPayload(lauraId, "Laura", "Drive", "1996-05-15", Posicion.DRIVE, "EPOP-LAU9"),
                        null, null, null, null, null, null, null, null, null, null, null, null
                ),
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CREAR_JUGADOR, null, null,
                        new JugadorPayload(miguelId, "Miguel", "Volea", "1994-03-20", Posicion.AMBOS, null),
                        null, null, null, null, null, null, null, null, null, null, null, null
                )
        )));
        assertEquals(3, pushJugadores.snapshot().jugadores().size());

        // Laura accede con su código como JUGADOR
        TeamSnapshotResponse vistaLauraAntes = onboardingService.accederConCodigo(new AccederConCodigoRequest("epop-lau9"));
        assertEquals(Rol.JUGADOR, vistaLauraAntes.jugadorActual().rol());
        assertNull(vistaLauraAntes.jugadores().stream()
                .filter(j -> j.id().equals(carlosEntity.getId()))
                .findFirst().orElseThrow().codigoAcceso());

        // 4. Carlos CEDE LA CAPITANÍA a Laura desde su perfil
        SyncPushResponse trasCeder = syncService.procesarMutaciones(carlosEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CEDER_CAPITANIA, null, lauraId,
                        null, null, null, null, null, null, null, null, null, null, null, null, null
                )
        )));
        assertTrue(trasCeder.conflicts().isEmpty());
        // Carlos pasa automáticamente a JUGADOR y deja de ver los códigos ajenos
        assertEquals(Rol.JUGADOR, trasCeder.snapshot().jugadorActual().rol());
        TeamSnapshotResponse.JugadorDto lauraVistaPorCarlos = trasCeder.snapshot().jugadores().stream()
                .filter(j -> j.id().equals(lauraId))
                .findFirst().orElseThrow();
        assertEquals(Rol.CAPITAN, lauraVistaPorCarlos.rol());
        assertNull(lauraVistaPorCarlos.codigoAcceso());

        // Carlos (ya como JUGADOR) ya NO puede crear jornadas
        Jugador carlosActualizado = jugadorRepository.findById(carlosEntity.getId()).orElseThrow();
        SyncPushResponse intentoCarlosExCapitan = syncService.procesarMutaciones(carlosActualizado, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CREAR_JORNADA, null, null,
                        null, null,
                        new JornadaPayload(UUID.randomUUID(), "2026/2027", 1, "EPOPEYA", "Rival Club", true, "2027-01-15", "2027-01-17", null, null, null),
                        null, null, null, null, null, null, null, null, null, null
                )
        )));
        assertEquals(1, intentoCarlosExCapitan.conflicts().size());

        // 5. Laura (nueva CAPITANA) hereda todas las funciones de capitán: ve códigos, crea jornadas, gestiona lluvia y cierra actas
        TeamSnapshotResponse vistaLauraCapitana = snapshotService.construirSnapshot(lauraId);
        assertEquals(Rol.CAPITAN, vistaLauraCapitana.jugadorActual().rol());
        assertNotNull(vistaLauraCapitana.jugadores().stream()
                .filter(j -> j.id().equals(carlosEntity.getId()))
                .findFirst().orElseThrow().codigoAcceso());

        Jugador lauraCapitanaEntity = jugadorRepository.findById(lauraId).orElseThrow();
        UUID jornada1Id = UUID.randomUUID();
        UUID partido1Id = UUID.randomUUID();
        UUID partido2Id = UUID.randomUUID();
        UUID partido3Id = UUID.randomUUID();

        SyncPushResponse jornadaCreadaPorLaura = syncService.procesarMutaciones(lauraCapitanaEntity, new SyncPushRequest(List.of(
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.CREAR_JORNADA, null, null,
                        null, null,
                        new JornadaPayload(
                                jornada1Id, "2026/2027", 1, "EPOPEYA", "Club Padel Sur", true,
                                "2027-01-15", "2027-01-17", "2027-01-17T10:00", "2027-01-15T20:00",
                                List.of(
                                        new PartidoCreatePayload(partido1Id, UUID.randomUUID(), 1, "Pista Central", "2027-01-17T10:00", carlosEntity.getId(), lauraId),
                                        new PartidoCreatePayload(partido2Id, UUID.randomUUID(), 2, "Pista 2", "2027-01-17T10:00", miguelId, null),
                                        new PartidoCreatePayload(partido3Id, UUID.randomUUID(), 3, "Pista 3", "2027-01-17T11:30", null, null)
                                )
                        ),
                        null, null, null, null, null, null, null, null, null, null
                ),
                new SyncMutationDto(
                        UUID.randomUUID(), TipoMutacion.GESTIONAR_INCIDENCIA_JORNADA, null, null,
                        null, null, null, null,
                        new IncidenciaJornadaPayload(jornada1Id, true, "Suspendido por lluvia", "2027-01-31T10:00"),
                        null, null, null, null, null, null, null, null
                )
        )));

        assertTrue(jornadaCreadaPorLaura.conflicts().isEmpty());
        assertEquals(EstadoJornada.APLAZADA, jornadaCreadaPorLaura.snapshot().jornadas().get(0).estado());
        assertEquals("Suspendido por lluvia", jornadaCreadaPorLaura.snapshot().jornadas().get(0).motivoIncidencia());
    }
}
