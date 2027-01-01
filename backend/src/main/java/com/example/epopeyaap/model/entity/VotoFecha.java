package com.example.epopeyaap.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "votos_fecha", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"opcion_fecha_id", "jugador_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VotoFecha {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opcion_fecha_id", nullable = false)
    private OpcionFecha opcionFecha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jugador_id", nullable = false)
    private Jugador jugador;

    @Column(nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
