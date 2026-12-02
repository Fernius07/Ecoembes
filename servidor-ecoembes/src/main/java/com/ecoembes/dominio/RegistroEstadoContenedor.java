package com.ecoembes.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

@Entity
@Table(
        name = "registros_estado_contenedor",
        uniqueConstraints = @UniqueConstraint(columnNames = {"contenedor_id", "fecha"})
)
public class RegistroEstadoContenedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contenedor_id", nullable = false)
    private Contenedor contenedor;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "toneladas", nullable = false)
    private double toneladas;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_llenado", nullable = false, length = 16)
    private NivelLlenado nivelLlenado;

    protected RegistroEstadoContenedor() {
    }

    public RegistroEstadoContenedor(Contenedor contenedor, LocalDate fecha, double toneladas, NivelLlenado nivelLlenado) {
        this.contenedor = contenedor;
        this.fecha = fecha;
        this.toneladas = toneladas;
        this.nivelLlenado = nivelLlenado;
    }

    public void actualizar(double toneladas, NivelLlenado nivelLlenado) {
        this.toneladas = toneladas;
        this.nivelLlenado = nivelLlenado;
    }

    public Long getId() {
        return id;
    }

    public Contenedor getContenedor() {
        return contenedor;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public double getToneladas() {
        return toneladas;
    }

    public NivelLlenado getNivelLlenado() {
        return nivelLlenado;
    }
}
