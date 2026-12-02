package com.plassb.servicio;

import com.plassb.dao.CapacidadDiariaDAO;
import com.plassb.dao.NotificacionAsignacionDAO;
import com.plassb.dominio.CapacidadDiaria;
import com.plassb.dominio.NotificacionAsignacion;
import com.plassb.dto.CapacidadPlasSBDTO;
import com.plassb.dto.ConfirmacionAsignacionDTO;
import com.plassb.dto.NotificacionAsignacionDTO;
import com.plassb.excepcion.ExcepcionPeticionInvalida;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class ServicioPlasSB {

    private static final Logger log = LoggerFactory.getLogger(ServicioPlasSB.class);

    private final CapacidadDiariaDAO capacidadDiariaDAO;
    private final NotificacionAsignacionDAO notificacionAsignacionDAO;

    public ServicioPlasSB(CapacidadDiariaDAO capacidadDiariaDAO,
                          NotificacionAsignacionDAO notificacionAsignacionDAO) {
        this.capacidadDiariaDAO = capacidadDiariaDAO;
        this.notificacionAsignacionDAO = notificacionAsignacionDAO;
    }

    public CapacidadPlasSBDTO consultarCapacidad(LocalDate fecha) {
        if (fecha == null) {
            throw new ExcepcionPeticionInvalida("La fecha de consulta es obligatoria");
        }
        CapacidadDiaria capacidad = capacidadDiariaDAO.findById(fecha)
                .orElseThrow(() -> new ExcepcionPeticionInvalida(
                        "PlasSB no tiene capacidad registrada para la fecha " + fecha));
        return aCapacidadDTO(capacidad);
    }

    public List<CapacidadPlasSBDTO> listarCapacidades() {
        return capacidadDiariaDAO.findAllByOrderByFechaAsc().stream()
                .map(this::aCapacidadDTO)
                .toList();
    }

    public List<ConfirmacionAsignacionDTO> listarNotificaciones() {
        return notificacionAsignacionDAO.findAllByOrderByIdAsc().stream()
                .map(n -> new ConfirmacionAsignacionDTO(
                        n.getId(),
                        n.getFecha(),
                        n.getTotalContenedores(),
                        n.getToneladasEstimadas(),
                        capacidadDiariaDAO.findById(n.getFecha())
                                .map(CapacidadDiaria::getToneladasDisponibles)
                                .orElse(0.0),
                        n.getFechaRecepcion()))
                .toList();
    }

    @Transactional
    public synchronized ConfirmacionAsignacionDTO registrarAsignacion(NotificacionAsignacionDTO peticion) {
        if (peticion == null || peticion.fecha() == null
                || peticion.totalContenedores() == null || peticion.totalContenedores() <= 0
                || peticion.toneladasEstimadas() == null || peticion.toneladasEstimadas() < 0.0) {
            throw new ExcepcionPeticionInvalida("Los datos de la notificación de asignación no son válidos");
        }

        CapacidadDiaria capacidad = capacidadDiariaDAO.findById(peticion.fecha())
                .orElseThrow(() -> new ExcepcionPeticionInvalida(
                        "PlasSB no tiene capacidad registrada para la fecha " + peticion.fecha()));

        if (peticion.toneladasEstimadas() > capacidad.getToneladasDisponibles()) {
            throw new ExcepcionPeticionInvalida(String.format(Locale.US,
                    "Capacidad disponible insuficiente en PlasSB Ltd. para el día %s: se necesitan %.4f t y solo hay %.4f t disponibles",
                    peticion.fecha(), peticion.toneladasEstimadas(), capacidad.getToneladasDisponibles()));
        }

        capacidad.reducirCapacidad(peticion.toneladasEstimadas());
        capacidadDiariaDAO.save(capacidad);

        NotificacionAsignacion guardada = notificacionAsignacionDAO.save(new NotificacionAsignacion(
                peticion.fecha(),
                peticion.totalContenedores(),
                peticion.toneladasEstimadas(),
                LocalDateTime.now()
        ));

        log.info("[PlasSB Ltd.] Asignación {} registrada para {}: {} contenedores ({} t). Restante: {} t",
                guardada.getId(), guardada.getFecha(), guardada.getTotalContenedores(),
                guardada.getToneladasEstimadas(), capacidad.getToneladasDisponibles());

        return new ConfirmacionAsignacionDTO(
                guardada.getId(),
                guardada.getFecha(),
                guardada.getTotalContenedores(),
                guardada.getToneladasEstimadas(),
                capacidad.getToneladasDisponibles(),
                guardada.getFechaRecepcion()
        );
    }

    private CapacidadPlasSBDTO aCapacidadDTO(CapacidadDiaria capacidad) {
        return new CapacidadPlasSBDTO(
                capacidad.getFecha(),
                capacidad.getToneladasMaximas(),
                capacidad.getToneladasDisponibles()
        );
    }
}
