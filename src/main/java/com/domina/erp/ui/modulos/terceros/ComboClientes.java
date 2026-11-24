package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.terceros.controller.ClienteController;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;

import java.util.List;
import java.util.function.Function;

/**
 * Combo de clientes activos con búsqueda en vivo (nombre o documento) para Ventas/POS.
 * La búsqueda corre en segundo plano (la hace {@link ComboBuscable} con {@code Tareas});
 * cada opción muestra el nombre y, debajo, «DNI 12345678».
 */
public final class ComboClientes {

    /** Máximo de resultados que se piden por búsqueda (el backend admite 1–50). */
    public static final int LIMITE = 20;

    private ComboClientes() {
    }

    public static ComboBuscable<ClienteResumenResponse> con(ClienteController controller) {
        return con(texto -> controller.buscarActivos(texto, LIMITE));
    }

    /** Variante con buscador propio (galería y pruebas). */
    public static ComboBuscable<ClienteResumenResponse> con(Function<String, List<ClienteResumenResponse>> buscador) {
        return new ComboBuscable<ClienteResumenResponse>()
                .texto(ClienteResumenResponse::nombreMostrado)
                .subtexto(c -> LogicaTerceros.documentoOSinDato(c.tipoDocumento(), c.numeroDocumento()))
                .placeholder("Buscar cliente por nombre o documento")
                .buscarCon(buscador);
    }
}
