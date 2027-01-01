package com.epopeya.padel

import com.epopeya.padel.model.*
import com.epopeya.padel.sync.LocalTeamEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalTeamEngineTest {

    @Test
    fun aplicaMutacionesOfflineYRecalculaEstadisticasYEstados() {
        val capitan = JugadorDto(
            id = "cap-1",
            equipoId = "eq-1",
            nombre = "Carlos",
            apellidos = "Capitan",
            fechaNacimiento = "1992-01-10",
            posicion = Posicion.REVES,
            rol = Rol.CAPITAN,
            codigoAcceso = "EPOP-CAP1"
        )
        var snap = TeamSnapshotResponse(
            jugadorActual = capitan,
            equipo = EquipoDto(id = "eq-1", nombre = "EPOPEYA"),
            jugadores = listOf(capitan)
        )

        // 1. Alta jugador offline
        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-1",
                tipo = TipoMutacion.CREAR_JUGADOR,
                jugador = JugadorPayload(
                    id = "jug-2",
                    nombre = "Laura",
                    apellidos = "Drive",
                    fechaNacimiento = "1996-06-20",
                    posicion = Posicion.DRIVE
                )
            )
        )
        assertEquals(2, snap.jugadores.size)
        val laura = snap.jugadores.first { it.id == "jug-2" }
        assertTrue(!laura.codigoAcceso.isNullOrBlank())

        // 2. Crear jornada con 3 partidos y convocar pareja en Partido 1
        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-2",
                tipo = TipoMutacion.CREAR_JORNADA,
                jornada = JornadaPayload(
                    id = "jor-1",
                    numero = 1,
                    equipoLocal = "EPOPEYA",
                    rival = "Padel Sur",
                    esLocal = true,
                    partidos = listOf(
                        PartidoCreatePayload("p-1", "c-1", 1, "Pista 1", "2027-01-15T19:00", "cap-1", "jug-2"),
                        PartidoCreatePayload("p-2", "c-2", 2, "Pista 2", "2027-01-15T19:00", null, null),
                        PartidoCreatePayload("p-3", "c-3", 3, "Pista 3", "2027-01-15T20:30", null, null)
                    )
                )
            )
        )
        assertEquals(3, snap.jornadas.first().partidos.size)

        // 3. Confirmar asistencia (apuntarse) y cancelar (borrarse)
        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-3",
                tipo = TipoMutacion.CONFIRMAR_CONVOCATORIA,
                confirmarConvocatoria = ConfirmarConvocatoriaPayload("p-1", 2, true)
            )
        )
        assertEquals("jug-2", snap.jornadas.first().partidos.first().jugadorLocal2Id)

        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-4",
                tipo = TipoMutacion.CONFIRMAR_CONVOCATORIA,
                confirmarConvocatoria = ConfirmarConvocatoriaPayload("p-1", 2, false)
            )
        )
        assertNull(snap.jornadas.first().partidos.first().jugadorLocal2Id)

        // 4. Volver a confirmar y registrar resultado -> verifica estadísticas
        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-5",
                tipo = TipoMutacion.CONFIRMAR_CONVOCATORIA,
                confirmarConvocatoria = ConfirmarConvocatoriaPayload("p-1", 2, true)
            )
        )
        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-6",
                tipo = TipoMutacion.REGISTRAR_RESULTADO,
                resultado = ResultadoPayload("p-1", "6-2 6-4", true)
            )
        )
        assertEquals(EstadoJornada.EN_JUEGO, snap.jornadas.first().estado)
        val lauraActualizada = snap.jugadores.first { it.id == "jug-2" }
        assertEquals(1, lauraActualizada.estadistica.vecesConvocado)
        assertEquals(1, lauraActualizada.estadistica.partidosGanados)
        assertEquals(2, lauraActualizada.estadistica.setGanados)
        assertEquals(12, lauraActualizada.estadistica.juegosGanados)

        // 5. Registrar incidencia por lluvia en nueva jornada de calendario y resolverla al finalizar
        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-7",
                tipo = TipoMutacion.CREAR_JORNADA,
                jornada = JornadaPayload(
                    id = "jor-2",
                    temporada = "2026/2027",
                    numero = 2,
                    rival = "Club Lluvia",
                    esLocal = false,
                    fechaInicioRango = "2027-01-22",
                    fechaFinRango = "2027-01-24"
                )
            )
        )
        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-8",
                tipo = TipoMutacion.GESTIONAR_INCIDENCIA_JORNADA,
                incidenciaJornada = IncidenciaJornadaPayload(
                    jornadaId = "jor-2",
                    activa = true,
                    motivoIncidencia = "Suspendido por lluvia",
                    nuevaFechaHoraElegida = "2027-02-07T11:00"
                )
            )
        )
        val jor2ConLluvia = snap.jornadas.first { it.id == "jor-2" }
        assertTrue(jor2ConLluvia.tieneIncidenciaPendiente)
        assertEquals(EstadoJornada.APLAZADA, jor2ConLluvia.estado)
        assertEquals("Suspendido por lluvia", jor2ConLluvia.motivoIncidencia)

        // 6. Ceder la capitanía a Laura: Carlos pasa a JUGADOR y Laura pasa a CAPITAN
        snap = LocalTeamEngine.applyMutation(
            snap,
            SyncMutationDto(
                mutationId = "m-9",
                tipo = TipoMutacion.CEDER_CAPITANIA,
                targetId = "jug-2"
            )
        )
        assertEquals(Rol.JUGADOR, snap.jugadorActual.rol)
        assertEquals(Rol.JUGADOR, snap.jugadores.first { it.id == "cap-1" }.rol)
        val lauraNuevaCapitana = snap.jugadores.first { it.id == "jug-2" }
        assertEquals(Rol.CAPITAN, lauraNuevaCapitana.rol)
        assertNull(lauraNuevaCapitana.codigoAcceso)
    }
}
