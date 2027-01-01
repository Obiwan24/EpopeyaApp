package com.example.epopeyaap.repository;

import com.example.epopeyaap.model.entity.Jugador;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JugadorRepository extends JpaRepository<Jugador, UUID> {

    @EntityGraph(attributePaths = {"equipo"})
    Optional<Jugador> findByCodigoAccesoIgnoreCaseAndEliminadoFalse(String codigoAcceso);

    boolean existsByCodigoAccesoIgnoreCase(String codigoAcceso);

    List<Jugador> findByEquipoIdOrderByNombreAscApellidosAsc(UUID equipoId);

    List<Jugador> findByEquipoIdAndEliminadoFalseOrderByNombreAscApellidosAsc(UUID equipoId);
}
