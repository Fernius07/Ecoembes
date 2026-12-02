package com.plassb.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones_asignacion")
public class NotificacionAsignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "total_contenedores", nullable = false)
    private int totalContenedores;

    @Column(name = "toneladas_estimadas", nullable = false)
    private double toneladasEstimadas;

    @Column(name = "fecha_recepcion", nullable = false)
    private LocalDateTime fechaRecepcion;

    protected NotificacionAsignacion() {
    }

    public NotificacionAsignacion(LocalDate fecha, int totalContenedores, double toneladasEstimadas,
                                  LocalDateTime fechaRecepcion) {
        this.fecha = fecha;
        this.totalContenedores = totalContenedores;
        this.toneladasEstimadas = toneladasEstimadas;
        this.fechaRecepcion = fechaRecepcion;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public int getTotalContenedores() {
        return totalContenedores;
    }

    public double getToneladasEstimadas() {
        return toneladasEstimadas;
    }

    public LocalDateTime getFechaRecepcion() {
        return fechaRecepcion;
    }
}
