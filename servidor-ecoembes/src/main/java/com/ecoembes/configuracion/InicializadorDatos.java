package com.ecoembes.configuracion;

import com.ecoembes.dao.ContenedorDAO;
import com.ecoembes.dao.PersonalDAO;
import com.ecoembes.dao.PlantaDAO;
import com.ecoembes.dominio.Contenedor;
import com.ecoembes.dominio.NivelLlenado;
import com.ecoembes.dominio.PersonalEcoembes;
import com.ecoembes.dominio.PlantaReciclaje;
import com.ecoembes.servicio.ServicioContenedores;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Configuration
public class InicializadorDatos implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InicializadorDatos.class);

    private final PersonalDAO personalDAO;
    private final ContenedorDAO contenedorDAO;
    private final PlantaDAO plantaDAO;
    private final ServicioContenedores servicioContenedores;

    public InicializadorDatos(PersonalDAO personalDAO,
                              ContenedorDAO contenedorDAO,
                              PlantaDAO plantaDAO,
                              ServicioContenedores servicioContenedores) {
        this.personalDAO = personalDAO;
        this.contenedorDAO = contenedorDAO;
        this.plantaDAO = plantaDAO;
        this.servicioContenedores = servicioContenedores;
    }

    @Override
    @Transactional
    public void run(String... args) {
        cargarPersonal();
        cargarContenedores();
        cargarPlantas();
        log.info("Inicialización del Servidor Ecoembes completada (personal={}, contenedores={}, plantas={}).",
                personalDAO.count(), contenedorDAO.count(), plantaDAO.count());
    }

    private void cargarPersonal() {
        if (personalDAO.count() > 0) {
            return;
        }
        personalDAO.save(new PersonalEcoembes(
                "EMP-01", "Ian Anaya Abascal", "ian.anaya@ecoembes.com", "ecoembes123"));
        personalDAO.save(new PersonalEcoembes(
                "EMP-02", "Xabier Diaz Garcia", "xabier.diaz@ecoembes.com", "ecoembes123"));
        personalDAO.save(new PersonalEcoembes(
                "EMP-03", "Iker Diaz Lazaro", "iker.diaz@ecoembes.com", "ecoembes123"));
        personalDAO.save(new PersonalEcoembes(
                "EMP-04", "Iñigo Fernandez Garcia", "inigo.fernandez@ecoembes.com", "ecoembes123"));
    }

    private void cargarContenedores() {
        if (contenedorDAO.count() > 0) {
            return;
        }
        LocalDate hoy = LocalDate.now();

        crearContenedorSemilla("CONT-001", "Plaza Circular 1, Abando", "48001", 0.10, 0.0325, hoy);
        crearContenedorSemilla("CONT-002", "Calle Buenos Aires 12, Abando", "48001", 0.10, 0.0725, hoy);
        crearContenedorSemilla("CONT-003", "Alameda Mazarredo 24, Abando", "48001", 0.10, 0.0960, hoy);
        crearContenedorSemilla("CONT-004", "Calle Hurtado de Amézaga 18", "48002", 0.125, 0.0400, hoy);
        crearContenedorSemilla("CONT-005", "Calle Autonomía 10, Indautxu", "48002", 0.125, 0.0925, hoy);
        crearContenedorSemilla("CONT-006", "Calle San Francisco 32, Bilbao La Vieja", "48003", 0.09, 0.0260, hoy);
        crearContenedorSemilla("CONT-007", "Plaza Corazón de María 5", "48003", 0.09, 0.0855, hoy);
        crearContenedorSemilla("CONT-008", "Calle Santutxu 40, Santutxu", "48004", 0.11, 0.0450, hoy);
        crearContenedorSemilla("CONT-009", "Avenida Zumalacárregui 65, Begoña", "48004", 0.11, 0.0825, hoy);
    }

    private void crearContenedorSemilla(String id, String direccion, String codigoPostal,
                                        double capacidad, double toneladasHoy, LocalDate hoy) {
        NivelLlenado nivelActual = servicioContenedores.calcularNivelLlenado(toneladasHoy, capacidad);
        Contenedor contenedor = new Contenedor(id, direccion, codigoPostal, capacidad);

        for (int diasAtras = 7; diasAtras >= 1; diasAtras--) {
            LocalDate fechaRegistro = hoy.minusDays(diasAtras);
            double factor = 0.25 + ((7 - diasAtras) * 0.10);
            double toneladasHistoricas = Math.min(capacidad, Math.round(toneladasHoy * factor * 100000.0) / 100000.0);
            NivelLlenado nivelHistorico = servicioContenedores.calcularNivelLlenado(toneladasHistoricas, capacidad);
            contenedor.registrarEstado(fechaRegistro, toneladasHistoricas, nivelHistorico);
        }
        contenedor.registrarEstado(hoy, toneladasHoy, nivelActual);
        contenedorDAO.save(contenedor);
    }

    private void cargarPlantas() {
        if (plantaDAO.count() > 0) {
            return;
        }
        plantaDAO.save(new PlantaReciclaje(
                "PLASSB",
                "PlasSB Ltd.",
                "Polígono Industrial Asua-Erandio, Bizkaia"
        ));
        plantaDAO.save(new PlantaReciclaje(
                "CONTSOCKET",
                "ContSocket Ltd.",
                "Parque Tecnológico de Zamudio, Bizkaia"
        ));
    }
}
