package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.MutacionProcesada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MutacionProcesadaRepository extends JpaRepository<MutacionProcesada, UUID> {
}
