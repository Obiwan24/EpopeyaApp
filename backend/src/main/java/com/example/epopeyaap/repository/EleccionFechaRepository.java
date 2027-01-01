package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.EleccionFecha;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EleccionFechaRepository extends JpaRepository<EleccionFecha, UUID> {

    @EntityGraph(attributePaths = {"jornada"})
    List<EleccionFecha> findByEquipoIdAndEliminadaFalseOrderByUpdatedAtDesc(UUID equipoId);

    List<EleccionFecha> findByJornadaId(UUID jornadaId);
}
