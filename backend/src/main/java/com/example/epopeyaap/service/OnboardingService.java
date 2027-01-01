package com.example.epopeyaap.service;

import com.example.epopeyaap.dto.AccederConCodigoRequest;
import com.example.epopeyaap.dto.ActivarCapitanInicialRequest;
import com.example.epopeyaap.dto.EstadoOnboardingResponse;
import com.example.epopeyaap.dto.TeamSnapshotResponse;
import com.example.epopeyaap.enums.Rol;
import com.example.epopeyaap.exception.ForbiddenOperationException;
import com.example.epopeyaap.exception.UnauthorizedAccessException;
import com.example.epopeyaap.model.entity.Equipo;
import com.example.epopeyaap.model.entity.Jugador;
import com.example.epopeyaap.repository.EquipoRepository;
import com.example.epopeyaap.repository.JugadorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OnboardingService {

    private final EquipoRepository equipoRepository;
    private final JugadorRepository jugadorRepository;
    private final CodigoAccesoGenerator codigoAccesoGenerator;
    private final SnapshotService snapshotService;

    @Value("${app.cliente.nombre-equipo:EPOPEYA}")
    private String nombreEquipoCliente;

    @Value("${app.cliente.url-liga:}")
    private String urlLigaCliente;

    @Transactional
    public synchronized Equipo obtenerOCrearEquipoCliente() {
        List<Equipo> existentes = equipoRepository.findAll();
        if (!existentes.isEmpty()) {
            return existentes.get(0);
        }
        Equipo nuevo = Equipo.builder()
                .id(UUID.randomUUID())
                .nombre(StringUtils.hasText(nombreEquipoCliente) ? nombreEquipoCliente.trim() : "EPOPEYA")
                .urlLigaOficial(StringUtils.hasText(urlLigaCliente) ? urlLigaCliente.trim() : null)
                .updatedAt(Instant.now())
                .build();
        return equipoRepository.save(nuevo);
    }

    @Transactional
    public EstadoOnboardingResponse obtenerEstadoInicial() {
        Equipo equipo = obtenerOCrearEquipoCliente();
        boolean hayJugadores = !jugadorRepository
                .findByEquipoIdAndEliminadoFalseOrderByNombreAscApellidosAsc(equipo.getId())
                .isEmpty();
        return new EstadoOnboardingResponse(equipo.getId(), equipo.getNombre(), hayJugadores);
    }

    @Transactional
    public synchronized TeamSnapshotResponse activarCapitanInicial(ActivarCapitanInicialRequest request) {
        Equipo equipo = obtenerOCrearEquipoCliente();
        List<Jugador> activos = jugadorRepository
                .findByEquipoIdAndEliminadoFalseOrderByNombreAscApellidosAsc(equipo.getId());
        if (!activos.isEmpty()) {
            throw new ForbiddenOperationException(
                    "El equipo ya ha sido inicializado y cuenta con un capitán asignado. Pide tu código de acceso al capitán."
            );
        }

        Instant ahora = Instant.now();
        LocalDate fechaNacimiento = LocalDate.parse(request.fechaNacimiento().trim());
        String codigoCapitan = codigoAccesoGenerator.resolverCodigoUnico(equipo.getNombre(), null);

        Jugador capitan = Jugador.builder()
                .id(UUID.randomUUID())
                .equipo(equipo)
                .nombre(request.nombre().trim())
                .apellidos(request.apellidos().trim())
                .fechaNacimiento(fechaNacimiento)
                .posicion(request.posicion())
                .rol(Rol.CAPITAN)
                .codigoAcceso(codigoCapitan)
                .eliminado(false)
                .updatedAt(ahora)
                .build();
        capitan = jugadorRepository.save(capitan);

        return snapshotService.construirSnapshot(capitan.getId());
    }

    @Transactional(readOnly = true)
    public TeamSnapshotResponse accederConCodigo(AccederConCodigoRequest request) {
        String codigo = request.codigoAcceso().trim().toUpperCase();
        Jugador jugador = jugadorRepository.findByCodigoAccesoIgnoreCaseAndEliminadoFalse(codigo)
                .orElseThrow(() -> new UnauthorizedAccessException(
                        "No existe ningún jugador activo con el código '" + codigo + "'."
                ));
        return snapshotService.construirSnapshot(jugador.getId());
    }
}
