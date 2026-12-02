package com.ecoembes.externo;

import java.time.LocalDate;

public record NotificacionPlasSBExternaDTO(
        LocalDate fecha,
        int totalContenedores,
        double toneladasEstimadas
) {
}
