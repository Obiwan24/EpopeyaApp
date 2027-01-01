package com.example.epopeyaap.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "opciones_fecha", indexes = {
        @Index(name = "idx_opciones_eleccion", columnList = "eleccion_fecha_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OpcionFecha {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "eleccion_fecha_id", nullable = false)
    private EleccionFecha eleccionFecha;

    @Column(nullable = false)
    private LocalDateTime fechaHora;
}
