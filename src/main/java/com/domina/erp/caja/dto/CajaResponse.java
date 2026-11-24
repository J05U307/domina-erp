package com.domina.erp.caja.dto;

import com.domina.erp.shared.enums.Estado;

/** {@code abierta}: la caja tiene ahora una sesión ABIERTA (en cualquier PC). */
public record CajaResponse(
        Long id,
        String nombre,
        Estado estado,
        boolean abierta) {
}
