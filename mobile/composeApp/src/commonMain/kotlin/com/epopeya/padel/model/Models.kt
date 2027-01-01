package com.epopeya.padel.model

import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearsUntil
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class Rol {
    CAPITAN,
    JUGADOR
}

@Serializable
enum class Posicion(val etiqueta: String) {
    REVES("Revés"),
    DRIVE("Drive"),
    AMBOS("Ambos")
}

@Serializable
enum class EstadoJornada(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    EN_JUEGO("En juego"),
    FINALIZADA("Finalizada"),
    APLAZADA("Aplazada")
}

@Serializable
enum class EstadoPartido(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    EN_JUEGO("En juego"),
    FINALIZADO("Finalizado"),
    APLAZADO("Aplazado"),
    NO_PRESENTADO("N.P.")
}

@Serializable
enum class TipoMutacion {
    CREAR_JUGADOR,
    ACTUALIZAR_JUGADOR,
    ELIMINAR_JUGADOR,
    CEDER_CAPITANIA,
    ACTUALIZAR_EQUIPO,
    CREAR_JORNADA,
    ACTUALIZAR_CALENDARIO_JORNADA,
    GESTIONAR_INCIDENCIA_JORNADA,
    ELIMINAR_JORNADA,
    ASIGNAR_CONVOCADO,
    CONFIRMAR_CONVOCATORIA,
    ACTUALIZAR_VISITANTES,
    REGISTRAR_RESULTADO,
    MARCAR_NO_PRESENTADO,
    RESPONDER_DISPONIBILIDAD,
    BLOQUEAR_DISPONIBILIDAD,
    CREAR_ELECCION_FECHA,
    VOTAR_FECHA,
    CERRAR_ELECCION_FECHA
}

const val TEMPORADA_DEFECTO = "2026/2027"

@Serializable
data class EstadoOnboardingResponse(
    val equipoId: String,
    val nombreEquipo: String,
    val capitanAsignado: Boolean
)

@Serializable
data class ActivarCapitanInicialRequest(
    val nombre: String,
    val apellidos: String,
    val fechaNacimiento: String,
    val posicion: Posicion
)

@Serializable
data class AccederConCodigoRequest(
    val codigoAcceso: String
)

