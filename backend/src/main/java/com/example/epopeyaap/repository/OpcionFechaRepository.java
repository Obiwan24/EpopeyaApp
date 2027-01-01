package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.OpcionFecha;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OpcionFechaRepository extends JpaRepository<OpcionFecha, UUID> {

    List<OpcionFecha> findByEleccionFechaIdOrderByFechaHoraAsc(UUID eleccionFechaId);

    @EntityGraph(attributePaths = {"eleccionFecha"})
    List<OpcionFecha> findByEleccionFechaIdInOrderByFechaHoraAsc(Collection<UUID> eleccionIds);
}
