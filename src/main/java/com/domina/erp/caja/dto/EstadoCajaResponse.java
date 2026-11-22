package com.domina.erp.caja.dto;

import java.time.LocalDateTime;

/**
 * Estado de la caja de ESTA PC (indicador del Sidebar, Inicio, POS).
 * {@code caja} null ⇔ {@code configurada=false}: la UI debe pedir qué caja usa esta PC
 * ({@code CajaController.usarCaja}). Si no está abierta, los campos de sesión son null/false.
 */
public record EstadoCajaResponse(
        boolean configurada,
        CajaResponse caja,
        boolean abierta,
        Long idSesion,
        LocalDateTime fechaApertura,
        String usuarioApertura,
        boolean abiertaDesdeOtroDia) {
}
