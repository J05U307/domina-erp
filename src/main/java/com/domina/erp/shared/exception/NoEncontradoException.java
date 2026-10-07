package com.domina.erp.shared.exception;

public class NoEncontradoException extends NegocioException {

    public static final String CODIGO = "NO_ENCONTRADO";

    public NoEncontradoException(String mensaje) {
        super(CODIGO, mensaje);
    }

    public NoEncontradoException(String recurso, Object id) {
        super(CODIGO, recurso + " no encontrado: " + id);
    }
}
