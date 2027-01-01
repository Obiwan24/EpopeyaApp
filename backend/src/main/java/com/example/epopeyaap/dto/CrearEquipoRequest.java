package com.example.epopeyaap.dto;

import com.example.epopeyaap.enums.Posicion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CrearEquipoRequest(
        UUID equipoId,
        @NotBlank(message = "El nombre del equipo es obligatorio")
        String nombreEquipo,
        String urlLigaOficial,
        UUID capitanId,
        @NotBlank(message = "El nombre del capitán es obligatorio")
        String nombreCapitan,
        @NotBlank(message = "Los apellidos del capitán son obligatorios")
        String apellidosCapitan,
        @NotBlank(message = "La fecha de nacimiento es obligatoria (YYYY-MM-DD)")
        String fechaNacimientoCapitan,
        @NotNull(message = "La posición es obligatoria")
        Posicion posicionCapitan
) {
}
