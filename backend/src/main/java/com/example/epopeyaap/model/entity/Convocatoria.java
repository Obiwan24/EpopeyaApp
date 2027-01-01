package com.example.epopeyaap.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "convocatorias")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Convocatoria {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partido_id", nullable = false, unique = true)
    private Partido partido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_1_id")
    private Jugador jugador1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jugador_2_id")
    private Jugador jugador2;

    @Column(nullable = false)
    @Builder.Default
    private boolean confirmadoJugador1 = false;

    @Column(nullable = false)
    @Builder.Default
    private boolean confirmadoJugador2 = false;

    @Column(nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
