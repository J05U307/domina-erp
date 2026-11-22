package com.domina.erp.terceros.consulta.dominio;

import java.util.Locale;

/** Datos de un contribuyente según SUNAT (independiente del proveedor de la consulta). */
public record DatosEmpresa(String ruc, String razonSocial, String estado, String condicion, String direccion) {

    /** {@code true} si SUNAT lo reporta con estado ACTIVO y condición HABIDO. */
    public boolean activoYHabido() {
        return "ACTIVO".equals(normalizar(estado)) && "HABIDO".equals(normalizar(condicion));
    }

    private static String normalizar(String texto) {
        return texto == null ? null : texto.trim().toUpperCase(Locale.ROOT);
    }
}
