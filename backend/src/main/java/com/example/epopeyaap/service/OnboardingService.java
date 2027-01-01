package com.example.epopeyaap.service;

import com.example.epopeyaap.dto.AccederConCodigoRequest;
import com.example.epopeyaap.dto.CrearEquipoRequest;
import com.example.epopeyaap.dto.TeamSnapshotResponse;
import com.example.epopeyaap.enums.Rol;
import com.example.epopeyaap.exception.UnauthorizedAccessException;
import com.example.epopeyaap.model.entity.Equipo;
import com.example.epopeyaap.model.entity.Jugador;
import com.example.epopeyaap.repository.EquipoRepository;
import com.example.epopeyaap.repository.JugadorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OnboardingService {

    private final EquipoRepository equipoRepository;
    private final JugadorRepository jugadorRepository;
    private final CodigoAccesoGenerator codigoAccesoGenerator;
    private final SnapshotService snapshotService;

    @Transactional
    public TeamSnapshotResponse crearEquipo(CrearEquipoRequest request) {
        UUID equipoId = request.equipoId() != null ? request.equipoId() : UUID.randomUUID();
        UUID capitanId = request.capitanId() != null ? request.capitanId() : UUID.randomUUID();

        Instant ahora = Instant.now();
        Equipo equipo = Equipo.builder()
                .id(equipoId)
                .nombre(request.nombreEquipo().trim())
                .urlLigaOficial(request.urlLigaOficial() != null && !request.urlLigaOficial().isBlank()
                        ? request.urlLigaOficial().trim()
                        : null)
                .updatedAt(ahora)
                .build();
        equipo = equipoRepository.save(equipo);

        LocalDate fechaNacimiento = LocalDate.parse(request.fechaNacimientoCapitan().trim());
        String codigoCapitan = codigoAccesoGenerator.resolverCodigoUnico(equipo.getNombre(), null);

        Jugador capitan = Jugador.builder()
                .id(capitanId)
                .equipo(equipo)
                .nombre(request.nombreCapitan().trim())
                .apellidos(request.apellidosCapitan().trim())
                .fechaNacimiento(fechaNacimiento)
                .posicion(request.posicionCapitan())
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
