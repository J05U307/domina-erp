package com.domina.erp.terceros.service;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.terceros.entity.TipoDocumento;

import java.util.List;
import java.util.Locale;

/**
 * Normalización compartida por clientes y proveedores: textos vacíos → null,
 * documento opcional (sin número no se guarda tipo; con número el tipo es
 * obligatorio) y patrón de búsqueda portable para {@code lower(...) like}.
 */
record DocumentoIdentidad(TipoDocumento tipo, String numero) {

    static DocumentoIdentidad normalizar(TipoDocumento tipo, String numero) {
        String limpio = limpiar(numero);
        if (limpio == null) {
            return new DocumentoIdentidad(null, null);
        }
        if (tipo == null) {
            throw new ValidacionException("Indica el tipo de documento",
                    List.of(new DetalleError("tipoDocumento", "El tipo de documento es obligatorio si hay número")));
        }
        return new DocumentoIdentidad(tipo, limpio.toUpperCase(Locale.ROOT));
    }

    static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String recortado = texto.trim();
        return recortado.isEmpty() ? null : recortado;
    }

    static String patron(String buscar) {
        String limpio = limpiar(buscar);
        return limpio == null ? null : "%" + limpio.toLowerCase(Locale.ROOT) + "%";
    }

    static int acotarLimite(int limite) {
        if (limite <= 0) {
            return 20;
        }
        return Math.min(limite, 50);
    }
}
