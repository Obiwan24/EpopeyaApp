package com.example.epopeyaap.service;

import com.example.epopeyaap.dto.TeamSnapshotResponse;
import com.example.epopeyaap.dto.TeamSnapshotResponse.*;
import com.example.epopeyaap.enums.EstadoPartido;
import com.example.epopeyaap.enums.Rol;
import com.example.epopeyaap.model.entity.*;
import com.example.epopeyaap.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SnapshotService {

    private final EquipoRepository equipoRepository;
    private final JugadorRepository jugadorRepository;
    private final JornadaRepository jornadaRepository;
    private final PartidoRepository partidoRepository;
    private final ConvocatoriaRepository convocatoriaRepository;
    private final DisponibilidadRepository disponibilidadRepository;
    private final EleccionFechaRepository eleccionFechaRepository;
    private final OpcionFechaRepository opcionFechaRepository;
    private final VotoFechaRepository votoFechaRepository;

    @Transactional(readOnly = true)
    public TeamSnapshotResponse construirSnapshot(UUID jugadorAutenticadoId) {
        Jugador actual = jugadorRepository.findById(jugadorAutenticadoId)
                .orElseThrow(() -> new RuntimeException("Jugador autenticado no encontrado."));
        Equipo equipo = equipoRepository.findById(actual.getEquipo().getId())
                .orElseThrow(() -> new RuntimeException("Equipo no encontrado."));

        UUID equipoId = equipo.getId();
        boolean esCapitan = actual.getRol() == Rol.CAPITAN;

        List<Jugador> todosJugadores = jugadorRepository.findByEquipoIdOrderByNombreAscApellidosAsc(equipoId);
        List<Jornada> jornadas = jornadaRepository.findByEquipoIdAndEliminadaFalseOrderByNumeroDesc(equipoId);
        List<UUID> jornadaIds = jornadas.stream().map(Jornada::getId).toList();

        List<Partido> partidos = jornadaIds.isEmpty()
                ? List.of()
                : partidoRepository.findByJornadaIdInOrderByNumeroPartidoAsc(jornadaIds);
        List<UUID> partidoIds = partidos.stream().map(Partido::getId).toList();

        List<Convocatoria> convocatorias = partidoIds.isEmpty()
                ? List.of()
                : convocatoriaRepository.findByPartidoIdIn(partidoIds);
        Map<UUID, Convocatoria> convocatoriaPorPartido = convocatorias.stream()
                .collect(Collectors.toMap(c -> c.getPartido().getId(), c -> c));

        List<Disponibilidad> disponibilidades = jornadaIds.isEmpty()
                ? List.of()
                : disponibilidadRepository.findByJornadaIdIn(jornadaIds);

        List<EleccionFecha> elecciones = eleccionFechaRepository.findByEquipoIdAndEliminadaFalseOrderByUpdatedAtDesc(equipoId)
                .stream()
                .filter(e -> !e.getJornada().isEliminada())
                .toList();
        List<UUID> eleccionIds = elecciones.stream().map(EleccionFecha::getId).toList();

        List<OpcionFecha> opciones = eleccionIds.isEmpty()
                ? List.of()
                : opcionFechaRepository.findByEleccionFechaIdInOrderByFechaHoraAsc(eleccionIds);
        List<UUID> opcionIds = opciones.stream().map(OpcionFecha::getId).toList();

        List<VotoFecha> votos = opcionIds.isEmpty()
                ? List.of()
                : votoFechaRepository.findByOpcionFechaIdIn(opcionIds);

        // Calcular estadísticas deterministas a partir del estado real de jornadas activas
        Map<UUID, EstadisticaMutable> statsMap = new HashMap<>();
        todosJugadores.forEach(j -> statsMap.put(j.getId(), new EstadisticaMutable()));

        for (Disponibilidad disp : disponibilidades) {
            if (disp.isDisponible()) {
                EstadisticaMutable st = statsMap.get(disp.getJugador().getId());
                if (st != null) st.vecesDisponible++;
            }
        }

        for (Partido partido : partidos) {
            Convocatoria conv = convocatoriaPorPartido.get(partido.getId());
            Set<UUID> convocadosPartido = new HashSet<>();
            if (conv != null) {
                if (conv.getJugador1() != null) convocadosPartido.add(conv.getJugador1().getId());
                if (conv.getJugador2() != null) convocadosPartido.add(conv.getJugador2().getId());
            }
            if (partido.getJugadorLocal1() != null) convocadosPartido.add(partido.getJugadorLocal1().getId());
            if (partido.getJugadorLocal2() != null) convocadosPartido.add(partido.getJugadorLocal2().getId());

            for (UUID jId : convocadosPartido) {
                EstadisticaMutable st = statsMap.get(jId);
                if (st != null) st.vecesConvocado++;
            }

            boolean finalizado = partido.getEstado() == EstadoPartido.FINALIZADO
                    || partido.getEstado() == EstadoPartido.NO_PRESENTADO;
            if (finalizado && partido.getGanado() != null) {
                Set<UUID> participantes = obtenerParticipantesPartido(partido, conv);
                int[] setsYJuegos = contarSetsYJuegosGanados(partido.getResultado());
                for (UUID jId : participantes) {
                    EstadisticaMutable st = statsMap.get(jId);
                    if (st == null) continue;
                    if (Boolean.TRUE.equals(partido.getGanado())) {
                        st.partidosGanados++;
                    } else {
                        st.partidosPerdidos++;
                    }
                    st.setGanados += setsYJuegos[0];
                    st.juegosGanados += setsYJuegos[1];
                }
            }
        }

        LocalDate hoy = LocalDate.now();
        List<JugadorDto> jugadoresDto = todosJugadores.stream()
                .filter(j -> !j.isEliminado())
                .map(j -> toJugadorDto(j, actual.getId(), esCapitan, hoy, statsMap.get(j.getId())))
                .toList();

        JugadorDto jugadorActualDto = toJugadorDto(actual, actual.getId(), esCapitan, hoy, statsMap.get(actual.getId()));

        Map<UUID, List<Partido>> partidosPorJornada = partidos.stream()
                .collect(Collectors.groupingBy(p -> p.getJornada().getId(), LinkedHashMap::new, Collectors.toList()));

        List<JornadaDto> jornadasDto = jornadas.stream()
                .map(j -> {
                    List<PartidoDto> pDtos = partidosPorJornada.getOrDefault(j.getId(), List.of()).stream()
                            .sorted(Comparator.comparingInt(Partido::getNumeroPartido))
                            .map(p -> toPartidoDto(p, convocatoriaPorPartido.get(p.getId())))
                            .toList();
                    return new JornadaDto(
                            j.getId(),
                            equipoId,
                            j.getTemporadaEfectiva(),
                            j.getNumero(),
                            j.getEquipoLocal(),
                            j.getRival(),
                            j.isEsLocal(),
                            j.getFechaInicioRango() != null ? j.getFechaInicioRango().toString() : null,
                            j.getFechaFinRango() != null ? j.getFechaFinRango().toString() : null,
                            j.getFechaHoraElegida() != null ? j.getFechaHoraElegida().toString() : null,
                            j.getFechaLimiteEncuesta() != null ? j.getFechaLimiteEncuesta().toString() : null,
                            j.getMotivoIncidencia(),
                            j.getEstado(),
                            pDtos,
                            j.getUpdatedAt()
                    );
                })
                .toList();

        List<DisponibilidadDto> disponibilidadesDto = disponibilidades.stream()
                .filter(d -> !d.getJugador().isEliminado())
                .map(d -> new DisponibilidadDto(
                        d.getId(),
                        d.getJornada().getId(),
                        d.getJugador().getId(),
                        d.isDisponible(),
                        d.getFechaRespuesta() != null ? d.getFechaRespuesta().toString() : null,
                        d.isBloqueada(),
                        d.getUpdatedAt()
                ))
                .toList();

        Map<UUID, List<UUID>> votosPorOpcion = votos.stream()
                .filter(v -> !v.getJugador().isEliminado())
                .collect(Collectors.groupingBy(
                        v -> v.getOpcionFecha().getId(),
                        Collectors.mapping(v -> v.getJugador().getId(), Collectors.toList())
                ));

        Map<UUID, List<OpcionFecha>> opcionesPorEleccion = opciones.stream()
                .collect(Collectors.groupingBy(o -> o.getEleccionFecha().getId(), LinkedHashMap::new, Collectors.toList()));

        List<EleccionFechaDto> eleccionesDto = elecciones.stream()
                .map(e -> {
                    List<OpcionFechaDto> opDtos = opcionesPorEleccion.getOrDefault(e.getId(), List.of()).stream()
                            .map(o -> new OpcionFechaDto(
                                    o.getId(),
                                    e.getId(),
                                    o.getFechaHora().toString(),
                                    votosPorOpcion.getOrDefault(o.getId(), List.of())
                            ))
                            .toList();
                    return new EleccionFechaDto(
                            e.getId(),
                            equipoId,
                            e.getJornada().getId(),
                            e.getJornada().getNumero(),
                            e.getContrincante(),
                            e.isCerrada(),
                            opDtos,
                            e.getUpdatedAt()
                    );
                })
                .toList();

        EquipoDto equipoDto = new EquipoDto(
                equipo.getId(),
                equipo.getNombre(),
                equipo.getUrlLigaOficial(),
                equipo.getUpdatedAt()
        );

        return new TeamSnapshotResponse(
                jugadorActualDto,
                equipoDto,
                jugadoresDto,
                jornadasDto,
                disponibilidadesDto,
                eleccionesDto,
                Instant.now()
        );
    }

    private Set<UUID> obtenerParticipantesPartido(Partido partido, Convocatoria conv) {
        Set<UUID> ids = new HashSet<>();
        if (partido.getJugadorLocal1() != null) ids.add(partido.getJugadorLocal1().getId());
        if (partido.getJugadorLocal2() != null) ids.add(partido.getJugadorLocal2().getId());
        if (ids.isEmpty() && conv != null) {
            if (conv.getJugador1() != null) ids.add(conv.getJugador1().getId());
            if (conv.getJugador2() != null) ids.add(conv.getJugador2().getId());
        }
        return ids;
    }

    private JugadorDto toJugadorDto(
            Jugador j,
            UUID actualId,
            boolean visorEsCapitan,
            LocalDate hoy,
            EstadisticaMutable stats
    ) {
        int edad = j.getFechaNacimiento() != null
                ? Math.max(0, Period.between(j.getFechaNacimiento(), hoy).getYears())
                : 0;
        String codigoVisible = (visorEsCapitan || j.getId().equals(actualId)) ? j.getCodigoAcceso() : null;
        EstadisticaMutable s = stats != null ? stats : new EstadisticaMutable();
        return new JugadorDto(
                j.getId(),
                j.getEquipo().getId(),
                j.getNombre(),
                j.getApellidos(),
                j.getFechaNacimiento() != null ? j.getFechaNacimiento().toString() : null,
                edad,
                j.getPosicion(),
                j.getRol(),
                codigoVisible,
                j.isEliminado(),
                new EstadisticaJugadorDto(
                        s.vecesDisponible,
                        s.vecesConvocado,
                        s.partidosGanados,
                        s.partidosPerdidos,
                        s.setGanados,
                        s.juegosGanados
                ),
                j.getUpdatedAt()
        );
    }

    private PartidoDto toPartidoDto(Partido p, Convocatoria conv) {
        ConvocatoriaDto convDto = conv == null ? null : new ConvocatoriaDto(
                conv.getId(),
                p.getId(),
                conv.getJugador1() != null ? conv.getJugador1().getId() : null,
                conv.getJugador2() != null ? conv.getJugador2().getId() : null,
                conv.isConfirmadoJugador1(),
                conv.isConfirmadoJugador2(),
                conv.getUpdatedAt()
        );
        return new PartidoDto(
                p.getId(),
                p.getJornada().getId(),
                p.getNumeroPartido(),
                p.getLugar(),
                p.getFechaHora() != null ? p.getFechaHora().toString() : null,
                p.getJugadorLocal1() != null ? p.getJugadorLocal1().getId() : null,
                p.getJugadorLocal2() != null ? p.getJugadorLocal2().getId() : null,
                p.getParejaVisitante1(),
                p.getParejaVisitante2(),
                p.getResultado(),
                p.getEstado(),
                p.getGanado(),
                convDto,
                p.getUpdatedAt()
        );
    }

    public static int[] contarSetsYJuegosGanados(String resultado) {
        int sets = 0;
        int juegos = 0;
        if (resultado == null || resultado.isBlank()) {
            return new int[]{0, 0};
        }
        for (String set : resultado.trim().split("\\s+")) {
            String[] partes = set.split("-");
            if (partes.length != 2) continue;
            try {
                int local = Integer.parseInt(partes[0].trim());
                int visitante = Integer.parseInt(partes[1].trim());
                juegos += local;
                if (local > visitante) {
                    sets++;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return new int[]{sets, juegos};
    }

    private static final class EstadisticaMutable {
        int vecesDisponible = 0;
        int vecesConvocado = 0;
        int partidosGanados = 0;
        int partidosPerdidos = 0;
        int setGanados = 0;
        int juegosGanados = 0;
    }
}
