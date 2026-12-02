package com.ecoembes.externo;

import com.ecoembes.excepcion.ExcepcionNoEncontrado;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FactoriaPasarelasPlantaTest {

    private final FactoriaPasarelasPlanta factoria = new FactoriaPasarelasPlanta(
            new RestTemplate(),
            new ObjectMapper(),
            "localhost",
            8081,
            "localhost",
            9090
    );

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
