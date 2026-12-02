package com.ecoembes.dao;

import com.ecoembes.dominio.Contenedor;
import com.ecoembes.dominio.NivelLlenado;
import com.ecoembes.dto.ActualizarEstadoDTO;
import com.ecoembes.dto.ContenedorDTO;
import com.ecoembes.dto.CrearContenedorDTO;
import com.ecoembes.dto.EstadoContenedorDTO;
import com.ecoembes.servicio.ServicioContenedores;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class PersistenciaEcoembesTest {

    @Autowired
    private ContenedorDAO contenedorDAO;

    @Autowired
    private PersonalDAO personalDAO;

    @Autowired
    private PlantaDAO plantaDAO;

    @Autowired
    private ServicioContenedores servicioContenedores;

    @Test
    void testDatosInicialesYActualizacionIdempotenteEnH2() {
        assertEquals(4, personalDAO.count());
        assertEquals(2, plantaDAO.count());
        assertTrue(contenedorDAO.count() >= 9);

        ContenedorDTO creado = servicioContenedores.crearContenedor(
                new CrearContenedorDTO("CONT-TEST-1", "Calle Prueba 1", "48099", 0.20));
        assertEquals("CONT-TEST-1", creado.id());

        EstadoContenedorDTO actualizado = servicioContenedores.actualizarEstadoContenedor(
                "CONT-TEST-1", new ActualizarEstadoDTO(0.15, null));
        assertEquals(NivelLlenado.NARANJA, actualizado.nivelLlenado());

        Contenedor recargado = contenedorDAO.findByIdIgnoreCase("CONT-TEST-1").orElseThrow();
        assertEquals(0.15, recargado.getToneladasActuales(), 0.0001);

        List<EstadoContenedorDTO> zona = servicioContenedores.obtenerContenedoresPorZona("48099", LocalDate.now());
        assertEquals(1, zona.size());
        assertEquals(0.15, zona.get(0).toneladas(), 0.0001);
    }
}
