package com.ecoembes.servicio;

import com.ecoembes.dao.AsignacionDAO;
import com.ecoembes.dao.ContenedorDAO;
import com.ecoembes.dao.PersonalDAO;
import com.ecoembes.dao.PlantaDAO;
import com.ecoembes.dominio.Contenedor;
import com.ecoembes.dominio.NivelLlenado;
import com.ecoembes.dominio.PersonalEcoembes;
import com.ecoembes.dto.AsignacionDTO;
import com.ecoembes.dto.CrearAsignacionDTO;
import com.ecoembes.ensamblador.EnsambladorDTO;
import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import com.ecoembes.excepcion.ExcepcionPeticionInvalida;
import com.ecoembes.externo.FactoriaPasarelasPlanta;
import com.ecoembes.externo.PasarelaPlanta;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class ServicioAsignacionesTest {

    @Autowired
    private ContenedorDAO contenedorDAO;

    @Autowired
    private PlantaDAO plantaDAO;

    @Autowired
    private AsignacionDAO asignacionDAO;

    @Autowired
    private PersonalDAO personalDAO;

    @Autowired
    private EnsambladorDTO ensamblador;

    private Map<LocalDate, Double> capacidadesSimuladas;
    private ServicioAsignaciones servicioAsignaciones;
    private PersonalEcoembes personal;
    private LocalDate hoy;

    @BeforeEach
    void inicializar() {
        hoy = LocalDate.now();
        capacidadesSimuladas = new HashMap<>();
        capacidadesSimuladas.put(hoy, 1.00);
        capacidadesSimuladas.put(hoy.plusDays(1), 0.02);
        capacidadesSimuladas.put(hoy.plusDays(2), 1.00);

        PasarelaPlanta pasarelaSimulada = new PasarelaPlanta() {
            @Override
            public double consultarCapacidad(LocalDate fecha) {
                return capacidadesSimuladas.getOrDefault(fecha, 0.0);
            }

            @Override
            public void notificarAsignacion(LocalDate fecha, int totalContenedores, double toneladasEstimadas) {
                double actual = capacidadesSimuladas.getOrDefault(fecha, 0.0);
                if (toneladasEstimadas > actual) {
                    throw new ExcepcionPeticionInvalida("Capacidad insuficiente");
                }
                capacidadesSimuladas.put(fecha, Math.round((actual - toneladasEstimadas) * 100000.0) / 100000.0);
            }
        };

        FactoriaPasarelasPlanta factoriaSimulada = new FactoriaPasarelasPlanta(
                new RestTemplate(), new ObjectMapper(), "localhost", 8081, "localhost", 9090) {
            @Override
            public PasarelaPlanta obtenerPasarela(String idPlanta) {
                if ("PLASSB".equalsIgnoreCase(idPlanta)) {
                    return pasarelaSimulada;
                }
                return super.obtenerPasarela(idPlanta);
            }
        };

        servicioAsignaciones = new ServicioAsignaciones(
                contenedorDAO, plantaDAO, asignacionDAO, personalDAO, factoriaSimulada, ensamblador);
        personal = personalDAO.findByEmailIgnoreCase("ian.anaya@ecoembes.com").orElseThrow();
    }

    @Test
    void testCrearAsignacionValidaVaciaContenedoresHoy() {
        CrearAsignacionDTO peticion = new CrearAsignacionDTO(
                "PLASSB", List.of("CONT-001", "CONT-002"), hoy);

        AsignacionDTO resultado = servicioAsignaciones.crearAsignacion(peticion, personal);

        assertNotNull(resultado.id());
        assertEquals("PLASSB", resultado.idPlanta());
        assertEquals("ian.anaya@ecoembes.com", resultado.emailPersonal());
        assertEquals(2, resultado.totalContenedores());
        assertEquals(0.105, resultado.toneladasEstimadas(), 0.0001);
        assertEquals(0.895, capacidadesSimuladas.get(hoy), 0.0001);

        Contenedor cont1 = contenedorDAO.findByIdIgnoreCase("CONT-001").orElseThrow();
        Contenedor cont2 = contenedorDAO.findByIdIgnoreCase("CONT-002").orElseThrow();
        assertEquals(0.0, cont1.getToneladasActuales(), 0.0001);
        assertEquals(NivelLlenado.VERDE, cont1.getNivelLlenado());
        assertEquals(0.0, cont2.getToneladasActuales(), 0.0001);
        assertEquals(NivelLlenado.VERDE, cont2.getNivelLlenado());
    }

    @Test
    void testCrearAsignacionFechaFuturaNoVaciaContenedoresHoy() {
        CrearAsignacionDTO peticion = new CrearAsignacionDTO(
                "PLASSB", List.of("CONT-001", "CONT-002"), hoy.plusDays(2));

        AsignacionDTO resultado = servicioAsignaciones.crearAsignacion(peticion, personal);

        assertEquals(0.105, resultado.toneladasEstimadas(), 0.0001);

        Contenedor cont1 = contenedorDAO.findByIdIgnoreCase("CONT-001").orElseThrow();
        Contenedor cont2 = contenedorDAO.findByIdIgnoreCase("CONT-002").orElseThrow();
        assertEquals(0.0325, cont1.getToneladasActuales(), 0.0001);
        assertEquals(NivelLlenado.VERDE, cont1.getNivelLlenado());
        assertEquals(0.0725, cont2.getToneladasActuales(), 0.0001);
        assertEquals(NivelLlenado.NARANJA, cont2.getNivelLlenado());
    }

    @Test
    void testCrearAsignacionCapacidadExcedida() {
        CrearAsignacionDTO peticion = new CrearAsignacionDTO(
                "PLASSB", List.of("CONT-002"), hoy.plusDays(1));

        assertThrows(ExcepcionPeticionInvalida.class, () ->
                servicioAsignaciones.crearAsignacion(peticion, personal));
    }

    @Test
    void testCrearAsignacionContenedorInexistente() {
        CrearAsignacionDTO peticion = new CrearAsignacionDTO(
                "PLASSB", List.of("CONT-999"), hoy);

        assertThrows(ExcepcionNoEncontrado.class, () ->
                servicioAsignaciones.crearAsignacion(peticion, personal));
    }

    @Test
    void testCrearAsignacionContenedorDuplicadoEnMismaFecha() {
        CrearAsignacionDTO primera = new CrearAsignacionDTO("PLASSB", List.of("CONT-001"), hoy);
        servicioAsignaciones.crearAsignacion(primera, personal);

        CrearAsignacionDTO segunda = new CrearAsignacionDTO("PLASSB", List.of("CONT-001"), hoy);
        assertThrows(ExcepcionPeticionInvalida.class, () ->
                servicioAsignaciones.crearAsignacion(segunda, personal));
    }
}
