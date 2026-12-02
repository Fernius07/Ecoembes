package com.plassb.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "capacidades_diarias")
public class CapacidadDiaria {

    @Id
    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "toneladas_maximas", nullable = false)
    private double toneladasMaximas;

    @Column(name = "toneladas_disponibles", nullable = false)
    private double toneladasDisponibles;

    protected CapacidadDiaria() {
    }

    public CapacidadDiaria(LocalDate fecha, double toneladasMaximas, double toneladasDisponibles) {
        this.fecha = fecha;
        this.toneladasMaximas = toneladasMaximas;
        this.toneladasDisponibles = toneladasDisponibles;
    }

    public void reducirCapacidad(double toneladas) {
        double actualizado = Math.round((this.toneladasDisponibles - toneladas) * 100000.0) / 100000.0;
        this.toneladasDisponibles = Math.max(0.0, actualizado);
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public double getToneladasMaximas() {
        return toneladasMaximas;
    }

    public double getToneladasDisponibles() {
        return toneladasDisponibles;
    }
}
