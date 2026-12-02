package com.plassb.servicio;

import com.plassb.dto.CapacidadPlasSBDTO;
import com.plassb.dto.ConfirmacionAsignacionDTO;
import com.plassb.dto.NotificacionAsignacionDTO;
import com.plassb.excepcion.ExcepcionPeticionInvalida;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class ServicioPlasSBTest {

    @Autowired
    private ServicioPlasSB servicioPlasSB;

    @Test
    void testConsultarCapacidadYRegistrarAsignacion() {
        LocalDate hoy = LocalDate.now();
        CapacidadPlasSBDTO inicial = servicioPlasSB.consultarCapacidad(hoy);
        assertEquals(1.50, inicial.toneladasDisponibles(), 0.0001);

        ConfirmacionAsignacionDTO confirmacion = servicioPlasSB.registrarAsignacion(
                new NotificacionAsignacionDTO(hoy, 2, 0.125));

        assertNotNull(confirmacion.idNotificacion());
        assertEquals(1.375, confirmacion.toneladasDisponiblesRestantes(), 0.0001);

        CapacidadPlasSBDTO trasAsignacion = servicioPlasSB.consultarCapacidad(hoy);
        assertEquals(1.375, trasAsignacion.toneladasDisponibles(), 0.0001);
    }

    @Test
    void testRechazarCapacidadInsuficiente() {
        LocalDate manana = LocalDate.now().plusDays(1);
        assertThrows(ExcepcionPeticionInvalida.class, () ->
                servicioPlasSB.registrarAsignacion(new NotificacionAsignacionDTO(manana, 1, 0.10)));
    }

    @Test
    void testRechazarFechaFueraDeRango() {
        LocalDate lejana = LocalDate.now().plusDays(25);
        assertThrows(ExcepcionPeticionInvalida.class, () ->
                servicioPlasSB.consultarCapacidad(lejana));
    }
}
