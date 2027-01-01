package com.example.epopeyaap.dto;

import com.example.epopeyaap.enums.EstadoJornada;
import com.example.epopeyaap.enums.EstadoPartido;
import com.example.epopeyaap.enums.Posicion;
import com.example.epopeyaap.enums.Rol;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TeamSnapshotResponse(
        JugadorDto jugadorActual,
        EquipoDto equipo,
        List<JugadorDto> jugadores,
        List<JornadaDto> jornadas,
        List<DisponibilidadDto> disponibilidades,
        List<EleccionFechaDto> eleccionesFecha,
        Instant serverTimestamp
) {
    public record EquipoDto(
            UUID id,
            String nombre,
            String urlLigaOficial,
            Instant updatedAt
    ) {
    }

    public record EstadisticaJugadorDto(
            int vecesDisponible,
            int vecesConvocado,
            int partidosGanados,
            int partidosPerdidos,
            int setGanados,
            int juegosGanados
    ) {
    }

    public record JugadorDto(
            UUID id,
            UUID equipoId,
            String nombre,
            String apellidos,
            String fechaNacimiento,
            int edad,
            Posicion posicion,
            Rol rol,
            String codigoAcceso,
            boolean eliminado,
            EstadisticaJugadorDto estadistica,
            Instant updatedAt
    ) {
    }

    public record ConvocatoriaDto(
            UUID id,
            UUID partidoId,
            UUID jugador1Id,
            UUID jugador2Id,
            boolean confirmadoJugador1,
            boolean confirmadoJugador2,
            Instant updatedAt
    ) {
    }

    public record PartidoDto(
            UUID id,
            UUID jornadaId,
            int numeroPartido,
            String lugar,
            String fechaHora,
            UUID jugadorLocal1Id,
            UUID jugadorLocal2Id,
            String parejaVisitante1,
            String parejaVisitante2,
            String resultado,
            EstadoPartido estado,
            Boolean ganado,
            ConvocatoriaDto convocatoria,
            Instant updatedAt
    ) {
    }

    public record JornadaDto(
            UUID id,
            UUID equipoId,
            String temporada,
            int numero,
            String equipoLocal,
            String rival,
            boolean esLocal,
            String fechaInicioRango,
            String fechaFinRango,
            String fechaHoraElegida,
            String fechaLimiteEncuesta,
            String motivoIncidencia,
            EstadoJornada estado,
            List<PartidoDto> partidos,
            Instant updatedAt
    ) {
    }

    public record DisponibilidadDto(
            UUID id,
            UUID jornadaId,
            UUID jugadorId,
            boolean disponible,
            String fechaRespuesta,
            boolean bloqueada,
            Instant updatedAt
    ) {
    }

    public record OpcionFechaDto(
            UUID id,
            UUID eleccionFechaId,
            String fechaHora,
            List<UUID> votantesIds
    ) {
    }

    public record EleccionFechaDto(
            UUID id,
            UUID equipoId,
            UUID jornadaId,
            int numeroJornada,
            String contrincante,
            boolean cerrada,
            List<OpcionFechaDto> opciones,
            Instant updatedAt
    ) {
    }
}
