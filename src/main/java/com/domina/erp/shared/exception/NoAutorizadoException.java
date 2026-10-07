package com.domina.erp.shared.exception;

public class NoAutorizadoException extends NegocioException {

    public static final String SIN_SESION = "SIN_SESION";
    public static final String SIN_PERMISO = "SIN_PERMISO";

    public NoAutorizadoException(String codigo, String mensaje) {
        super(codigo, mensaje);
    }

    public static NoAutorizadoException sinSesion() {
        return new NoAutorizadoException(SIN_SESION, "No hay una sesión activa");
    }

    public static NoAutorizadoException sinPermiso(String... roles) {
        return new NoAutorizadoException(SIN_PERMISO,
                "No tiene permiso para realizar esta operación. Roles requeridos: " + String.join(", ", roles));
    }
}
