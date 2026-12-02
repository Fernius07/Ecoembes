package com.contsocket.servidor;

import com.contsocket.protocolo.ProcesadorComandosContSocket;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class ServidorContSocket {

    private final int puertoConfigurado;
    private final ProcesadorComandosContSocket procesador;
    private final ExecutorService poolHilos = Executors.newCachedThreadPool();
    private final AtomicBoolean ejecutando = new AtomicBoolean(false);
    private ServerSocket serverSocket;

    public ServidorContSocket(int puertoConfigurado, ProcesadorComandosContSocket procesador) {
        this.puertoConfigurado = puertoConfigurado;
        this.procesador = procesador;
    }

    public void iniciar() throws IOException {
        serverSocket = new ServerSocket(puertoConfigurado);
        ejecutando.set(true);
        System.out.println("[ContSocket Ltd.] Servidor TCP escuchando en el puerto " + serverSocket.getLocalPort());
        Thread hiloAceptador = new Thread(this::bucleAceptacion, "contsocket-acceptor");
        hiloAceptador.start();
    }

    private void bucleAceptacion() {
        while (ejecutando.get() && !serverSocket.isClosed()) {
            try {
                Socket cliente = serverSocket.accept();
                poolHilos.submit(new ManejadorClienteContSocket(cliente, procesador));
            } catch (IOException ex) {
                if (ejecutando.get()) {
                    System.err.println("[ContSocket Ltd.] Error aceptando conexión: " + ex.getMessage());
                }
            }
        }
    }

    public int getPuertoLocal() {
        return serverSocket != null ? serverSocket.getLocalPort() : puertoConfigurado;
    }

    public void detener() {
        ejecutando.set(false);
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // Cierre ordenado en apagado
            }
        }
        poolHilos.shutdownNow();
        System.out.println("[ContSocket Ltd.] Servidor TCP detenido.");
    }
}
