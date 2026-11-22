package com.domina.erp.shared.archivos;

/** Fallo técnico del almacén (disco lleno, sin red, credenciales de R2 rechazadas, archivo inexistente…). */
public class AlmacenNoDisponibleException extends RuntimeException {

    public AlmacenNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public AlmacenNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
