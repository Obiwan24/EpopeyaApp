package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.Jornada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JornadaRepository extends JpaRepository<Jornada, UUID> {

    List<Jornada> findByEquipoIdAndEliminadaFalseOrderByNumeroDesc(UUID equipoId);
}
