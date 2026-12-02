package com.plassb.configuracion;

import com.plassb.dao.CapacidadDiariaDAO;
import com.plassb.dominio.CapacidadDiaria;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;

@Configuration
public class InicializadorDatosPlasSB implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InicializadorDatosPlasSB.class);

    private final CapacidadDiariaDAO capacidadDiariaDAO;

    public InicializadorDatosPlasSB(CapacidadDiariaDAO capacidadDiariaDAO) {
        this.capacidadDiariaDAO = capacidadDiariaDAO;
    }

    @Override
    public void run(String... args) {
        LocalDate hoy = LocalDate.now();
        int creados = 0;
        for (int i = 0; i <= 10; i++) {
            LocalDate fecha = hoy.plusDays(i);
            if (!capacidadDiariaDAO.existsById(fecha)) {
                double capacidad = (i == 1) ? 0.02 : 1.50;
                capacidadDiariaDAO.save(new CapacidadDiaria(fecha, capacidad, capacidad));
                creados++;
            }
        }
        log.info("Inicialización de PlasSB completada ({} fechas nuevas añadidas; {} totales en H2).",
                creados, capacidadDiariaDAO.count());
    }
}
