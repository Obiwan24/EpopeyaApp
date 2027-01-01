package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.Equipo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EquipoRepository extends JpaRepository<Equipo, UUID> {
}
