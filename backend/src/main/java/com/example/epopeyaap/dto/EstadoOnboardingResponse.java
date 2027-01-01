package com.example.epopeyaap.dto;

import java.util.UUID;

public record EstadoOnboardingResponse(
        UUID equipoId,
        String nombreEquipo,
        boolean capitanAsignado
) {
}
