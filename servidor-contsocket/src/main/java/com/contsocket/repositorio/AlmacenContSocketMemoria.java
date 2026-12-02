package com.contsocket.repositorio;

import com.contsocket.dominio.CapacidadDiaria;
import com.contsocket.dominio.RegistroNotificacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class AlmacenContSocketMemoria {

    private final Map<LocalDate, CapacidadDiaria> capacidadesPorFecha = new ConcurrentHashMap<>();
    private final List<RegistroNotificacion> notificaciones = new CopyOnWriteArrayList<>();

    public AlmacenContSocketMemoria() {
        inicializarDatos();
    }

    public final void inicializarDatos() {
        capacidadesPorFecha.clear();
        notificaciones.clear();
        LocalDate hoy = LocalDate.now();
        for (int i = 0; i <= 10; i++) {
            LocalDate fecha = hoy.plusDays(i);
            double capacidad = (i == 0) ? 0.04 : 2.00;
            capacidadesPorFecha.put(fecha, new CapacidadDiaria(fecha, capacidad, capacidad));
        }
    }

    public double consultarCapacidad(LocalDate fecha) {
        CapacidadDiaria capacidad = obtenerCapacidadObligatoria(fecha);
        return capacidad.getToneladasDisponibles();
    }

    public double registrarAsignacion(LocalDate fecha, int totalContenedores, double toneladasEstimadas) {
        if (totalContenedores <= 0 || toneladasEstimadas < 0.0) {
            throw new ExcepcionContSocket("PETICION_INVALIDA",
                    "El total de contenedores debe ser positivo y las toneladas no pueden ser negativas");
        }
        CapacidadDiaria capacidad = obtenerCapacidadObligatoria(fecha);
        synchronized (capacidad) {
            if (!capacidad.reservarSiHayCapacidad(toneladasEstimadas)) {
                throw new ExcepcionContSocket("CAPACIDAD_INSUFICIENTE", String.format(Locale.US,
                        "Capacidad disponible insuficiente en ContSocket Ltd. para el día %s: se necesitan %.4f t y solo hay %.4f t disponibles",
                        fecha, toneladasEstimadas, capacidad.getToneladasDisponibles()));
            }
            notificaciones.add(new RegistroNotificacion(fecha, totalContenedores, toneladasEstimadas, LocalDateTime.now()));
            return capacidad.getToneladasDisponibles();
        }
    }

    public List<RegistroNotificacion> obtenerNotificaciones() {
        return Collections.unmodifiableList(notificaciones);
    }

    private CapacidadDiaria obtenerCapacidadObligatoria(LocalDate fecha) {
        if (fecha == null) {
            throw new ExcepcionContSocket("PETICION_INVALIDA", "La fecha es obligatoria");
        }
        CapacidadDiaria capacidad = capacidadesPorFecha.get(fecha);
        if (capacidad == null) {
            throw new ExcepcionContSocket("FECHA_NO_DISPONIBLE",
                    "ContSocket no tiene capacidad registrada para la fecha " + fecha);
        }
        return capacidad;
    }

    public static class ExcepcionContSocket extends RuntimeException {
        private final String codigo;

        public ExcepcionContSocket(String codigo, String mensaje) {
            super(mensaje);
            this.codigo = codigo;
        }

        public String getCodigo() {
            return codigo;
        }
    }
}
