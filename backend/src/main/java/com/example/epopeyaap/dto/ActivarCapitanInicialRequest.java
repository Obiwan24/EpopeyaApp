package com.example.epopeyaap.dto;

import com.example.epopeyaap.enums.Posicion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ActivarCapitanInicialRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,
        @NotBlank(message = "Los apellidos son obligatorios")
        String apellidos,
        @NotBlank(message = "La fecha de nacimiento es obligatoria (YYYY-MM-DD)")
        String fechaNacimiento,
        @NotNull(message = "La posición es obligatoria")
        Posicion posicion
) {
}
