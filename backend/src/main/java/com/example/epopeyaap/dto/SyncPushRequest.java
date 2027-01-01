package com.example.epopeyaap.dto;

import com.example.epopeyaap.enums.Posicion;
import com.example.epopeyaap.enums.TipoMutacion;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record SyncPushRequest(
        List<SyncMutationDto> mutations
) {
    public record SyncMutationDto(
            @NotNull UUID mutationId,
            @NotNull TipoMutacion tipo,
            String clientTimestamp,
            UUID targetId,
            JugadorPayload jugador,
            EquipoPayload equipo,
            JornadaPayload jornada,
            CalendarioJornadaPayload calendarioJornada,
            IncidenciaJornadaPayload incidenciaJornada,
            AsignarConvocadoPayload asignarConvocado,
            ConfirmarConvocatoriaPayload confirmarConvocatoria,
            VisitantesPayload visitantes,
            ResultadoPayload resultado,
            DisponibilidadPayload disponibilidad,
            BloquearDisponibilidadPayload bloquearDisponibilidad,
            EleccionFechaPayload eleccionFecha,
            VotoFechaPayload votoFecha
    ) {
    }

    public record JugadorPayload(
            UUID id,
            String nombre,
            String apellidos,
            String fechaNacimiento,
            Posicion posicion,
            String codigoAcceso
    ) {
    }

    public record EquipoPayload(
            String nombre,
            String urlLigaOficial
    ) {
    }

    public record JornadaPayload(
            UUID id,
            String temporada,
            Integer numero,
            String equipoLocal,
            String rival,
            Boolean esLocal,
            String fechaInicioRango,
            String fechaFinRango,
            String fechaHoraElegida,
            String fechaLimiteEncuesta,
            List<PartidoCreatePayload> partidos
    ) {
    }

    public record CalendarioJornadaPayload(
            UUID jornadaId,
            String temporada,
            Integer numero,
            String rival,
            Boolean esLocal,
            String fechaInicioRango,
            String fechaFinRango,
            String fechaHoraElegida
    ) {
    }

    public record IncidenciaJornadaPayload(
            UUID jornadaId,
            boolean activa,
            String motivoIncidencia,
            String nuevaFechaHoraElegida
    ) {
    }

    public record PartidoCreatePayload(
            UUID id,
            UUID convocatoriaId,
            Integer numeroPartido,
            String lugar,
            String fechaHora,
            UUID jugador1Id,
            UUID jugador2Id
    ) {
    }

    public record AsignarConvocadoPayload(
            UUID convocatoriaId,
            UUID partidoId,
            Integer slot,
            UUID jugadorId
    ) {
    }

    public record ConfirmarConvocatoriaPayload(
            UUID partidoId,
            Integer slot,
            boolean confirmado
    ) {
    }

    public record VisitantesPayload(
            UUID partidoId,
            String parejaVisitante1,
            String parejaVisitante2
    ) {
    }

    public record ResultadoPayload(
            UUID partidoId,
            String resultado,
            boolean ganado
    ) {
    }

    public record DisponibilidadPayload(
            UUID id,
            UUID jornadaId,
            UUID jugadorId,
            boolean disponible
    ) {
    }

    public record BloquearDisponibilidadPayload(
            UUID jornadaId,
            boolean bloqueada
    ) {
    }

    public record EleccionFechaPayload(
            UUID id,
            UUID jornadaId,
            Integer numeroJornada,
            String contrincante,
            List<OpcionFechaPayload> opciones
    ) {
    }

    public record OpcionFechaPayload(
            UUID id,
            String fechaHora
    ) {
    }

    public record VotoFechaPayload(
            UUID id,
            UUID opcionFechaId,
            boolean votado
    ) {
    }
}
