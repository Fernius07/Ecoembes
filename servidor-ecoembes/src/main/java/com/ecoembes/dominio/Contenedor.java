package com.ecoembes.dominio;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Entity
@Table(name = "contenedores")
public class Contenedor {

    @Id
    @Column(name = "id", nullable = false, length = 32)
    private String id;

    @Column(name = "direccion", nullable = false, length = 200)
    private String direccion;

    @Column(name = "codigo_postal", nullable = false, length = 16)
    private String codigoPostal;

    @Column(name = "capacidad_inicial", nullable = false)
    private double capacidadInicial;

    @OneToMany(mappedBy = "contenedor", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("fecha ASC")
    private List<RegistroEstadoContenedor> historial = new ArrayList<>();

    protected Contenedor() {
    }

    public Contenedor(String id, String direccion, String codigoPostal, double capacidadInicial) {
        this.id = id;
        this.direccion = direccion;
        this.codigoPostal = codigoPostal;
        this.capacidadInicial = capacidadInicial;
        this.historial = new ArrayList<>();
    }

    public synchronized RegistroEstadoContenedor registrarEstado(LocalDate fecha, double toneladas, NivelLlenado nivel) {
        Optional<RegistroEstadoContenedor> existente = obtenerEstadoEnFecha(fecha);
        if (existente.isPresent()) {
            RegistroEstadoContenedor registro = existente.get();
            registro.actualizar(toneladas, nivel);
            return registro;
        }
        RegistroEstadoContenedor registro = new RegistroEstadoContenedor(this, fecha, toneladas, nivel);
        historial.add(registro);
        historial.sort(Comparator.comparing(RegistroEstadoContenedor::getFecha));
        return registro;
    }

    public synchronized void vaciar(LocalDate fecha) {
        registrarEstado(fecha, 0.0, NivelLlenado.VERDE);
    }

    public synchronized Optional<RegistroEstadoContenedor> obtenerUltimoEstado() {
        return historial.isEmpty()
                ? Optional.empty()
                : Optional.of(historial.get(historial.size() - 1));
    }

    public synchronized Optional<RegistroEstadoContenedor> obtenerEstadoEnFecha(LocalDate fecha) {
        return historial.stream()
                .filter(r -> r.getFecha().equals(fecha))
                .findFirst();
    }

    public synchronized List<RegistroEstadoContenedor> obtenerHistorialEntreFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        return historial.stream()
                .filter(r -> !r.getFecha().isBefore(fechaInicio) && !r.getFecha().isAfter(fechaFin))
                .sorted(Comparator.comparing(RegistroEstadoContenedor::getFecha))
                .collect(Collectors.toList());
    }

    public String getId() {
        return id;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getCodigoPostal() {
        return codigoPostal;
    }

    public double getCapacidadInicial() {
        return capacidadInicial;
    }

    public double getToneladasActuales() {
        return obtenerUltimoEstado().map(RegistroEstadoContenedor::getToneladas).orElse(0.0);
    }

    public NivelLlenado getNivelLlenado() {
        return obtenerUltimoEstado().map(RegistroEstadoContenedor::getNivelLlenado).orElse(NivelLlenado.VERDE);
    }

    public List<RegistroEstadoContenedor> getHistorial() {
        return historial;
    }
}
