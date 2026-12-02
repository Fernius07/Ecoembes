package com.plassb.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

@Schema(description = "Notificación de asignación recibida desde el Servidor Ecoembes")
public record NotificacionAsignacionDTO(
        @Schema(description = "Fecha de la asignación (yyyy-MM-dd)", example = "2026-12-02")
        @NotNull(message = "La fecha es obligatoria")
        LocalDate fecha,

        @Schema(description = "Número total de contenedores asignados", example = "2")
        @NotNull(message = "El total de contenedores es obligatorio")
        @Positive(message = "El total de contenedores debe ser mayor que cero")
        Integer totalContenedores,

        @Schema(description = "Cantidad estimada en toneladas", example = "0.105")
        @NotNull(message = "Las toneladas estimadas son obligatorias")
        @PositiveOrZero(message = "Las toneladas estimadas no pueden ser negativas")
        Double toneladasEstimadas
) {
}
