package com.ecoembes.servicio;

import com.ecoembes.dao.ContenedorDAO;
import com.ecoembes.dominio.Contenedor;
import com.ecoembes.dominio.NivelLlenado;
import com.ecoembes.dominio.RegistroEstadoContenedor;
import com.ecoembes.dto.ActualizarEstadoDTO;
import com.ecoembes.dto.ContenedorDTO;
import com.ecoembes.dto.CrearContenedorDTO;
import com.ecoembes.dto.EstadoContenedorDTO;
import com.ecoembes.ensamblador.EnsambladorDTO;
import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import com.ecoembes.excepcion.ExcepcionPeticionInvalida;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ServicioContenedores {

    private final ContenedorDAO contenedorDAO;
    private final EnsambladorDTO ensamblador;

    public ServicioContenedores(ContenedorDAO contenedorDAO, EnsambladorDTO ensamblador) {
        this.contenedorDAO = contenedorDAO;
        this.ensamblador = ensamblador;
    }

    @Transactional
    public ContenedorDTO crearContenedor(CrearContenedorDTO peticion) {
        if (peticion == null || peticion.id() == null || peticion.id().isBlank()
                || peticion.direccion() == null || peticion.direccion().isBlank()
                || peticion.codigoPostal() == null || peticion.codigoPostal().isBlank()
                || peticion.capacidadInicial() == null || peticion.capacidadInicial() <= 0) {
            throw new ExcepcionPeticionInvalida("Todos los datos del contenedor son obligatorios y la capacidad debe ser positiva");
        }

        String idNormalizado = peticion.id().trim();
        if (contenedorDAO.existsByIdIgnoreCase(idNormalizado)) {
            throw new ExcepcionPeticionInvalida("Ya existe un contenedor con el identificador: " + idNormalizado);
        }

        Contenedor contenedor = new Contenedor(
                idNormalizado,
                peticion.direccion().trim(),
                peticion.codigoPostal().trim(),
                peticion.capacidadInicial()
        );
        contenedor.registrarEstado(LocalDate.now(), 0.0, NivelLlenado.VERDE);
        Contenedor guardado = contenedorDAO.save(contenedor);
        return ensamblador.aContenedorDTO(guardado);
    }

    @Transactional(readOnly = true)
    public List<ContenedorDTO> obtenerContenedores() {
        return contenedorDAO.findAll().stream()
                .map(ensamblador::aContenedorDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EstadoContenedorDTO> obtenerContenedoresPorZona(String codigoPostal, LocalDate fecha) {
        if (codigoPostal == null || codigoPostal.isBlank() || fecha == null) {
            throw new ExcepcionPeticionInvalida("Debe indicar el código postal y la fecha");
        }
        List<Contenedor> contenedores = contenedorDAO.findByCodigoPostalIgnoreCase(codigoPostal.trim());
        List<EstadoContenedorDTO> resultado = new ArrayList<>();
        for (Contenedor contenedor : contenedores) {
            contenedor.obtenerEstadoEnFecha(fecha)
                    .ifPresent(registro -> resultado.add(ensamblador.aEstadoContenedorDTO(contenedor, registro)));
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<EstadoContenedorDTO> obtenerUsoContenedor(String id, LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaInicio == null || fechaFin == null) {
            throw new ExcepcionPeticionInvalida("Debe indicar la fecha de inicio y la fecha de fin");
        }
        if (fechaInicio.isAfter(fechaFin)) {
            throw new ExcepcionPeticionInvalida("La fecha de inicio (" + fechaInicio
                    + ") no puede ser posterior a la fecha de fin (" + fechaFin + ")");
        }
        Contenedor contenedor = contenedorDAO.findByIdIgnoreCase(id.trim())
                .orElseThrow(() -> new ExcepcionNoEncontrado("No existe el contenedor con identificador: " + id));

        return contenedor.obtenerHistorialEntreFechas(fechaInicio, fechaFin).stream()
                .map(registro -> ensamblador.aEstadoContenedorDTO(contenedor, registro))
                .collect(Collectors.toList());
    }

    @Transactional
    public EstadoContenedorDTO actualizarEstadoContenedor(String id, ActualizarEstadoDTO peticion) {
        if (peticion == null || peticion.toneladas() == null || peticion.toneladas() < 0.0) {
            throw new ExcepcionPeticionInvalida("Las toneladas deben ser mayores o iguales a cero");
        }
        Contenedor contenedor = contenedorDAO.findByIdIgnoreCase(id.trim())
                .orElseThrow(() -> new ExcepcionNoEncontrado("No existe el contenedor con identificador: " + id));

        NivelLlenado nivel = peticion.nivelLlenado() != null
                ? peticion.nivelLlenado()
                : calcularNivelLlenado(peticion.toneladas(), contenedor.getCapacidadInicial());

        LocalDate hoy = LocalDate.now();
        contenedor.registrarEstado(hoy, peticion.toneladas(), nivel);
        Contenedor guardado = contenedorDAO.save(contenedor);
        RegistroEstadoContenedor registroGuardado = guardado.obtenerEstadoEnFecha(hoy)
                .orElseThrow();
        return ensamblador.aEstadoContenedorDTO(guardado, registroGuardado);
    }

    public NivelLlenado calcularNivelLlenado(double toneladas, double capacidad) {
        if (capacidad <= 0) {
            return NivelLlenado.ROJO;
        }
        double porcentaje = (toneladas * 100.0) / capacidad;
        return NivelLlenado.calcularSegunPorcentaje(porcentaje);
    }
}
