package com.ecoembes.externo;

import com.ecoembes.excepcion.ExcepcionPeticionInvalida;
import com.ecoembes.excepcion.ExcepcionServicioExterno;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;

@Component
public class PasarelaContSocket implements PasarelaPlanta {

    private static final int TIMEOUT_MS = 5000;

    private final String host;
    private final int port;

    public PasarelaContSocket(
            @Value("${plantas.contsocket.host}") String host,
            @Value("${plantas.contsocket.port}") int port) {
        this.host = host;
        this.port = port;
    }

    @Override
    public double consultarCapacidad(LocalDate fecha) {
        String respuesta = enviarComando("CONSULTAR_CAPACIDAD;" + fecha);
        String[] partes = respuesta.split(";", 3);
        if ("OK".equals(partes[0]) && partes.length >= 2) {
            try {
                return Double.parseDouble(partes[1].trim());
            } catch (NumberFormatException ex) {
                throw new ExcepcionServicioExterno("Respuesta numérica inválida de ContSocket: " + respuesta, ex);
            }
        }
        throw traducirErrorSocket(respuesta, partes);
    }

    @Override
    public void notificarAsignacion(LocalDate fecha, int totalContenedores, double toneladasEstimadas) {
        String comando = String.format(Locale.US, "NOTIFICAR_ASIGNACION;%s;%d;%.5f",
                fecha, totalContenedores, toneladasEstimadas);
        String respuesta = enviarComando(comando);
        String[] partes = respuesta.split(";", 3);
        if ("OK".equals(partes[0])) {
            return;
        }
        throw traducirErrorSocket(respuesta, partes);
    }

    private String enviarComando(String comando) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
            socket.setSoTimeout(TIMEOUT_MS);

            try (PrintWriter salida = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                salida.println(comando);
                String respuesta = entrada.readLine();
                if (respuesta == null || respuesta.isBlank()) {
                    throw new ExcepcionServicioExterno("El servidor ContSocket cerró la conexión sin responder");
                }
                return respuesta;
            }
        } catch (IOException ex) {
            throw new ExcepcionServicioExterno("No se pudo conectar con el servicio externo ContSocket ("
                    + host + ":" + port + "): " + ex.getMessage(), ex);
        }
    }

    private RuntimeException traducirErrorSocket(String respuestaCompleta, String[] partes) {
        if ("ERROR".equals(partes[0]) && partes.length >= 3) {
            String codigo = partes[1].trim();
            String mensaje = partes[2].trim();
            if ("CAPACIDAD_INSUFICIENTE".equals(codigo)
                    || "FECHA_NO_DISPONIBLE".equals(codigo)
                    || "PETICION_INVALIDA".equals(codigo)) {
                return new ExcepcionPeticionInvalida(mensaje);
            }
            return new ExcepcionServicioExterno("Error de ContSocket (" + codigo + "): " + mensaje);
        }
        return new ExcepcionServicioExterno("Respuesta inesperada de ContSocket: " + respuestaCompleta);
    }
}
