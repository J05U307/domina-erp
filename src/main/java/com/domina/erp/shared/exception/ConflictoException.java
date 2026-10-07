package com.domina.erp.shared.exception;

public class ConflictoException extends NegocioException {

    public static final String CODIGO = "CONFLICTO";

    public ConflictoException(String mensaje) {
        super(CODIGO, mensaje);
    }

    public ConflictoException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }
}
