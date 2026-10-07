package com.domina.erp.shared.exception;

import java.util.List;

public class ValidacionException extends NegocioException {

    public static final String CODIGO = "VALIDACION";

    public ValidacionException(String mensaje) {
        super(CODIGO, mensaje);
    }

    public ValidacionException(String mensaje, List<DetalleError> detalles) {
        super(CODIGO, mensaje, detalles);
    }

    public ValidacionException(List<DetalleError> detalles) {
        super(CODIGO, "Datos de entrada inválidos", detalles);
    }
}
