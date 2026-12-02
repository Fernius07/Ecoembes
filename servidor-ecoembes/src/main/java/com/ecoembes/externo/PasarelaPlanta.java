package com.ecoembes.externo;

import java.time.LocalDate;

public interface PasarelaPlanta {

    double consultarCapacidad(LocalDate fecha);

    void notificarAsignacion(LocalDate fecha, int totalContenedores, double toneladasEstimadas);
}
