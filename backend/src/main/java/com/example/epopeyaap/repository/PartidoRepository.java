package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.Partido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PartidoRepository extends JpaRepository<Partido, UUID> {

    List<Partido> findByJornadaIdOrderByNumeroPartidoAsc(UUID jornadaId);

    @EntityGraph(attributePaths = {"jugadorLocal1", "jugadorLocal2", "jornada"})
    List<Partido> findByJornadaIdInOrderByNumeroPartidoAsc(Collection<UUID> jornadaIds);
}
