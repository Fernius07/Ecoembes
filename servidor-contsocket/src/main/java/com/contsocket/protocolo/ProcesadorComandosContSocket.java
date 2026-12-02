package com.contsocket.protocolo;

import com.contsocket.repositorio.AlmacenContSocketMemoria;
import com.contsocket.repositorio.AlmacenContSocketMemoria.ExcepcionContSocket;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public class ProcesadorComandosContSocket {

    public static final String COMANDO_CONSULTAR_CAPACIDAD = "CONSULTAR_CAPACIDAD";
    public static final String COMANDO_NOTIFICAR_ASIGNACION = "NOTIFICAR_ASIGNACION";

    private final AlmacenContSocketMemoria almacen;

    public ProcesadorComandosContSocket(AlmacenContSocketMemoria almacen) {
        this.almacen = almacen;
    }

    public String procesar(String linea) {
        if (linea == null || linea.isBlank()) {
            return construirError("PETICION_INVALIDA", "Petición vacía");
        }

        String[] partes = linea.trim().split(";", -1);
        String comando = partes[0].trim().toUpperCase(Locale.ROOT);

        try {
            return switch (comando) {
                case COMANDO_CONSULTAR_CAPACIDAD -> procesarConsultaCapacidad(partes);
                case COMANDO_NOTIFICAR_ASIGNACION -> procesarNotificacionAsignacion(partes);
                default -> construirError("PETICION_INVALIDA", "Comando no reconocido: " + partes[0]);
            };
        } catch (ExcepcionContSocket ex) {
            return construirError(ex.getCodigo(), ex.getMessage());
        }
    }

    private String procesarConsultaCapacidad(String[] partes) {
        if (partes.length != 2) {
            return construirError("PETICION_INVALIDA",
                    "Formato esperado: CONSULTAR_CAPACIDAD;<YYYY-MM-DD>");
        }
        LocalDate fecha = parsearFecha(partes[1]);
        double disponibles = almacen.consultarCapacidad(fecha);
        return String.format(Locale.US, "OK;%.5f", disponibles);
    }

    private String procesarNotificacionAsignacion(String[] partes) {
        if (partes.length != 4) {
            return construirError("PETICION_INVALIDA",
                    "Formato esperado: NOTIFICAR_ASIGNACION;<YYYY-MM-DD>;<totalContenedores>;<toneladasEstimadas>");
        }
        LocalDate fecha = parsearFecha(partes[1]);
        int totalContenedores;
        double toneladasEstimadas;
        try {
            totalContenedores = Integer.parseInt(partes[2].trim());
            toneladasEstimadas = Double.parseDouble(partes[3].trim());
        } catch (NumberFormatException ex) {
            throw new ExcepcionContSocket("PETICION_INVALIDA", "Parámetros numéricos inválidos");
        }

        double restantes = almacen.registrarAsignacion(fecha, totalContenedores, toneladasEstimadas);
        System.out.printf(Locale.US,
                "[ContSocket Ltd.] Asignación recibida para %s: %d contenedores (%.4f t). Restante: %.4f t%n",
                fecha, totalContenedores, toneladasEstimadas, restantes);
        return String.format(Locale.US, "OK;%.5f", restantes);
    }

    private LocalDate parsearFecha(String valor) {
        try {
            return LocalDate.parse(valor.trim());
        } catch (DateTimeParseException ex) {
            throw new ExcepcionContSocket("PETICION_INVALIDA", "Formato de fecha inválido: " + valor);
        }
    }

    private String construirError(String codigo, String mensaje) {
        String limpio = mensaje == null ? "Error interno" : mensaje.replace(';', ',');
        return "ERROR;" + codigo + ";" + limpio;
    }
}
