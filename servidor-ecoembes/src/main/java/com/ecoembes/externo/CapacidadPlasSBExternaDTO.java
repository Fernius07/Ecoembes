package com.ecoembes.externo;

import java.time.LocalDate;

public record CapacidadPlasSBExternaDTO(
        LocalDate fecha,
        double toneladasMaximas,
        double toneladasDisponibles
) {
}
