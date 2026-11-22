package com.domina.erp.terceros.consulta;

/** Fallo técnico al consultar RENIEC/SUNAT (red, timeout, token inválido, límite agotado, etc.). */
public class ConsultaNoDisponibleException extends RuntimeException {

    public ConsultaNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public ConsultaNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
