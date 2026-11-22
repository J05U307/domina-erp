package com.domina.erp.ui.infra.exportacion;

import java.util.Objects;

/** Columna de una {@link TablaReporte}. Montos, números y porcentajes se alinean a la derecha por defecto. */
public record ColumnaReporte(String nombre, AlineacionColumna alineacion, TipoColumna tipo) {

    public ColumnaReporte {
        Objects.requireNonNull(nombre, "nombre");
        tipo = tipo == null ? TipoColumna.TEXTO : tipo;
        alineacion = alineacion == null ? porDefecto(tipo) : alineacion;
    }

    private static AlineacionColumna porDefecto(TipoColumna tipo) {
        return switch (tipo) {
            case TEXTO -> AlineacionColumna.IZQUIERDA;
            case FECHA -> AlineacionColumna.CENTRO;
            case MONEDA, NUMERO, PORCENTAJE -> AlineacionColumna.DERECHA;
        };
    }

    public static ColumnaReporte de(String nombre, TipoColumna tipo) {
        return new ColumnaReporte(nombre, null, tipo);
    }

    public static ColumnaReporte texto(String nombre) {
        return de(nombre, TipoColumna.TEXTO);
    }

    public static ColumnaReporte moneda(String nombre) {
        return de(nombre, TipoColumna.MONEDA);
    }

    public static ColumnaReporte numero(String nombre) {
        return de(nombre, TipoColumna.NUMERO);
    }

    public static ColumnaReporte fecha(String nombre) {
        return de(nombre, TipoColumna.FECHA);
    }

    public static ColumnaReporte porcentaje(String nombre) {
        return de(nombre, TipoColumna.PORCENTAJE);
    }
}
