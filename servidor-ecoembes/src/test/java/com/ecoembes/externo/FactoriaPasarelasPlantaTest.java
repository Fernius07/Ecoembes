package com.ecoembes.externo;

import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class FactoriaPasarelasPlantaTest {

    @Autowired
    private FactoriaPasarelasPlanta factoria;

    @Test
    void testFactoriaDevuelvePasarelasCorrectasSegunIdPlanta() {
        PasarelaPlanta plasSb = factoria.obtenerPasarela("plassb");
        assertInstanceOf(PasarelaPlasSB.class, plasSb);

        PasarelaPlanta contSocket = factoria.obtenerPasarela("CONTSOCKET");
        assertInstanceOf(PasarelaContSocket.class, contSocket);
    }

    @Test
    void testFactoriaRechazaPlantaDesconocida() {
        assertThrows(ExcepcionNoEncontrado.class, () -> factoria.obtenerPasarela("DESCONOCIDA"));
        assertThrows(ExcepcionNoEncontrado.class, () -> factoria.obtenerPasarela(" "));
    }
}
