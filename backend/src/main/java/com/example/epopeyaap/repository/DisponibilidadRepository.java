package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.Disponibilidad;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DisponibilidadRepository extends JpaRepository<Disponibilidad, UUID> {

    Optional<Disponibilidad> findByJornadaIdAndJugadorId(UUID jornadaId, UUID jugadorId);

    List<Disponibilidad> findByJornadaId(UUID jornadaId);

    @EntityGraph(attributePaths = {"jornada", "jugador"})
    List<Disponibilidad> findByJornadaIdIn(Collection<UUID> jornadaIds);
}
