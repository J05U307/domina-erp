package com.domina.erp.terceros.consulta.factiliza;

import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;

/** Traduce los DTO de Factiliza al modelo de dominio: recorta espacios y convierte vacíos en {@code null}. */
final class MapeadorFactiliza {

    private MapeadorFactiliza() {
    }

    static DatosPersona aPersona(DniFactiliza dni, String numeroConsultado) {
        return new DatosPersona(
                primeroNoVacio(dni.numero(), numeroConsultado),
                limpiar(dni.nombres()),
                limpiar(dni.apellidoPaterno()),
                limpiar(dni.apellidoMaterno()));
    }

    static DatosEmpresa aEmpresa(RucFactiliza ruc, String numeroConsultado) {
        return new DatosEmpresa(
                primeroNoVacio(ruc.numero(), numeroConsultado),
                limpiar(ruc.nombreORazonSocial()),
                limpiar(ruc.estado()),
                limpiar(ruc.condicion()),
                primeroNoVacio(ruc.direccionCompleta(), ruc.direccion()));
    }

    static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String recortado = texto.trim();
        return recortado.isEmpty() ? null : recortado;
    }

    private static String primeroNoVacio(String preferido, String alterno) {
        String limpio = limpiar(preferido);
        return limpio != null ? limpio : limpiar(alterno);
    }
}
