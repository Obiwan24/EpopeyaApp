package com.example.epopeyaap.model.entity;

import com.example.epopeyaap.enums.TipoMutacion;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "mutaciones_procesadas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MutacionProcesada {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID mutationId;

    @Column(nullable = false)
    private UUID equipoId;

    @Column(nullable = false)
    private UUID jugadorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMutacion tipo;

    @Column(nullable = false)
    @Builder.Default
    private Instant processedAt = Instant.now();
}
