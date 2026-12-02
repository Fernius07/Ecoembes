package com.plassb.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Respuesta de error del servidor PlasSB")
public record ErrorDTO(
        @Schema(description = "Fecha y hora del error", example = "2026-12-02T17:00:00")
        LocalDateTime fechaHora,

        @Schema(description = "Código HTTP", example = "400")
        int estado,

        @Schema(description = "Tipo de error", example = "Petición inválida")
        String error,

        @Schema(description = "Detalle del error", example = "Capacidad disponible insuficiente")
        String mensaje,

        @Schema(description = "Ruta invocada", example = "/api/plassb/asignaciones")
        String ruta
) {
}
