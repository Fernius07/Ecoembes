package com.contsocket.dominio;

import java.time.LocalDate;

public class CapacidadDiaria {

    private final LocalDate fecha;
    private final double toneladasMaximas;
    private double toneladasDisponibles;

    public CapacidadDiaria(LocalDate fecha, double toneladasMaximas, double toneladasDisponibles) {
        this.fecha = fecha;
        this.toneladasMaximas = toneladasMaximas;
        this.toneladasDisponibles = toneladasDisponibles;
    }

    public synchronized boolean reservarSiHayCapacidad(double toneladas) {
        if (toneladas > this.toneladasDisponibles) {
            return false;
        }
        double actualizado = Math.round((this.toneladasDisponibles - toneladas) * 100000.0) / 100000.0;
        this.toneladasDisponibles = Math.max(0.0, actualizado);
        return true;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public double getToneladasMaximas() {
        return toneladasMaximas;
    }

    public synchronized double getToneladasDisponibles() {
        return toneladasDisponibles;
    }
}
