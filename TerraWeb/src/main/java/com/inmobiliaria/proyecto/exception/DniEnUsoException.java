package com.inmobiliaria.proyecto.exception;

/** Indica que el DNI ya está registrado para otro agente. */
public class DniEnUsoException extends RuntimeException {

    /**
     * Crea el error de DNI duplicado.
     *
     * @param mensaje detalle del conflicto
     */
    public DniEnUsoException(String mensaje) {
        super(mensaje);
    }
}