@Serializable
data class EquipoDto(
    val id: String,
    val nombre: String,
    val urlLigaOficial: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class EstadisticaJugadorDto(
    val vecesDisponible: Int = 0,
    val vecesConvocado: Int = 0,
    val partidosGanados: Int = 0,
    val partidosPerdidos: Int = 0,
    val setGanados: Int = 0,
    val juegosGanados: Int = 0
)

@Serializable
data class JugadorDto(
    val id: String,
    val equipoId: String,
    val nombre: String,
    val apellidos: String,
    val fechaNacimiento: String,
    val edad: Int = 0,
    val posicion: Posicion = Posicion.AMBOS,
    val rol: Rol = Rol.JUGADOR,
    val codigoAcceso: String? = null,
    val eliminado: Boolean = false,
    val estadistica: EstadisticaJugadorDto = EstadisticaJugadorDto(),
    val updatedAt: String? = null
) {
    val nombreCompleto: String get() = "$nombre $apellidos".trim()
    val edadCalculada: Int get() = calcularEdadDesdeIso(fechaNacimiento) ?: edad
}

@Serializable
data class ConvocatoriaDto(
    val id: String,
    val partidoId: String,
    val jugador1Id: String? = null,
    val jugador2Id: String? = null,
    val confirmadoJugador1: Boolean = false,
    val confirmadoJugador2: Boolean = false,
    val updatedAt: String? = null
)

@Serializable
data class PartidoDto(
    val id: String,
    val jornadaId: String,
    val numeroPartido: Int,
    val lugar: String? = null,
    val fechaHora: String? = null,
    val jugadorLocal1Id: String? = null,
    val jugadorLocal2Id: String? = null,
    val parejaVisitante1: String? = null,
    val parejaVisitante2: String? = null,
    val resultado: String? = null,
    val estado: EstadoPartido = EstadoPartido.PENDIENTE,
    val ganado: Boolean? = null,
    val convocatoria: ConvocatoriaDto? = null,
    val updatedAt: String? = null
)

@Serializable
data class JornadaDto(
    val id: String,
    val equipoId: String,
    val temporada: String = TEMPORADA_DEFECTO,
    val numero: Int,
    val equipoLocal: String,
    val rival: String,
    val esLocal: Boolean = true,
    val fechaInicioRango: String? = null,
    val fechaFinRango: String? = null,
    val fechaHoraElegida: String? = null,
    val fechaLimiteEncuesta: String? = null,
    val motivoIncidencia: String? = null,
    val estado: EstadoJornada = EstadoJornada.PENDIENTE,
    val partidos: List<PartidoDto> = emptyList(),
    val updatedAt: String? = null
) {
    val temporadaEfectiva: String get() = temporada.ifBlank { TEMPORADA_DEFECTO }
    val esFinalizada: Boolean get() = estado == EstadoJornada.FINALIZADA
    val tieneIncidenciaPendiente: Boolean
        get() = !esFinalizada && (!motivoIncidencia.isNullOrBlank() || estado == EstadoJornada.APLAZADA)
    val esFuturaPendiente: Boolean get() = !esFinalizada && !tieneIncidenciaPendiente

    val marcadorGlobalPartidos: String
        get() {
            val ganados = partidos.count {
                (it.estado == EstadoPartido.FINALIZADO || it.estado == EstadoPartido.NO_PRESENTADO) && it.ganado == true
            }
            val perdidos = partidos.count {
                (it.estado == EstadoPartido.FINALIZADO || it.estado == EstadoPartido.NO_PRESENTADO) && it.ganado == false
            }
            return "$ganados - $perdidos"
        }
}

@Serializable
data class DisponibilidadDto(
    val id: String,
    val jornadaId: String,
    val jugadorId: String,
    val disponible: Boolean,
    val fechaRespuesta: String? = null,
    val bloqueada: Boolean = false,
    val updatedAt: String? = null
)

@Serializable
data class OpcionFechaDto(
    val id: String,
    val eleccionFechaId: String,
    val fechaHora: String,
    val votantesIds: List<String> = emptyList()
)

@Serializable
data class EleccionFechaDto(
    val id: String,
    val equipoId: String,
    val jornadaId: String,
    val numeroJornada: Int,
    val contrincante: String,
    val cerrada: Boolean = false,
    val opciones: List<OpcionFechaDto> = emptyList(),
    val updatedAt: String? = null
)

@Serializable
data class TeamSnapshotResponse(
    val jugadorActual: JugadorDto,
    val equipo: EquipoDto,
    val jugadores: List<JugadorDto> = emptyList(),
    val jornadas: List<JornadaDto> = emptyList(),
    val disponibilidades: List<DisponibilidadDto> = emptyList(),
    val eleccionesFecha: List<EleccionFechaDto> = emptyList(),
    val serverTimestamp: String? = null
)

// ==================== MUTACIONES DE SINCRONIZACIÓN ====================

@Serializable
data class JugadorPayload(
    val id: String,
    val nombre: String,
    val apellidos: String,
    val fechaNacimiento: String,
    val posicion: Posicion,
    val codigoAcceso: String? = null
)

@Serializable
data class EquipoPayload(
    val nombre: String,
    val urlLigaOficial: String? = null
)

@Serializable
data class PartidoCreatePayload(
    val id: String,
    val convocatoriaId: String,
    val numeroPartido: Int,
    val lugar: String? = null,
    val fechaHora: String? = null,
    val jugador1Id: String? = null,
    val jugador2Id: String? = null
)

@Serializable
data class JornadaPayload(
    val id: String,
    val temporada: String = TEMPORADA_DEFECTO,
    val numero: Int,
    val equipoLocal: String? = null,
    val rival: String,
    val esLocal: Boolean = true,
    val fechaInicioRango: String? = null,
    val fechaFinRango: String? = null,
    val fechaHoraElegida: String? = null,
    val fechaLimiteEncuesta: String? = null,
    val partidos: List<PartidoCreatePayload> = emptyList()
)

@Serializable
data class CalendarioJornadaPayload(
    val jornadaId: String,
    val temporada: String,
    val numero: Int,
    val rival: String,
    val esLocal: Boolean,
    val fechaInicioRango: String? = null,
    val fechaFinRango: String? = null,
    val fechaHoraElegida: String? = null
)

@Serializable
data class IncidenciaJornadaPayload(
    val jornadaId: String,
    val activa: Boolean,
    val motivoIncidencia: String? = null,
    val nuevaFechaHoraElegida: String? = null
)

@Serializable
data class AsignarConvocadoPayload(
    val convocatoriaId: String,
    val partidoId: String,
    val slot: Int,
    val jugadorId: String? = null
)

@Serializable
data class ConfirmarConvocatoriaPayload(
    val partidoId: String,
    val slot: Int,
    val confirmado: Boolean
)

@Serializable
data class VisitantesPayload(
    val partidoId: String,
    val parejaVisitante1: String? = null,
    val parejaVisitante2: String? = null
)

@Serializable
data class ResultadoPayload(
    val partidoId: String,
    val resultado: String,
    val ganado: Boolean
)

@Serializable
data class DisponibilidadPayload(
    val id: String,
    val jornadaId: String,
    val jugadorId: String,
    val disponible: Boolean
)

@Serializable
data class BloquearDisponibilidadPayload(
    val jornadaId: String,
    val bloqueada: Boolean
)

@Serializable
data class OpcionFechaPayload(
    val id: String,
    val fechaHora: String
)

@Serializable
data class EleccionFechaPayload(
    val id: String,
    val jornadaId: String? = null,
    val numeroJornada: Int,
    val contrincante: String,
    val opciones: List<OpcionFechaPayload>
)

@Serializable
data class VotoFechaPayload(
    val id: String,
    val opcionFechaId: String,
    val votado: Boolean
)

@Serializable
data class SyncMutationDto(
    val mutationId: String,
    val tipo: TipoMutacion,
    val clientTimestamp: String? = null,
    val targetId: String? = null,
    val jugador: JugadorPayload? = null,
    val equipo: EquipoPayload? = null,
    val jornada: JornadaPayload? = null,
    val calendarioJornada: CalendarioJornadaPayload? = null,
    val incidenciaJornada: IncidenciaJornadaPayload? = null,
    val asignarConvocado: AsignarConvocadoPayload? = null,
    val confirmarConvocatoria: ConfirmarConvocatoriaPayload? = null,
    val visitantes: VisitantesPayload? = null,
    val resultado: ResultadoPayload? = null,
    val disponibilidad: DisponibilidadPayload? = null,
    val bloquearDisponibilidad: BloquearDisponibilidadPayload? = null,
    val eleccionFecha: EleccionFechaPayload? = null,
    val votoFecha: VotoFechaPayload? = null
)

@Serializable
data class SyncPushRequest(
    val mutations: List<SyncMutationDto>
)

@Serializable
data class SyncConflictDto(
    val mutationId: String,
    val tipo: TipoMutacion,
    val mensaje: String
)

@Serializable
data class SyncPushResponse(
    val appliedMutationIds: List<String> = emptyList(),
    val conflicts: List<SyncConflictDto> = emptyList(),
    val snapshot: TeamSnapshotResponse
)

@Serializable
data class ApiErrorResponse(
    val mensaje: String? = null
)

// ==================== PERSISTENCIA LOCAL OFFLINE ====================

@Serializable
data class StoredSession(
    val codigoAcceso: String,
    val serverBaseUrl: String
)

@Serializable
data class LocalOfflineBundle(
    val session: StoredSession? = null,
    val snapshot: TeamSnapshotResponse? = null,
    val pendingMutations: List<SyncMutationDto> = emptyList(),
    val lastSyncedIso: String? = null
)

// ==================== UTILIDADES DETERMINISTAS ====================

fun calcularEdadDesdeIso(fechaIso: String?): Int? {
    if (fechaIso.isNullOrBlank()) return null
    return try {
        val nacimiento = LocalDate.parse(fechaIso.trim())
        val hoy = Clock.System.todayIn(TimeZone.currentSystemDefault())
        nacimiento.yearsUntil(hoy).coerceAtLeast(0)
    } catch (_: Exception) {
        null
    }
}

fun generarUuidV4(): String {
    val bytes = Random.nextBytes(16)
    bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x40).toByte()
    bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
    val hex = "0123456789abcdef"
    val sb = StringBuilder(36)
    for (i in 0 until 16) {
        if (i == 4 || i == 6 || i == 8 || i == 10) sb.append('-')
        val b = bytes[i].toInt() and 0xFF
        sb.append(hex[b ushr 4])
        sb.append(hex[b and 0x0F])
    }
    return sb.toString()
}

