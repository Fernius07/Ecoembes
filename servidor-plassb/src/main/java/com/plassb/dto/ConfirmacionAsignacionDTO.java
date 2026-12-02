package com.plassb.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "Confirmación de asignación registrada en PlasSB")
public record ConfirmacionAsignacionDTO(
        @Schema(description = "Identificador de la notificación registrada", example = "1")
        Long idNotificacion,

        @Schema(description = "Fecha de la asignación (yyyy-MM-dd)", example = "2026-12-02")
        LocalDate fecha,

        @Schema(description = "Número total de contenedores asignados", example = "2")
        int totalContenedores,

        @Schema(description = "Toneladas estimadas recibidas", example = "0.105")
        double toneladasEstimadas,

        @Schema(description = "Capacidad disponible restante en esa fecha", example = "1.395")
        double toneladasDisponiblesRestantes,

        @Schema(description = "Fecha y hora de recepción", example = "2026-12-02T17:00:00")
        LocalDateTime fechaRecepcion
) {
}
