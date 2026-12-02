package com.ecoembes.externo;

import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Locale;

@Component
public class FactoriaPasarelasPlanta {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String plasSbHost;
    private final int plasSbPort;
    private final String contSocketHost;
    private final int contSocketPort;

    public FactoriaPasarelasPlanta(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${plantas.plassb.host}") String plasSbHost,
            @Value("${plantas.plassb.port}") int plasSbPort,
            @Value("${plantas.contsocket.host}") String contSocketHost,
            @Value("${plantas.contsocket.port}") int contSocketPort) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.plasSbHost = plasSbHost;
        this.plasSbPort = plasSbPort;
        this.contSocketHost = contSocketHost;
        this.contSocketPort = contSocketPort;
    }

    public PasarelaPlanta obtenerPasarela(String idPlanta) {
        if (idPlanta == null || idPlanta.isBlank()) {
            throw new ExcepcionNoEncontrado("El identificador de planta no puede estar vacío");
        }
        return switch (idPlanta.trim().toUpperCase(Locale.ROOT)) {
            case "PLASSB" -> new PasarelaPlasSB(restTemplate, objectMapper, plasSbHost, plasSbPort);
            case "CONTSOCKET" -> new PasarelaContSocket(contSocketHost, contSocketPort);
            default -> throw new ExcepcionNoEncontrado(
                    "No existe pasarela configurada para la planta: " + idPlanta);
        };
    }
}
