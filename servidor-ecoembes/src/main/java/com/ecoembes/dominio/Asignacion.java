package com.ecoembes.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "asignaciones")
public class Asignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "planta_id", nullable = false)
    private PlantaReciclaje planta;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "personal_id", nullable = false)
    private PersonalEcoembes personal;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "asignacion_contenedores",
            joinColumns = @JoinColumn(name = "asignacion_id"),
            inverseJoinColumns = @JoinColumn(name = "contenedor_id")
    )
    private List<Contenedor> contenedores = new ArrayList<>();

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "toneladas_estimadas", nullable = false)
    private double toneladasEstimadas;

    protected Asignacion() {
    }

    public Asignacion(PlantaReciclaje planta, PersonalEcoembes personal,
                      List<Contenedor> contenedores, LocalDate fecha,
                      double toneladasEstimadas) {
        this.planta = planta;
        this.personal = personal;
        this.contenedores = new ArrayList<>(contenedores);
        this.fecha = fecha;
        this.toneladasEstimadas = toneladasEstimadas;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return id != null ? String.format("ASIG-%03d", id) : null;
    }

    public PlantaReciclaje getPlanta() {
        return planta;
    }

    public PersonalEcoembes getPersonal() {
        return personal;
    }

    public List<Contenedor> getContenedores() {
        return contenedores;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public double getToneladasEstimadas() {
        return toneladasEstimadas;
    }
}
