package com.contsocket.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record RegistroNotificacion(
        LocalDate fecha,
        int totalContenedores,
        double toneladasEstimadas,
        LocalDateTime fechaRecepcion
) {
}
