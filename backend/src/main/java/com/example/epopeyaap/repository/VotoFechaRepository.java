package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.VotoFecha;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VotoFechaRepository extends JpaRepository<VotoFecha, UUID> {

    Optional<VotoFecha> findByOpcionFechaIdAndJugadorId(UUID opcionFechaId, UUID jugadorId);

    @EntityGraph(attributePaths = {"opcionFecha", "jugador"})
    List<VotoFecha> findByOpcionFechaIdIn(Collection<UUID> opcionIds);
}
