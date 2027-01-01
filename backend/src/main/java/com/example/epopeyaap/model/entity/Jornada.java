package com.example.epopeyaap.model.entity;

import com.example.epopeyaap.enums.EstadoJornada;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "jornadas", indexes = {
        @Index(name = "idx_jornadas_equipo", columnList = "equipo_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Jornada {

    public static final String TEMPORADA_DEFECTO = "2026/2027";

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipo_id", nullable = false)
    private Equipo equipo;

    @Builder.Default
    private String temporada = TEMPORADA_DEFECTO;

    @Column(nullable = false)
    private Integer numero;

    @Column(nullable = false)
    private String equipoLocal;

    @Column(nullable = false)
    private String rival;

    @Column(nullable = false)
    @Builder.Default
    private boolean esLocal = true;

    private LocalDate fechaInicioRango;

    private LocalDate fechaFinRango;

    private LocalDateTime fechaHoraElegida;

    private LocalDateTime fechaLimiteEncuesta;

    private String motivoIncidencia;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private EstadoJornada estado = EstadoJornada.PENDIENTE;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminada = false;

    @Column(nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    public String getTemporadaEfectiva() {
        return (temporada == null || temporada.isBlank()) ? TEMPORADA_DEFECTO : temporada;
    }
}
