package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.Convocatoria;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConvocatoriaRepository extends JpaRepository<Convocatoria, UUID> {

    Optional<Convocatoria> findByPartidoId(UUID partidoId);

    @EntityGraph(attributePaths = {"partido", "jugador1", "jugador2"})
    List<Convocatoria> findByPartidoIdIn(Collection<UUID> partidoIds);
}
