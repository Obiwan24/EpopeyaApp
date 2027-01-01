package com.example.epopeyaap.model.entity;

import com.example.epopeyaap.enums.EstadoPartido;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "partidos", indexes = {
        @Index(name = "idx_partidos_jornada", columnList = "jornada_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Partido {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jornada_id", nullable = false)
    private Jornada jornada;

    @Column(nullable = false)
    private Integer numeroPartido;

    private String lugar;

    private LocalDateTime fechaHora;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_local_1_id")
    private Jugador jugadorLocal1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_local_2_id")
    private Jugador jugadorLocal2;

    private String parejaVisitante1;
    private String parejaVisitante2;

    private String resultado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private EstadoPartido estado = EstadoPartido.PENDIENTE;

    private Boolean ganado;

    @Column(nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
