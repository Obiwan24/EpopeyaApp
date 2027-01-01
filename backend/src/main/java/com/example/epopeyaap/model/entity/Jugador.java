package com.example.epopeyaap.model.entity;

import com.example.epopeyaap.enums.Posicion;
import com.example.epopeyaap.enums.Rol;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "jugadores", indexes = {
        @Index(name = "idx_jugadores_equipo", columnList = "equipo_id"),
        @Index(name = "idx_jugadores_codigo", columnList = "codigo_acceso", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Jugador {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipo_id", nullable = false)
    private Equipo equipo;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String apellidos;

    @Column(nullable = false)
    private LocalDate fechaNacimiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Posicion posicion = Posicion.AMBOS;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Rol rol = Rol.JUGADOR;

    @Column(name = "codigo_acceso", unique = true, nullable = false, length = 24)
    private String codigoAcceso;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminado = false;

    @Column(nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
