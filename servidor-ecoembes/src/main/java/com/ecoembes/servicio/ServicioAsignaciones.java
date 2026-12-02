package com.ecoembes.servicio;

import com.ecoembes.dao.AsignacionDAO;
import com.ecoembes.dao.ContenedorDAO;
import com.ecoembes.dao.PersonalDAO;
import com.ecoembes.dao.PlantaDAO;
import com.ecoembes.dominio.Asignacion;
import com.ecoembes.dominio.Contenedor;
import com.ecoembes.dominio.PersonalEcoembes;
import com.ecoembes.dominio.PlantaReciclaje;
import com.ecoembes.dto.AsignacionDTO;
import com.ecoembes.dto.CrearAsignacionDTO;
import com.ecoembes.ensamblador.EnsambladorDTO;
import com.ecoembes.excepcion.ExcepcionNoAutorizado;
import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import com.ecoembes.excepcion.ExcepcionPeticionInvalida;
import com.ecoembes.externo.FactoriaPasarelasPlanta;
import com.ecoembes.externo.PasarelaPlanta;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ServicioAsignaciones {

    public static final int DIAS_MAXIMOS_ANTELACION = 10;

    private final ContenedorDAO contenedorDAO;
    private final PlantaDAO plantaDAO;
    private final AsignacionDAO asignacionDAO;
    private final PersonalDAO personalDAO;
    private final FactoriaPasarelasPlanta factoriaPasarelas;
    private final EnsambladorDTO ensamblador;

    public ServicioAsignaciones(ContenedorDAO contenedorDAO,
                                PlantaDAO plantaDAO,
                                AsignacionDAO asignacionDAO,
                                PersonalDAO personalDAO,
                                FactoriaPasarelasPlanta factoriaPasarelas,
                                EnsambladorDTO ensamblador) {
        this.contenedorDAO = contenedorDAO;
        this.plantaDAO = plantaDAO;
        this.asignacionDAO = asignacionDAO;
        this.personalDAO = personalDAO;
        this.factoriaPasarelas = factoriaPasarelas;
        this.ensamblador = ensamblador;
    }

    @Transactional
    public synchronized AsignacionDTO crearAsignacion(CrearAsignacionDTO peticion, PersonalEcoembes personal) {
        if (peticion == null || peticion.idPlanta() == null || peticion.idPlanta().isBlank()
                || peticion.idsContenedores() == null || peticion.idsContenedores().isEmpty()
                || peticion.fecha() == null) {
            throw new ExcepcionPeticionInvalida("Debe especificar la planta, los contenedores y la fecha");
        }
        if (personal == null || personal.getId() == null) {
            throw new ExcepcionNoAutorizado("Usuario autenticado no válido");
        }

        PersonalEcoembes personalGestionado = personalDAO.findById(personal.getId())
                .orElseThrow(() -> new ExcepcionNoAutorizado("El personal autenticado no existe en la base de datos"));

        PlantaReciclaje planta = plantaDAO.findByIdIgnoreCase(peticion.idPlanta().trim())
                .orElseThrow(() -> new ExcepcionNoEncontrado("No existe la planta con identificador: " + peticion.idPlanta()));

        PasarelaPlanta pasarela = factoriaPasarelas.obtenerPasarela(planta.getId());

        List<Contenedor> contenedoresSeleccionados = new ArrayList<>();
        Set<String> idsVistos = new HashSet<>();
        for (String idRecibido : peticion.idsContenedores()) {
            if (idRecibido == null || idRecibido.isBlank()) {
                throw new ExcepcionPeticionInvalida("La lista contiene un identificador de contenedor vacío");
            }
            String idLimpio = idRecibido.trim();
            Contenedor contenedor = contenedorDAO.findByIdIgnoreCase(idLimpio)
                    .orElseThrow(() -> new ExcepcionNoEncontrado("No existe el contenedor con identificador: " + idLimpio));
            if (!idsVistos.add(contenedor.getId())) {
                throw new ExcepcionPeticionInvalida("El contenedor " + contenedor.getId() + " está repetido en la solicitud");
            }
            contenedoresSeleccionados.add(contenedor);
        }

        LocalDate hoy = LocalDate.now();
        LocalDate fechaMaxima = hoy.plusDays(DIAS_MAXIMOS_ANTELACION);
        if (peticion.fecha().isBefore(hoy) || peticion.fecha().isAfter(fechaMaxima)) {
            throw new ExcepcionPeticionInvalida("La fecha (" + peticion.fecha()
                    + ") debe estar dentro de los próximos " + DIAS_MAXIMOS_ANTELACION + " días");
        }

        for (Contenedor contenedor : contenedoresSeleccionados) {
            if (asignacionDAO.estaContenedorAsignadoEnFecha(contenedor.getId(), peticion.fecha())) {
                throw new ExcepcionPeticionInvalida("El contenedor " + contenedor.getId()
                        + " ya está asignado para la fecha " + peticion.fecha());
            }
        }

        double sumaToneladas = contenedoresSeleccionados.stream()
                .mapToDouble(Contenedor::getToneladasActuales)
                .sum();
        double toneladasEstimadas = Math.round(sumaToneladas * 100000.0) / 100000.0;

        double toneladasDisponibles = pasarela.consultarCapacidad(peticion.fecha());
        if (toneladasEstimadas > toneladasDisponibles) {
            throw new ExcepcionPeticionInvalida(String.format(Locale.US,
                    "Capacidad disponible insuficiente en la planta %s para el día %s: se necesitan %.4f t y solo hay %.4f t disponibles",
                    planta.getNombre(), peticion.fecha(), toneladasEstimadas, toneladasDisponibles));
        }

        pasarela.notificarAsignacion(peticion.fecha(), contenedoresSeleccionados.size(), toneladasEstimadas);

        if (peticion.fecha().equals(hoy)) {
            for (Contenedor contenedor : contenedoresSeleccionados) {
                contenedor.vaciar(hoy);
                contenedorDAO.save(contenedor);
            }
        }

        Asignacion asignacion = new Asignacion(
                planta,
                personalGestionado,
                contenedoresSeleccionados,
                peticion.fecha(),
                toneladasEstimadas
        );
        Asignacion guardada = asignacionDAO.save(asignacion);
        return ensamblador.aAsignacionDTO(guardada);
    }
}
