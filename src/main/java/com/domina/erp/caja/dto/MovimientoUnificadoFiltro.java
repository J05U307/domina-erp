package com.domina.erp.caja.dto;

import java.time.LocalDate;

/**
 * Filtro de la lista unificada. Todos opcionales: sin sesión = todas; {@code desde}/{@code hasta}
 * inclusivos por día (sobre la fecha del movimiento o del pago); {@code tipo} null = TODOS.
 */
public record MovimientoUnificadoFiltro(
        Long idSesion,
        LocalDate desde,
        LocalDate hasta,
        TipoMovimientoVista tipo) {
}
