package com.ecoembes.externo;

import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class FactoriaPasarelasPlanta {

    private final ApplicationContext applicationContext;

    public FactoriaPasarelasPlanta(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    public PasarelaPlanta obtenerPasarela(String idPlanta) {
        if (idPlanta == null || idPlanta.isBlank()) {
            throw new ExcepcionNoEncontrado("El identificador de planta no puede estar vacío");
        }
        return switch (idPlanta.trim().toUpperCase(Locale.ROOT)) {
            case "PLASSB" -> applicationContext.getBean(PasarelaPlasSB.class);
            case "CONTSOCKET" -> applicationContext.getBean(PasarelaContSocket.class);
            default -> throw new ExcepcionNoEncontrado(
                    "No existe pasarela configurada para la planta: " + idPlanta);
        };
    }
}
