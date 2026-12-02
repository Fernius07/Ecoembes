package com.contsocket;

import com.contsocket.protocolo.ProcesadorComandosContSocket;
import com.contsocket.repositorio.AlmacenContSocketMemoria;
import com.contsocket.servidor.ServidorContSocket;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ContSocketApplication {

    public static void main(String[] args) throws IOException {
        int puerto = resolverPuerto(args);
        AlmacenContSocketMemoria almacen = new AlmacenContSocketMemoria();
        ProcesadorComandosContSocket procesador = new ProcesadorComandosContSocket(almacen);
        ServidorContSocket servidor = new ServidorContSocket(puerto, procesador);

        Runtime.getRuntime().addShutdownHook(new Thread(servidor::detener));
        servidor.iniciar();
    }

    private static int resolverPuerto(String[] args) throws IOException {
        if (args != null && args.length > 0) {
            return Integer.parseInt(args[0].trim());
        }
        String propSistema = System.getProperty("contsocket.port");
        if (propSistema != null && !propSistema.isBlank()) {
            return Integer.parseInt(propSistema.trim());
        }
        Properties propiedades = new Properties();
        try (InputStream entrada = ContSocketApplication.class.getClassLoader()
                .getResourceAsStream("config.properties")) {
            if (entrada == null) {
                throw new IllegalStateException("No se encontró config.properties en el classpath");
            }
            propiedades.load(entrada);
        }
        return Integer.parseInt(propiedades.getProperty("contsocket.port", "9090").trim());
    }
}
