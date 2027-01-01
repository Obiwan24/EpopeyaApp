package com.example.epopeyaap.dto;

import jakarta.validation.constraints.NotBlank;

public record AccederConCodigoRequest(
        @NotBlank(message = "Debes introducir tu código de jugador")
        String codigoAcceso
) {
}
