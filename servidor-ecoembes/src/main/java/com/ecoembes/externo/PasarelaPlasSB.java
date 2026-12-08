package com.ecoembes.externo;

import com.ecoembes.dto.ErrorDTO;
import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import com.ecoembes.excepcion.ExcepcionPeticionInvalida;
import com.ecoembes.excepcion.ExcepcionServicioExterno;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;

@Component
public class PasarelaPlasSB implements PasarelaPlanta {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public PasarelaPlasSB(
            RestTemplate restTemplate,
            ObjectMapper objectMapper,
            @Value("${plantas.plassb.host}") String host,
            @Value("${plantas.plassb.port}") int port) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.baseUrl = "http://" + host + ":" + port + "/api/plassb";
    }

    @Override
    public double consultarCapacidad(LocalDate fecha) {
        String url = baseUrl + "/capacidad?fecha=" + fecha;
        try {
            CapacidadPlasSBExternaDTO respuesta = restTemplate.getForObject(url, CapacidadPlasSBExternaDTO.class);
            if (respuesta == null) {
                throw new ExcepcionServicioExterno("PlasSB devolvió una respuesta vacía al consultar capacidad");
            }
            return respuesta.toneladasDisponibles();
        } catch (HttpStatusCodeException ex) {
            throw traducirErrorHttp(ex);
        } catch (RestClientException ex) {
            throw new ExcepcionServicioExterno("No se pudo conectar con el servicio externo PlasSB: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void notificarAsignacion(LocalDate fecha, int totalContenedores, double toneladasEstimadas) {
        String url = baseUrl + "/asignaciones";
        NotificacionPlasSBExternaDTO cuerpo = new NotificacionPlasSBExternaDTO(
                fecha, totalContenedores, toneladasEstimadas);
        try {
            restTemplate.postForEntity(url, cuerpo, String.class);
        } catch (HttpStatusCodeException ex) {
            throw traducirErrorHttp(ex);
        } catch (RestClientException ex) {
            throw new ExcepcionServicioExterno("No se pudo conectar con el servicio externo PlasSB: " + ex.getMessage(), ex);
        }
    }

    private RuntimeException traducirErrorHttp(HttpStatusCodeException ex) {
        String mensaje = extraerMensajeError(ex);
        if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
            return new ExcepcionNoEncontrado(mensaje);
        }
        if (ex.getStatusCode() == HttpStatus.BAD_REQUEST) {
            return new ExcepcionPeticionInvalida(mensaje);
        }
        return new ExcepcionServicioExterno("Error HTTP desde PlasSB (" + ex.getStatusCode().value() + "): " + mensaje, ex);
    }

    private String extraerMensajeError(HttpStatusCodeException ex) {
        String cuerpo = ex.getResponseBodyAsString();
        if (cuerpo != null && !cuerpo.isBlank()) {
            try {
                ErrorDTO errorDTO = objectMapper.readValue(cuerpo, ErrorDTO.class);
                if (errorDTO.mensaje() != null && !errorDTO.mensaje().isBlank()) {
                    return errorDTO.mensaje();
                }
            } catch (Exception ignored) {
                // Si el cuerpo no es JSON ErrorDTO, devolvemos texto alternativo
            }
        }
        return ex.getStatusText();
    }
}
