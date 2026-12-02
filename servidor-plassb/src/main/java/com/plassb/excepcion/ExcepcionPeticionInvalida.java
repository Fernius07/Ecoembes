package com.plassb.excepcion;

public class ExcepcionPeticionInvalida extends RuntimeException {
    public ExcepcionPeticionInvalida(String mensaje) {
        super(mensaje);
    }
}
