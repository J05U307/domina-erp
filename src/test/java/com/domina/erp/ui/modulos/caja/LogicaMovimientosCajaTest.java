package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.ui.componentes.basicos.Tono;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogicaMovimientosCajaTest {

    @Test
    void diferenciaTonoYTexto() {
        assertEquals(Tono.EXITO, LogicaMovimientosCaja.tonoDiferencia(new BigDecimal("0.00")));
        assertEquals(Tono.ADVERTENCIA, LogicaMovimientosCaja.tonoDiferencia(new BigDecimal("2.50")));
        assertEquals(Tono.PELIGRO, LogicaMovimientosCaja.tonoDiferencia(new BigDecimal("-2.50")));
        assertEquals(Tono.NEUTRO, LogicaMovimientosCaja.tonoDiferencia(null));
        assertEquals("Cuadra", LogicaMovimientosCaja.textoDiferencia(BigDecimal.ZERO));
        assertEquals("Sobra S/ 2.50", LogicaMovimientosCaja.textoDiferencia(new BigDecimal("2.5")));
        assertEquals("Falta S/ 10.00", LogicaMovimientosCaja.textoDiferencia(new BigDecimal("-10")));
        assertEquals("—", LogicaMovimientosCaja.textoDiferencia(null));
    }

    @Test
    void signoDelMonto() {
        assertEquals("+S/ 20.00", LogicaMovimientosCaja.montoConSigno(TipoMovimientoCaja.INGRESO, new BigDecimal("20")));
        assertEquals("−S/ 20.00", LogicaMovimientosCaja.montoConSigno(TipoMovimientoCaja.EGRESO, new BigDecimal("20")));
        assertEquals("−S/ 5.00", LogicaMovimientosCaja.montoConSigno(TipoMovimientoCaja.EGRESO, new BigDecimal("-5")));
        assertEquals(Tono.EXITO, LogicaMovimientosCaja.tonoMonto(TipoMovimientoCaja.INGRESO));
        assertEquals(Tono.PELIGRO, LogicaMovimientosCaja.tonoMonto(TipoMovimientoCaja.EGRESO));
    }
}