fun generarCodigoJugadorLocal(nombreEquipo: String, existentes: Set<String>): String {
    val limpio = nombreEquipo.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
    val prefijo = (if (limpio.length >= 4) limpio.take(4) else limpio.padEnd(4, 'X'))
    val alfabeto = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    repeat(50) {
        val sufijo = buildString(4) {
            repeat(4) { append(alfabeto[Random.nextInt(alfabeto.length)]) }
        }
        val candidato = "$prefijo-$sufijo"
        if (candidato !in existentes) return candidato
    }
    return "$prefijo-${Random.nextInt(1000, 9999)}"
}

fun formatearFechaHoraLegible(iso: String?): String {
    if (iso.isNullOrBlank()) return "Sin fecha confirmada"
    val clean = iso.trim().replace('T', ' ')
    val partes = clean.split(' ')
    val fechaPartes = partes.firstOrNull()?.split('-')
    val fechaBonita = if (fechaPartes != null && fechaPartes.size == 3) {
        "${fechaPartes[2]}/${fechaPartes[1]}/${fechaPartes[0]}"
    } else {
        partes.firstOrNull() ?: iso
    }
    val hora = partes.getOrNull(1)?.take(5)
    return if (hora != null) "$fechaBonita · $hora" else fechaBonita
}

fun formatearFechaCorta(isoDate: String?): String? {
    if (isoDate.isNullOrBlank()) return null
    val p = isoDate.trim().take(10).split('-')
    return if (p.size == 3) "${p[2]}/${p[1]}/${p[0]}" else isoDate.trim()
}

fun formatearFechasCalendarioJornada(jornada: JornadaDto): String {
    val ini = formatearFechaCorta(jornada.fechaInicioRango)
    val fin = formatearFechaCorta(jornada.fechaFinRango)
    val elegida = jornada.fechaHoraElegida?.takeIf { it.isNotBlank() }?.let { formatearFechaHoraLegible(it) }

    return when {
        ini != null && fin != null && elegida != null -> "Ventana: $ini al $fin · Fijado: $elegida"
        ini != null && fin != null -> if (ini == fin) "Fecha oficial: $ini" else "Del $ini al $fin"
        ini != null && elegida != null -> "Semana $ini · Fijado: $elegida"
        ini != null -> "Fecha prevista: $ini"
        elegida != null -> "Fecha fijada: $elegida"
        else -> "Fechas por asignar en calendario"
    }
}
