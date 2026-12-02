package com.ecoembes.excepcion;

public class ExcepcionServicioExterno extends RuntimeException {
    public ExcepcionServicioExterno(String mensaje) {
        super(mensaje);
    }

    public ExcepcionServicioExterno(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
