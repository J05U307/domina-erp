package com.domina.erp.shared.exception;

import java.util.List;

public class NegocioException extends RuntimeException {

    private final String codigo;
    private final List<DetalleError> detalles;

    public NegocioException(String codigo, String mensaje) {
        this(codigo, mensaje, List.of());
    }

    public NegocioException(String codigo, String mensaje, List<DetalleError> detalles) {
        super(mensaje);
        this.codigo = codigo;
        this.detalles = detalles == null ? List.of() : List.copyOf(detalles);
    }

    public String getCodigo() {
        return codigo;
    }

    public List<DetalleError> getDetalles() {
        return detalles;
    }
}
