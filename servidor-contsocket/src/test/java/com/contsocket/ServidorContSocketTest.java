package com.contsocket;

import com.contsocket.protocolo.ProcesadorComandosContSocket;
import com.contsocket.repositorio.AlmacenContSocketMemoria;
import com.contsocket.servidor.ServidorContSocket;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServidorContSocketTest {

    private AlmacenContSocketMemoria almacen;
    private ServidorContSocket servidor;

    @BeforeEach
    void iniciarServidor() throws IOException {
        almacen = new AlmacenContSocketMemoria();
        ProcesadorComandosContSocket procesador = new ProcesadorComandosContSocket(almacen);
        servidor = new ServidorContSocket(0, procesador);
        servidor.iniciar();
    }

    @AfterEach
    void detenerServidor() {
        if (servidor != null) {
            servidor.detener();
        }
    }

    @Test
    void testConsultarYNotificarAsignacionPorSocket() throws IOException {
        LocalDate manana = LocalDate.now().plusDays(1);

        String consultaInicial = enviarComando("CONSULTAR_CAPACIDAD;" + manana);
        assertTrue(consultaInicial.startsWith("OK;"));
        double inicial = Double.parseDouble(consultaInicial.split(";")[1]);
        assertEquals(2.00, inicial, 0.0001);

        String notificacion = enviarComando("NOTIFICAR_ASIGNACION;" + manana + ";2;0.15");
        assertTrue(notificacion.startsWith("OK;"));
        double restante = Double.parseDouble(notificacion.split(";")[1]);
        assertEquals(1.85, restante, 0.0001);

        String consultaPosterior = enviarComando("CONSULTAR_CAPACIDAD;" + manana);
        assertEquals(1.85, Double.parseDouble(consultaPosterior.split(";")[1]), 0.0001);
        assertEquals(1, almacen.obtenerNotificaciones().size());
    }

    @Test
    void testErrorCapacidadInsuficiente() throws IOException {
        LocalDate hoy = LocalDate.now();
        String respuesta = enviarComando("NOTIFICAR_ASIGNACION;" + hoy + ";1;0.10");
        assertTrue(respuesta.startsWith("ERROR;CAPACIDAD_INSUFICIENTE;"));
    }

    @Test
    void testErrorFechaFueraDeRangoYComandoInvalido() throws IOException {
        LocalDate lejana = LocalDate.now().plusDays(20);
        String respuestaFecha = enviarComando("CONSULTAR_CAPACIDAD;" + lejana);
        assertTrue(respuestaFecha.startsWith("ERROR;FECHA_NO_DISPONIBLE;"));

        String respuestaComando = enviarComando("OTRO_COMANDO;123");
        assertTrue(respuestaComando.startsWith("ERROR;PETICION_INVALIDA;"));
    }

    private String enviarComando(String comando) throws IOException {
        try (Socket socket = new Socket("localhost", servidor.getPuertoLocal());
             PrintWriter salida = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            salida.println(comando);
            return entrada.readLine();
        }
    }
}
