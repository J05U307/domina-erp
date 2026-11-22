package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.terceros.controller.ProveedorController;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;

import java.util.List;
import java.util.function.Function;

/**
 * Combo de proveedores activos con búsqueda en vivo (nombre o documento) para Compras.
 * La búsqueda corre en segundo plano (la hace {@link ComboBuscable} con {@code Tareas}).
 */
public final class ComboProveedores {

    /** Máximo de resultados que se piden por búsqueda (el backend admite 1–50). */
    public static final int LIMITE = 20;

    private ComboProveedores() {
    }

    public static ComboBuscable<ProveedorResumenResponse> con(ProveedorController controller) {
        return con(texto -> controller.buscarActivos(texto, LIMITE));
    }

    /** Variante con buscador propio (galería y pruebas). */
    public static ComboBuscable<ProveedorResumenResponse> con(Function<String, List<ProveedorResumenResponse>> buscador) {
        return new ComboBuscable<ProveedorResumenResponse>()
                .texto(ProveedorResumenResponse::nombreRazonSocial)
                .subtexto(p -> LogicaTerceros.documentoOSinDato(p.tipoDocumento(), p.numeroDocumento()))
                .placeholder("Buscar proveedor por nombre o documento")
                .buscarCon(buscador);
    }
}
