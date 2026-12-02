package com.contsocket.servidor;

import com.contsocket.protocolo.ProcesadorComandosContSocket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ManejadorClienteContSocket implements Runnable {

    private final Socket socket;
    private final ProcesadorComandosContSocket procesador;

    public ManejadorClienteContSocket(Socket socket, ProcesadorComandosContSocket procesador) {
        this.socket = socket;
        this.procesador = procesador;
    }

    @Override
    public void run() {
        try (Socket cliente = this.socket;
             BufferedReader entrada = new BufferedReader(
                     new InputStreamReader(cliente.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter salida = new PrintWriter(
                     new OutputStreamWriter(cliente.getOutputStream(), StandardCharsets.UTF_8), true)) {

            String peticion = entrada.readLine();
            String respuesta = procesador.procesar(peticion);
            salida.println(respuesta);
        } catch (IOException ex) {
            System.err.println("[ContSocket Ltd.] Error atendiendo cliente: " + ex.getMessage());
        }
    }
}
