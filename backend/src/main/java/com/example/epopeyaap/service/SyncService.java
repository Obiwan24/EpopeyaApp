package com.example.epopeyaap.service;

import com.example.epopeyaap.dto.SyncPushRequest;
import com.example.epopeyaap.dto.SyncPushRequest.*;
import com.example.epopeyaap.dto.SyncPushResponse;
import com.example.epopeyaap.dto.SyncPushResponse.SyncConflictDto;
import com.example.epopeyaap.dto.TeamSnapshotResponse;
import com.example.epopeyaap.enums.EstadoJornada;
import com.example.epopeyaap.enums.EstadoPartido;
import com.example.epopeyaap.enums.Posicion;
import com.example.epopeyaap.enums.Rol;
import com.example.epopeyaap.exception.ForbiddenOperationException;
import com.example.epopeyaap.exception.ResourceNotFoundException;
import com.example.epopeyaap.model.entity.*;
import com.example.epopeyaap.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SyncService {

    private final EquipoRepository equipoRepository;
    private final JugadorRepository jugadorRepository;
    private final JornadaRepository jornadaRepository;
    private final PartidoRepository partidoRepository;
    private final ConvocatoriaRepository convocatoriaRepository;
    private final DisponibilidadRepository disponibilidadRepository;
    private final EleccionFechaRepository eleccionFechaRepository;
    private final OpcionFechaRepository opcionFechaRepository;
    private final VotoFechaRepository votoFechaRepository;
    private final MutacionProcesadaRepository mutacionProcesadaRepository;
    private final CodigoAccesoGenerator codigoAccesoGenerator;
    private final SnapshotService snapshotService;

    @Transactional
    public SyncPushResponse procesarMutaciones(Jugador actorRef, SyncPushRequest request) {
        Jugador actor = jugadorRepository.findById(actorRef.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Jugador autenticado no encontrado."));
        Equipo equipo = equipoRepository.findById(actor.getEquipo().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipo no encontrado."));

        List<UUID> aplicadas = new ArrayList<>();
        List<SyncConflictDto> conflictos = new ArrayList<>();

        if (request != null && request.mutations() != null) {
            for (SyncMutationDto mut : request.mutations()) {
                if (mut.mutationId() == null || mut.tipo() == null) {
                    continue;
                }
                if (mutacionProcesadaRepository.existsById(mut.mutationId())) {
                    aplicadas.add(mut.mutationId());
                    continue;
                }

                try {
                    ejecutarMutacion(actor, equipo, mut);
                    mutacionProcesadaRepository.save(MutacionProcesada.builder()
                            .mutationId(mut.mutationId())
                            .equipoId(equipo.getId())
                            .jugadorId(actor.getId())
                            .tipo(mut.tipo())
                            .processedAt(Instant.now())
                            .build());
                    aplicadas.add(mut.mutationId());
                } catch (RuntimeException ex) {
                    conflictos.add(new SyncConflictDto(mut.mutationId(), mut.tipo(), ex.getMessage()));
                }
            }
        }

        TeamSnapshotResponse snapshot = snapshotService.construirSnapshot(actor.getId());
        return new SyncPushResponse(aplicadas, conflictos, snapshot);
    }

    private void ejecutarMutacion(Jugador actor, Equipo equipo, SyncMutationDto mut) {
        switch (mut.tipo()) {
            case CREAR_JUGADOR -> crearJugador(actor, equipo, mut.jugador());
            case ACTUALIZAR_JUGADOR -> actualizarJugador(actor, equipo, mut.jugador());
            case ELIMINAR_JUGADOR -> eliminarJugador(actor, equipo, mut.targetId());
            case CEDER_CAPITANIA -> cederCapitania(actor, equipo, mut.targetId());
            case ACTUALIZAR_EQUIPO -> actualizarEquipo(actor, equipo, mut.equipo());
            case CREAR_JORNADA -> crearJornada(actor, equipo, mut.jornada());
            case ACTUALIZAR_CALENDARIO_JORNADA -> actualizarCalendarioJornada(actor, equipo, mut.calendarioJornada());
            case GESTIONAR_INCIDENCIA_JORNADA -> gestionarIncidenciaJornada(actor, equipo, mut.incidenciaJornada());
            case ELIMINAR_JORNADA -> eliminarJornada(actor, equipo, mut.targetId());
            case ASIGNAR_CONVOCADO -> asignarConvocado(actor, equipo, mut.asignarConvocado());
            case CONFIRMAR_CONVOCATORIA -> confirmarConvocatoria(actor, equipo, mut.confirmarConvocatoria());
            case ACTUALIZAR_VISITANTES -> actualizarVisitantes(actor, equipo, mut.visitantes());
            case REGISTRAR_RESULTADO -> registrarResultado(actor, equipo, mut.resultado());
            case MARCAR_NO_PRESENTADO -> marcarNoPresentado(actor, equipo, mut.targetId());
            case RESPONDER_DISPONIBILIDAD -> responderDisponibilidad(actor, equipo, mut.disponibilidad());
            case BLOQUEAR_DISPONIBILIDAD -> bloquearDisponibilidad(actor, equipo, mut.bloquearDisponibilidad());
            case CREAR_ELECCION_FECHA -> crearEleccionFecha(actor, equipo, mut.eleccionFecha());
            case VOTAR_FECHA -> votarFecha(actor, equipo, mut.votoFecha());
            case CERRAR_ELECCION_FECHA -> cerrarEleccionFecha(actor, equipo, mut.targetId());
        }
    }

    private void exigirCapitan(Jugador actor) {
        if (actor.getRol() != Rol.CAPITAN) {
            throw new ForbiddenOperationException("Solo el capitán puede realizar esta operación.");
        }
    }

    private void exigirMismoEquipo(Equipo equipo, UUID recursoEquipoId) {
        if (!equipo.getId().equals(recursoEquipoId)) {
            throw new ForbiddenOperationException("El recurso no pertenece a tu equipo.");
        }
    }

    private void crearJugador(Jugador actor, Equipo equipo, JugadorPayload p) {
        exigirCapitan(actor);
        if (p == null || !StringUtils.hasText(p.nombre()) || !StringUtils.hasText(p.apellidos()) || !StringUtils.hasText(p.fechaNacimiento())) {
            throw new RuntimeException("Nombre, apellidos y fecha de nacimiento del jugador son obligatorios.");
        }
        UUID id = p.id() != null ? p.id() : UUID.randomUUID();
        if (jugadorRepository.existsById(id)) {
            return;
        }
        String codigo = codigoAccesoGenerator.resolverCodigoUnico(equipo.getNombre(), p.codigoAcceso());
        Jugador nuevo = Jugador.builder()
                .id(id)
                .equipo(equipo)
                .nombre(p.nombre().trim())
                .apellidos(p.apellidos().trim())
                .fechaNacimiento(LocalDate.parse(p.fechaNacimiento().trim()))
                .posicion(p.posicion() != null ? p.posicion() : Posicion.AMBOS)
                .rol(Rol.JUGADOR)
                .codigoAcceso(codigo)
                .eliminado(false)
                .updatedAt(Instant.now())
                .build();
        jugadorRepository.save(nuevo);
    }

    private void actualizarJugador(Jugador actor, Equipo equipo, JugadorPayload p) {
        if (p == null || p.id() == null) {
            throw new RuntimeException("Falta el identificador del jugador a actualizar.");
        }
        boolean esCapitan = actor.getRol() == Rol.CAPITAN;
        boolean esPropioPerfil = actor.getId().equals(p.id());
        if (!esCapitan && !esPropioPerfil) {
            throw new ForbiddenOperationException("Solo puedes editar tu propio perfil.");
        }

        Jugador jugador = jugadorRepository.findById(p.id())
                .orElseThrow(() -> new ResourceNotFoundException("Jugador no encontrado."));
        exigirMismoEquipo(equipo, jugador.getEquipo().getId());

        if (StringUtils.hasText(p.nombre())) {
            jugador.setNombre(p.nombre().trim());
        }
        if (StringUtils.hasText(p.apellidos())) {
            jugador.setApellidos(p.apellidos().trim());
        }
        if (StringUtils.hasText(p.fechaNacimiento())) {
            jugador.setFechaNacimiento(LocalDate.parse(p.fechaNacimiento().trim()));
        }
        if (p.posicion() != null) {
            jugador.setPosicion(p.posicion());
        }
        jugador.setUpdatedAt(Instant.now());
        jugadorRepository.save(jugador);
    }

    private void eliminarJugador(Jugador actor, Equipo equipo, UUID jugadorId) {
        exigirCapitan(actor);
        if (jugadorId == null) {
            throw new RuntimeException("Falta el identificador del jugador a eliminar.");
        }
        if (actor.getId().equals(jugadorId)) {
            throw new RuntimeException("El capitán no puede eliminarse a sí mismo.");
        }
        Jugador jugador = jugadorRepository.findById(jugadorId)
                .orElseThrow(() -> new ResourceNotFoundException("Jugador no encontrado."));
        exigirMismoEquipo(equipo, jugador.getEquipo().getId());

        jugador.setEliminado(true);
        jugador.setUpdatedAt(Instant.now());
        jugadorRepository.save(jugador);
    }

    private void cederCapitania(Jugador actor, Equipo equipo, UUID nuevoCapitanId) {
        exigirCapitan(actor);
        if (nuevoCapitanId == null) {
            throw new RuntimeException("Debes seleccionar al jugador que recibirá la capitanía.");
        }
        if (actor.getId().equals(nuevoCapitanId)) {
            throw new RuntimeException("Ya eres el capitán actual del equipo.");
        }
        Jugador nuevoCapitan = jugadorRepository.findById(nuevoCapitanId)
                .orElseThrow(() -> new ResourceNotFoundException("El jugador seleccionado no existe."));
        exigirMismoEquipo(equipo, nuevoCapitan.getEquipo().getId());
        if (nuevoCapitan.isEliminado()) {
            throw new RuntimeException("No se puede ceder la capitanía a un jugador dado de baja.");
        }

        Instant ahora = Instant.now();
        actor.setRol(Rol.JUGADOR);
        actor.setUpdatedAt(ahora);

        nuevoCapitan.setRol(Rol.CAPITAN);
        nuevoCapitan.setUpdatedAt(ahora);

        jugadorRepository.save(actor);
        jugadorRepository.save(nuevoCapitan);
    }

    private void actualizarEquipo(Jugador actor, Equipo equipo, EquipoPayload p) {
        exigirCapitan(actor);
        if (p == null) return;
        if (StringUtils.hasText(p.nombre())) {
            equipo.setNombre(p.nombre().trim());
        }
        equipo.setUrlLigaOficial(StringUtils.hasText(p.urlLigaOficial()) ? p.urlLigaOficial().trim() : null);
        equipo.setUpdatedAt(Instant.now());
        equipoRepository.save(equipo);
    }

    private Optional<Jornada> buscarJornadaPorTemporadaYNumero(UUID equipoId, String temporada, Integer numero) {
        String tempEfectiva = StringUtils.hasText(temporada) ? temporada.trim() : Jornada.TEMPORADA_DEFECTO;
        return jornadaRepository.findByEquipoIdAndEliminadaFalseOrderByNumeroDesc(equipoId).stream()
                .filter(j -> j.getNumero().equals(numero) && j.getTemporadaEfectiva().equalsIgnoreCase(tempEfectiva))
                .findFirst();
    }

    private void crearJornada(Jugador actor, Equipo equipo, JornadaPayload p) {
        exigirCapitan(actor);
        if (p == null || p.numero() == null || !StringUtils.hasText(p.rival())) {
            throw new RuntimeException("El número de jornada y el rival son obligatorios.");
        }
        Instant ahora = Instant.now();
        String temporada = StringUtils.hasText(p.temporada()) ? p.temporada().trim() : Jornada.TEMPORADA_DEFECTO;

        // Si ya existe la jornada (por id o por temporada+número activo en el equipo), la enriquecemos
        Jornada jornada = (p.id() != null ? jornadaRepository.findById(p.id()) : Optional.<Jornada>empty())
                .or(() -> buscarJornadaPorTemporadaYNumero(equipo.getId(), temporada, p.numero()))
                .orElse(null);

        if (jornada == null) {
            jornada = Jornada.builder()
                    .id(p.id() != null ? p.id() : UUID.randomUUID())
                    .equipo(equipo)
                    .temporada(temporada)
                    .numero(p.numero())
                    .equipoLocal(StringUtils.hasText(p.equipoLocal()) ? p.equipoLocal().trim() : equipo.getNombre())
                    .rival(p.rival().trim())
                    .esLocal(p.esLocal() == null || p.esLocal())
                    .estado(EstadoJornada.PENDIENTE)
                    .eliminada(false)
                    .updatedAt(ahora)
                    .build();
        } else {
            exigirMismoEquipo(equipo, jornada.getEquipo().getId());
            jornada.setTemporada(temporada);
            jornada.setRival(p.rival().trim());
            if (StringUtils.hasText(p.equipoLocal())) {
                jornada.setEquipoLocal(p.equipoLocal().trim());
            }
            if (p.esLocal() != null) {
                jornada.setEsLocal(p.esLocal());
            }
            jornada.setUpdatedAt(ahora);
        }

        if (StringUtils.hasText(p.fechaInicioRango())) {
            jornada.setFechaInicioRango(LocalDate.parse(p.fechaInicioRango().trim()));
        }
        if (StringUtils.hasText(p.fechaFinRango())) {
            jornada.setFechaFinRango(LocalDate.parse(p.fechaFinRango().trim()));
        }
        if (StringUtils.hasText(p.fechaHoraElegida())) {
            jornada.setFechaHoraElegida(parseDateTimeFlexible(p.fechaHoraElegida()));
        }
        if (StringUtils.hasText(p.fechaLimiteEncuesta())) {
            jornada.setFechaLimiteEncuesta(parseDateTimeFlexible(p.fechaLimiteEncuesta()));
        }
        jornada = jornadaRepository.save(jornada);

        asegurarPartidosDeJornada(equipo, jornada, p.partidos(), ahora);
    }

    private void actualizarCalendarioJornada(Jugador actor, Equipo equipo, CalendarioJornadaPayload p) {
        exigirCapitan(actor);
        if (p == null || p.jornadaId() == null) {
            throw new RuntimeException("Falta el identificador de la jornada.");
        }
        Jornada jornada = obtenerJornadaEquipo(equipo, p.jornadaId());
        if (StringUtils.hasText(p.temporada())) {
            jornada.setTemporada(p.temporada().trim());
        }
        if (p.numero() != null) {
            jornada.setNumero(p.numero());
        }
        if (StringUtils.hasText(p.rival())) {
            jornada.setRival(p.rival().trim());
        }
        if (p.esLocal() != null) {
            jornada.setEsLocal(p.esLocal());
            jornada.setEquipoLocal(p.esLocal() ? equipo.getNombre() : jornada.getRival());
        }
        jornada.setFechaInicioRango(StringUtils.hasText(p.fechaInicioRango())
                ? LocalDate.parse(p.fechaInicioRango().trim()) : null);
        jornada.setFechaFinRango(StringUtils.hasText(p.fechaFinRango())
                ? LocalDate.parse(p.fechaFinRango().trim()) : null);
        jornada.setFechaHoraElegida(StringUtils.hasText(p.fechaHoraElegida())
                ? parseDateTimeFlexible(p.fechaHoraElegida()) : null);

        jornada.setUpdatedAt(Instant.now());
        jornadaRepository.save(jornada);
    }

    private void gestionarIncidenciaJornada(Jugador actor, Equipo equipo, IncidenciaJornadaPayload p) {
        exigirCapitan(actor);
        if (p == null || p.jornadaId() == null) {
            throw new RuntimeException("Falta el identificador de la jornada.");
        }
        Jornada jornada = obtenerJornadaEquipo(equipo, p.jornadaId());
        if (p.activa()) {
            String motivo = StringUtils.hasText(p.motivoIncidencia())
                    ? p.motivoIncidencia().trim()
                    : "Suspendida / Aplazada";
            jornada.setMotivoIncidencia(motivo);
            if (StringUtils.hasText(p.nuevaFechaHoraElegida())) {
                jornada.setFechaHoraElegida(parseDateTimeFlexible(p.nuevaFechaHoraElegida()));
            }
            if (jornada.getEstado() != EstadoJornada.FINALIZADA) {
                jornada.setEstado(EstadoJornada.APLAZADA);
            }
            jornada.setUpdatedAt(Instant.now());
            jornadaRepository.save(jornada);
        } else {
            jornada.setMotivoIncidencia(null);
            if (StringUtils.hasText(p.nuevaFechaHoraElegida())) {
                jornada.setFechaHoraElegida(parseDateTimeFlexible(p.nuevaFechaHoraElegida()));
            }
            recalcularEstadoJornada(jornada);
        }
    }

    private void asegurarPartidosDeJornada(
            Equipo equipo,
            Jornada jornada,
            List<PartidoCreatePayload> partidosPayload,
            Instant ahora
    ) {
        List<Partido> existentes = partidoRepository.findByJornadaIdOrderByNumeroPartidoAsc(jornada.getId());
        Map<Integer, Partido> porNumero = new HashMap<>();
        for (Partido ex : existentes) {
            porNumero.put(ex.getNumeroPartido(), ex);
        }

        if (partidosPayload != null && !partidosPayload.isEmpty()) {
            for (PartidoCreatePayload pReq : partidosPayload) {
                int num = pReq.numeroPartido() != null ? pReq.numeroPartido() : 1;
                Partido partido = porNumero.get(num);
                if (partido == null) {
                    partido = Partido.builder()
                            .id(pReq.id() != null ? pReq.id() : UUID.randomUUID())
                            .jornada(jornada)
                            .numeroPartido(num)
                            .estado(EstadoPartido.PENDIENTE)
                            .updatedAt(ahora)
                            .build();
                }
                if (StringUtils.hasText(pReq.lugar())) {
                    partido.setLugar(pReq.lugar().trim());
                }
                if (StringUtils.hasText(pReq.fechaHora())) {
                    partido.setFechaHora(parseDateTimeFlexible(pReq.fechaHora()));
                }
                partido.setUpdatedAt(ahora);
                partido = partidoRepository.save(partido);
                porNumero.put(num, partido);

                Convocatoria conv = convocatoriaRepository.findByPartidoId(partido.getId())
                        .orElse(Convocatoria.builder()
                                .id(pReq.convocatoriaId() != null ? pReq.convocatoriaId() : UUID.randomUUID())
                                .partido(partido)
                                .updatedAt(ahora)
                                .build());

                if (pReq.jugador1Id() != null) {
                    Jugador j1 = obtenerJugadorEquipo(equipo, pReq.jugador1Id());
                    if (conv.getJugador1() == null || !conv.getJugador1().getId().equals(j1.getId())) {
                        conv.setJugador1(j1);
                        conv.setConfirmadoJugador1(false);
                        partido.setJugadorLocal1(null);
                    }
                }
                if (pReq.jugador2Id() != null) {
                    Jugador j2 = obtenerJugadorEquipo(equipo, pReq.jugador2Id());
                    if (conv.getJugador2() == null || !conv.getJugador2().getId().equals(j2.getId())) {
                        conv.setJugador2(j2);
                        conv.setConfirmadoJugador2(false);
                        partido.setJugadorLocal2(null);
                    }
                }
                conv.setUpdatedAt(ahora);
                partidoRepository.save(partido);
                convocatoriaRepository.save(conv);
            }
        }

        // Garantizar que toda jornada tenga siempre sus 3 partidos listos para convocar
        for (int num = 1; num <= 3; num++) {
            if (!porNumero.containsKey(num)) {
                Partido p = Partido.builder()
                        .id(UUID.randomUUID())
                        .jornada(jornada)
                        .numeroPartido(num)
                        .fechaHora(jornada.getFechaHoraElegida())
                        .estado(EstadoPartido.PENDIENTE)
                        .updatedAt(ahora)
                        .build();
                p = partidoRepository.save(p);
                convocatoriaRepository.save(Convocatoria.builder()
                        .id(UUID.randomUUID())
                        .partido(p)
                        .updatedAt(ahora)
                        .build());
            }
        }
    }

    private void eliminarJornada(Jugador actor, Equipo equipo, UUID jornadaId) {
        exigirCapitan(actor);
        if (jornadaId == null) {
            throw new RuntimeException("Falta el identificador de la jornada.");
        }
        Jornada jornada = jornadaRepository.findById(jornadaId)
                .orElseThrow(() -> new ResourceNotFoundException("Jornada no encontrada."));
        exigirMismoEquipo(equipo, jornada.getEquipo().getId());

        Instant ahora = Instant.now();
        jornada.setEliminada(true);
        jornada.setUpdatedAt(ahora);
        jornadaRepository.save(jornada);

        for (EleccionFecha ef : eleccionFechaRepository.findByJornadaId(jornadaId)) {
            ef.setEliminada(true);
            ef.setUpdatedAt(ahora);
            eleccionFechaRepository.save(ef);
        }
    }

    private void asignarConvocado(Jugador actor, Equipo equipo, AsignarConvocadoPayload p) {
        exigirCapitan(actor);
        if (p == null || p.partidoId() == null || p.slot() == null || (p.slot() != 1 && p.slot() != 2)) {
            throw new RuntimeException("Partido y slot (1 o 2) son obligatorios.");
        }
        Partido partido = obtenerPartidoEquipo(equipo, p.partidoId());
        Instant ahora = Instant.now();

        Convocatoria conv = convocatoriaRepository.findByPartidoId(partido.getId())
                .orElseGet(() -> Convocatoria.builder()
                        .id(p.convocatoriaId() != null ? p.convocatoriaId() : UUID.randomUUID())
                        .partido(partido)
                        .updatedAt(ahora)
                        .build());

        Jugador nuevoJugador = p.jugadorId() != null ? obtenerJugadorEquipo(equipo, p.jugadorId()) : null;

        if (p.slot() == 1) {
            conv.setJugador1(nuevoJugador);
            conv.setConfirmadoJugador1(false);
            partido.setJugadorLocal1(null);
        } else {
            conv.setJugador2(nuevoJugador);
            conv.setConfirmadoJugador2(false);
            partido.setJugadorLocal2(null);
        }
        conv.setUpdatedAt(ahora);
        partido.setUpdatedAt(ahora);
        partidoRepository.save(partido);
        convocatoriaRepository.save(conv);
    }

    private void confirmarConvocatoria(Jugador actor, Equipo equipo, ConfirmarConvocatoriaPayload p) {
        if (p == null || p.partidoId() == null || p.slot() == null || (p.slot() != 1 && p.slot() != 2)) {
            throw new RuntimeException("Partido y slot (1 o 2) son obligatorios.");
        }
        Partido partido = obtenerPartidoEquipo(equipo, p.partidoId());
        Convocatoria conv = convocatoriaRepository.findByPartidoId(partido.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No hay convocatoria asignada para este partido."));

        Jugador convocadoSlot = p.slot() == 1 ? conv.getJugador1() : conv.getJugador2();
        if (convocadoSlot == null) {
            throw new RuntimeException("No hay ningún jugador convocado en este puesto.");
        }
        boolean esElPropioJugador = convocadoSlot.getId().equals(actor.getId());
        boolean esCapitan = actor.getRol() == Rol.CAPITAN;
        if (!esElPropioJugador && !esCapitan) {
            throw new ForbiddenOperationException("Solo puedes confirmar o cancelar tu propia convocatoria.");
        }

        Instant ahora = Instant.now();
        if (p.slot() == 1) {
            conv.setConfirmadoJugador1(p.confirmado());
            partido.setJugadorLocal1(p.confirmado() ? convocadoSlot : null);
        } else {
            conv.setConfirmadoJugador2(p.confirmado());
            partido.setJugadorLocal2(p.confirmado() ? convocadoSlot : null);
        }
        conv.setUpdatedAt(ahora);
        partido.setUpdatedAt(ahora);
        partidoRepository.save(partido);
        convocatoriaRepository.save(conv);
    }

    private void actualizarVisitantes(Jugador actor, Equipo equipo, VisitantesPayload p) {
        exigirCapitan(actor);
        if (p == null || p.partidoId() == null) {
            throw new RuntimeException("Falta el identificador del partido.");
        }
        Partido partido = obtenerPartidoEquipo(equipo, p.partidoId());
        partido.setParejaVisitante1(StringUtils.hasText(p.parejaVisitante1()) ? p.parejaVisitante1().trim() : null);
        partido.setParejaVisitante2(StringUtils.hasText(p.parejaVisitante2()) ? p.parejaVisitante2().trim() : null);
        partido.setUpdatedAt(Instant.now());
        partidoRepository.save(partido);
    }

    private void registrarResultado(Jugador actor, Equipo equipo, ResultadoPayload p) {
        exigirCapitan(actor);
        if (p == null || p.partidoId() == null) {
            throw new RuntimeException("Falta el identificador del partido.");
        }
        Partido partido = obtenerPartidoEquipo(equipo, p.partidoId());
        partido.setResultado(StringUtils.hasText(p.resultado()) ? p.resultado().trim() : null);
        partido.setGanado(p.ganado());
        partido.setEstado(EstadoPartido.FINALIZADO);
        partido.setUpdatedAt(Instant.now());
        partidoRepository.save(partido);

        recalcularEstadoJornada(partido.getJornada());
    }

    private void marcarNoPresentado(Jugador actor, Equipo equipo, UUID partidoId) {
        exigirCapitan(actor);
        if (partidoId == null) {
            throw new RuntimeException("Falta el identificador del partido.");
        }
        Partido partido = obtenerPartidoEquipo(equipo, partidoId);
        partido.setEstado(EstadoPartido.NO_PRESENTADO);
        partido.setGanado(true);
        partido.setResultado("N.P.");
        partido.setUpdatedAt(Instant.now());
        partidoRepository.save(partido);

        recalcularEstadoJornada(partido.getJornada());
    }

    private void recalcularEstadoJornada(Jornada jornada) {
        List<Partido> partidos = partidoRepository.findByJornadaIdOrderByNumeroPartidoAsc(jornada.getId());
        if (partidos.isEmpty()) {
            return;
        }
        boolean todosAcabados = partidos.stream().allMatch(p ->
                p.getEstado() == EstadoPartido.FINALIZADO || p.getEstado() == EstadoPartido.NO_PRESENTADO);
        boolean algunoEnJuego = partidos.stream().anyMatch(p -> p.getEstado() == EstadoPartido.EN_JUEGO);
        boolean algunoAplazado = partidos.stream().anyMatch(p -> p.getEstado() == EstadoPartido.APLAZADO);
        boolean algunoAcabado = partidos.stream().anyMatch(p ->
                p.getEstado() == EstadoPartido.FINALIZADO || p.getEstado() == EstadoPartido.NO_PRESENTADO);

        if (todosAcabados) {
            jornada.setEstado(EstadoJornada.FINALIZADA);
            jornada.setMotivoIncidencia(null);
        } else if (StringUtils.hasText(jornada.getMotivoIncidencia()) || algunoAplazado) {
            jornada.setEstado(EstadoJornada.APLAZADA);
        } else if (algunoEnJuego || algunoAcabado) {
            jornada.setEstado(EstadoJornada.EN_JUEGO);
        } else {
            jornada.setEstado(EstadoJornada.PENDIENTE);
        }
        jornada.setUpdatedAt(Instant.now());
        jornadaRepository.save(jornada);
    }

    private void responderDisponibilidad(Jugador actor, Equipo equipo, DisponibilidadPayload p) {
        if (p == null || p.jornadaId() == null) {
            throw new RuntimeException("Falta el identificador de la jornada.");
        }
        UUID objetivoJugadorId = p.jugadorId() != null ? p.jugadorId() : actor.getId();
        boolean esElPropio = actor.getId().equals(objetivoJugadorId);
        boolean esCapitan = actor.getRol() == Rol.CAPITAN;
        if (!esElPropio && !esCapitan) {
            throw new ForbiddenOperationException("Solo puedes responder tu propia disponibilidad.");
        }

        Jornada jornada = obtenerJornadaEquipo(equipo, p.jornadaId());
        Jugador jugador = obtenerJugadorEquipo(equipo, objetivoJugadorId);

        Disponibilidad disp = disponibilidadRepository.findByJornadaIdAndJugadorId(jornada.getId(), jugador.getId())
                .orElse(Disponibilidad.builder()
                        .id(p.id() != null ? p.id() : UUID.randomUUID())
                        .jornada(jornada)
                        .jugador(jugador)
                        .bloqueada(false)
                        .build());

        if (disp.isBloqueada() && !esCapitan) {
            throw new RuntimeException("La encuesta de disponibilidad de esta jornada ya está cerrada.");
        }

        disp.setDisponible(p.disponible());
        disp.setFechaRespuesta(LocalDateTime.now());
        disp.setUpdatedAt(Instant.now());
        disponibilidadRepository.save(disp);
    }

    private void bloquearDisponibilidad(Jugador actor, Equipo equipo, BloquearDisponibilidadPayload p) {
        exigirCapitan(actor);
        if (p == null || p.jornadaId() == null) {
            throw new RuntimeException("Falta el identificador de la jornada.");
        }
        Jornada jornada = obtenerJornadaEquipo(equipo, p.jornadaId());
        List<Jugador> jugadoresActivos = jugadorRepository.findByEquipoIdAndEliminadoFalseOrderByNombreAscApellidosAsc(equipo.getId());
        Instant ahora = Instant.now();

        for (Jugador jugador : jugadoresActivos) {
            Disponibilidad disp = disponibilidadRepository.findByJornadaIdAndJugadorId(jornada.getId(), jugador.getId())
                    .orElse(Disponibilidad.builder()
                            .id(UUID.randomUUID())
                            .jornada(jornada)
                            .jugador(jugador)
                            .disponible(false)
                            .build());
            disp.setBloqueada(p.bloqueada());
            disp.setUpdatedAt(ahora);
            disponibilidadRepository.save(disp);
        }
    }

    private void crearEleccionFecha(Jugador actor, Equipo equipo, EleccionFechaPayload p) {
        exigirCapitan(actor);
        if (p == null || p.numeroJornada() == null || !StringUtils.hasText(p.contrincante())
                || p.opciones() == null || p.opciones().isEmpty()) {
            throw new RuntimeException("Jornada, contrincante y al menos una fecha propuesta son obligatorios.");
        }
        Instant ahora = Instant.now();

        Jornada jornada = (p.jornadaId() != null ? jornadaRepository.findById(p.jornadaId()) : Optional.<Jornada>empty())
                .or(() -> buscarJornadaPorTemporadaYNumero(equipo.getId(), Jornada.TEMPORADA_DEFECTO, p.numeroJornada()))
                .orElseGet(() -> {
                    Jornada nueva = Jornada.builder()
                            .id(p.jornadaId() != null ? p.jornadaId() : UUID.randomUUID())
                            .equipo(equipo)
                            .temporada(Jornada.TEMPORADA_DEFECTO)
                            .numero(p.numeroJornada())
                            .equipoLocal(p.contrincante().trim())
                            .rival(p.contrincante().trim())
                            .esLocal(false)
                            .estado(EstadoJornada.PENDIENTE)
                            .eliminada(false)
                            .updatedAt(ahora)
                            .build();
                    nueva = jornadaRepository.save(nueva);
                    asegurarPartidosDeJornada(equipo, nueva, null, ahora);
                    return nueva;
                });
        exigirMismoEquipo(equipo, jornada.getEquipo().getId());

        UUID eleccionId = p.id() != null ? p.id() : UUID.randomUUID();
        if (eleccionFechaRepository.existsById(eleccionId)) {
            return;
        }

        EleccionFecha eleccion = EleccionFecha.builder()
                .id(eleccionId)
                .equipo(equipo)
                .jornada(jornada)
                .contrincante(p.contrincante().trim())
                .cerrada(false)
                .eliminada(false)
                .updatedAt(ahora)
                .build();
        eleccion = eleccionFechaRepository.save(eleccion);

        for (OpcionFechaPayload opReq : p.opciones()) {
            if (!StringUtils.hasText(opReq.fechaHora())) continue;
            OpcionFecha opcion = OpcionFecha.builder()
                    .id(opReq.id() != null ? opReq.id() : UUID.randomUUID())
                    .eleccionFecha(eleccion)
                    .fechaHora(parseDateTimeFlexible(opReq.fechaHora()))
                    .build();
            opcionFechaRepository.save(opcion);
        }
    }

    private void votarFecha(Jugador actor, Equipo equipo, VotoFechaPayload p) {
        if (p == null || p.opcionFechaId() == null) {
            throw new RuntimeException("Falta la opción de fecha a votar.");
        }
        OpcionFecha opcion = opcionFechaRepository.findById(p.opcionFechaId())
                .orElseThrow(() -> new ResourceNotFoundException("Opción de fecha no encontrada."));
        EleccionFecha eleccion = opcion.getEleccionFecha();
        exigirMismoEquipo(equipo, eleccion.getEquipo().getId());

        if (eleccion.isCerrada() || eleccion.isEliminada()) {
            throw new RuntimeException("La votación de fechas ya ha sido cerrada por el capitán.");
        }

        Optional<VotoFecha> existente = votoFechaRepository.findByOpcionFechaIdAndJugadorId(opcion.getId(), actor.getId());
        if (p.votado()) {
            if (existente.isEmpty()) {
                votoFechaRepository.save(VotoFecha.builder()
                        .id(p.id() != null ? p.id() : UUID.randomUUID())
                        .opcionFecha(opcion)
                        .jugador(actor)
                        .updatedAt(Instant.now())
                        .build());
            }
        } else {
            existente.ifPresent(votoFechaRepository::delete);
        }
    }

    private void cerrarEleccionFecha(Jugador actor, Equipo equipo, UUID eleccionId) {
        exigirCapitan(actor);
        if (eleccionId == null) {
            throw new RuntimeException("Falta el identificador de la votación.");
        }
        EleccionFecha eleccion = eleccionFechaRepository.findById(eleccionId)
                .orElseThrow(() -> new ResourceNotFoundException("Votación de fecha no encontrada."));
        exigirMismoEquipo(equipo, eleccion.getEquipo().getId());

        List<OpcionFecha> opciones = opcionFechaRepository.findByEleccionFechaIdOrderByFechaHoraAsc(eleccion.getId());
        if (opciones.isEmpty()) {
            throw new RuntimeException("Esta votación no tiene fechas propuestas.");
        }

        List<UUID> opIds = opciones.stream().map(OpcionFecha::getId).toList();
        List<VotoFecha> votos = votoFechaRepository.findByOpcionFechaIdIn(opIds);
        Map<UUID, Long> conteo = new HashMap<>();
        for (VotoFecha v : votos) {
            if (!v.getJugador().isEliminado()) {
                conteo.merge(v.getOpcionFecha().getId(), 1L, Long::sum);
            }
        }

        OpcionFecha ganadora = opciones.stream()
                .max(Comparator.comparingLong(o -> conteo.getOrDefault(o.getId(), 0L)))
                .orElseThrow();

        Instant ahora = Instant.now();
        Jornada jornada = eleccion.getJornada();
        jornada.setFechaHoraElegida(ganadora.getFechaHora());
        jornada.setUpdatedAt(ahora);
        jornadaRepository.save(jornada);

        for (Partido partido : partidoRepository.findByJornadaIdOrderByNumeroPartidoAsc(jornada.getId())) {
            if (partido.getFechaHora() == null) {
                partido.setFechaHora(ganadora.getFechaHora());
                partido.setUpdatedAt(ahora);
                partidoRepository.save(partido);
            }
        }

        eleccion.setCerrada(true);
        eleccion.setUpdatedAt(ahora);
        eleccionFechaRepository.save(eleccion);
    }

    private Jugador obtenerJugadorEquipo(Equipo equipo, UUID jugadorId) {
        Jugador j = jugadorRepository.findById(jugadorId)
                .orElseThrow(() -> new ResourceNotFoundException("Jugador no encontrado."));
        exigirMismoEquipo(equipo, j.getEquipo().getId());
        return j;
    }

    private Jornada obtenerJornadaEquipo(Equipo equipo, UUID jornadaId) {
        Jornada j = jornadaRepository.findById(jornadaId)
                .orElseThrow(() -> new ResourceNotFoundException("Jornada no encontrada."));
        exigirMismoEquipo(equipo, j.getEquipo().getId());
        return j;
    }

    private Partido obtenerPartidoEquipo(Equipo equipo, UUID partidoId) {
        Partido p = partidoRepository.findById(partidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Partido no encontrado."));
        exigirMismoEquipo(equipo, p.getJornada().getEquipo().getId());
        return p;
    }

    private LocalDateTime parseDateTimeFlexible(String raw) {
        String clean = raw.trim();
        if (clean.length() == 10) {
            return LocalDate.parse(clean).atTime(20, 0);
        }
        return LocalDateTime.parse(clean);
    }
}
