package com.example.epopeyaap.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "elecciones_fecha", indexes = {
        @Index(name = "idx_elecciones_equipo", columnList = "equipo_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EleccionFecha {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipo_id", nullable = false)
    private Equipo equipo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jornada_id", nullable = false)
    private Jornada jornada;

    @Column(nullable = false)
    private String contrincante;

    @Column(nullable = false)
    @Builder.Default
    private boolean cerrada = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminada = false;

    @Column(nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
