package com.domina.erp.shared.exception;

import java.util.List;

public class NoEncontradoException extends NegocioException {

    public static final String CODIGO = "NO_ENCONTRADO";

    public NoEncontradoException(String mensaje) {
        super(CODIGO, mensaje);
    }

    public NoEncontradoException(String recurso, Object id) {
        super(CODIGO, recurso + " no encontrado: " + id);
    }

    protected NoEncontradoException(String codigo, String mensaje, List<DetalleError> detalles) {
        super(codigo, mensaje, detalles);
    }

    /** "No encontrado" con un código propio (p. ej. {@code DOCUMENTO_NO_ENCONTRADO}). */
    public static NoEncontradoException conCodigo(String codigo, String mensaje) {
        return new NoEncontradoException(codigo, mensaje, List.of());
    }
}
