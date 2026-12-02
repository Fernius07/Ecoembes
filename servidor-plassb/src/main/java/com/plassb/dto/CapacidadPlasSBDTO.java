package com.plassb.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Capacidad disponible en toneladas de PlasSB para una fecha")
public record CapacidadPlasSBDTO(
        @Schema(description = "Fecha consultada (yyyy-MM-dd)", example = "2026-12-02")
        LocalDate fecha,

        @Schema(description = "Capacidad máxima diaria en toneladas", example = "1.5")
        double toneladasMaximas,

        @Schema(description = "Capacidad disponible restante en toneladas", example = "1.5")
        double toneladasDisponibles
) {
}
