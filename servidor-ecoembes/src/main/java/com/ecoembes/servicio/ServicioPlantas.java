package com.ecoembes.servicio;

import com.ecoembes.dao.PlantaDAO;
import com.ecoembes.dominio.PlantaReciclaje;
import com.ecoembes.dto.CapacidadPlantaDTO;
import com.ecoembes.dto.PlantaDTO;
import com.ecoembes.ensamblador.EnsambladorDTO;
import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import com.ecoembes.excepcion.ExcepcionPeticionInvalida;
import com.ecoembes.externo.FactoriaPasarelasPlanta;
import com.ecoembes.externo.PasarelaPlanta;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ServicioPlantas {

    private final PlantaDAO plantaDAO;
    private final FactoriaPasarelasPlanta factoriaPasarelas;
    private final EnsambladorDTO ensamblador;

    public ServicioPlantas(PlantaDAO plantaDAO,
                           FactoriaPasarelasPlanta factoriaPasarelas,
                           EnsambladorDTO ensamblador) {
        this.plantaDAO = plantaDAO;
        this.factoriaPasarelas = factoriaPasarelas;
        this.ensamblador = ensamblador;
    }

    public List<PlantaDTO> obtenerPlantas() {
        return plantaDAO.findAll().stream()
                .map(ensamblador::aPlantaDTO)
                .collect(Collectors.toList());
    }

    public CapacidadPlantaDTO obtenerCapacidadPlanta(String idPlanta, LocalDate fecha) {
        if (fecha == null) {
            throw new ExcepcionPeticionInvalida("La fecha de consulta es obligatoria");
        }
        PlantaReciclaje planta = plantaDAO.findByIdIgnoreCase(idPlanta.trim())
                .orElseThrow(() -> new ExcepcionNoEncontrado("No existe la planta con identificador: " + idPlanta));

        PasarelaPlanta pasarela = factoriaPasarelas.obtenerPasarela(planta.getId());
        double toneladasDisponibles = pasarela.consultarCapacidad(fecha);
        return ensamblador.aCapacidadPlantaDTO(planta, fecha, toneladasDisponibles);
    }
}
