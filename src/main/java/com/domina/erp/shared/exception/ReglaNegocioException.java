package com.domina.erp.shared.exception;

import java.util.List;

public class ReglaNegocioException extends NegocioException {

    public static final String CODIGO = "REGLA_NEGOCIO";

    public ReglaNegocioException(String mensaje) {
        super(CODIGO, mensaje);
    }

    public ReglaNegocioException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    public ReglaNegocioException(String codigo, String mensaje, List<DetalleError> detalles) {
        super(codigo, mensaje, detalles);
    }
}
