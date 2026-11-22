package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.entity.Magnitud;
import com.domina.erp.ui.infra.Formato;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/** Lógica pura de la pantalla de unidades de medida (testeable sin JavaFX). */
final class LogicaUnidades {

    private LogicaUnidades() {
    }

    /** Símbolo de la unidad base (factor 1) de cada magnitud, según las unidades existentes. */
    static Map<Magnitud, String> simbolosBase(Collection<UnidadMedidaResponse> unidades) {
        Map<Magnitud, String> base = new EnumMap<>(Magnitud.class);
        for (UnidadMedidaResponse u : unidades) {
            if (u.factorBase() != null && u.factorBase().compareTo(BigDecimal.ONE) == 0) {
                base.putIfAbsent(u.magnitud(), u.simbolo());
            }
        }
        return base;
    }

    /**
     * Equivalencia legible: "1 kg = 1000 g". Si el factor es 1, "Unidad base".
     * Si no se conoce el símbolo base, "1 kg = 1000 (unidad base)".
     */
    static String equivalencia(String simbolo, BigDecimal factor, String simboloBase) {
        if (factor == null) {
            return "";
        }
        if (factor.compareTo(BigDecimal.ONE) == 0) {
            return "Unidad base";
        }
        String destino = simboloBase == null || simboloBase.isBlank() ? "(unidad base)" : simboloBase;
        return "1 " + simbolo + " = " + Formato.cantidad(factor) + " " + destino;
    }

    /** Vista previa del formulario; vacía mientras falten datos o el factor no sea mayor que 0. */
    static String vistaPrevia(String simbolo, BigDecimal factor, String simboloBase) {
        if (simbolo == null || simbolo.isBlank() || factor == null || factor.signum() <= 0) {
            return "Escribe el símbolo y el factor para ver la equivalencia.";
        }
        return equivalencia(simbolo.trim(), factor, simboloBase);
    }
}
