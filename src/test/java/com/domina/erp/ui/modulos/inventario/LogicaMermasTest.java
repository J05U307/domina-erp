package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.ui.modulos.inventario.LogicaMermas.Nivel;
import com.domina.erp.ui.modulos.inventario.LogicaMermas.Operacion;
import com.domina.erp.ui.modulos.inventario.LogicaMermas.Vista;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class LogicaMermasTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Test
    void operacionesSeMapeanAlMovimiento() {
        assertEquals(TipoMovimiento.MERMA, Operacion.MERMA.movimiento());
        assertEquals(TipoMovimiento.AJUSTE_ENTRADA, Operacion.AJUSTE_ENTRADA.movimiento());
        assertEquals(TipoMovimiento.AJUSTE_SALIDA, Operacion.AJUSTE_SALIDA.movimiento());
        assertTrue(Operacion.AJUSTE_ENTRADA.suma());
        assertFalse(Operacion.MERMA.suma());
        assertFalse(Operacion.AJUSTE_SALIDA.suma());
    }

    @Test
    void mermaRestaDelStock() {
        Vista v = LogicaMermas.calcular(d("12.5"), d("2"), Operacion.MERMA, d("0.5"));
        assertEquals(0, d("-0.5").compareTo(v.cambio()));
        assertEquals(0, d("12").compareTo(v.resultante()));
        assertEquals(Nivel.OK, v.nivel());
    }

    @Test
    void ajusteDeEntradaSuma() {
        Vista v = LogicaMermas.calcular(d("1"), d("2"), Operacion.AJUSTE_ENTRADA, d("10"));
        assertEquals(0, d("11").compareTo(v.resultante()));
        assertEquals(Nivel.OK, v.nivel());
    }

    @Test
    void quedaBajoElMinimoOIgual() {
        assertEquals(Nivel.BAJO_MINIMO, LogicaMermas.calcular(d("5"), d("2"), Operacion.MERMA, d("3")).nivel());
        assertEquals(Nivel.BAJO_MINIMO, LogicaMermas.calcular(d("5"), d("2"), Operacion.AJUSTE_SALIDA, d("4")).nivel());
    }

    @Test
    void stockNegativo() {
        Vista v = LogicaMermas.calcular(d("1"), d("2"), Operacion.AJUSTE_SALIDA, d("3"));
        assertEquals(Nivel.NEGATIVO, v.nivel());
        assertEquals(0, d("-2").compareTo(v.resultante()));
    }

    @Test
    void sinCantidadValidaNoHayCambio() {
        for (BigDecimal c : new BigDecimal[]{null, BigDecimal.ZERO, d("-1")}) {
            Vista v = LogicaMermas.calcular(d("4"), d("1"), Operacion.MERMA, c);
            assertNull(v.cambio());
            assertNull(v.resultante());
            assertEquals(Nivel.OK, v.nivel());
        }
        assertEquals(0, BigDecimal.ZERO.compareTo(LogicaMermas.calcular(null, null, Operacion.MERMA, null).actual()));
    }

    @Test
    void textos() {
        assertEquals("−0.5 L", LogicaMermas.conSigno(d("-0.5"), "L"));
        assertEquals("+2 kg", LogicaMermas.conSigno(d("2"), "kg"));
        assertEquals("Merma registrada: −0.5 L de Leche entera",
                LogicaMermas.mensajeExito(Operacion.MERMA, d("0.5"), "L", "Leche entera"));
        assertEquals("Ajuste de entrada registrado: +3 kg de Harina",
                LogicaMermas.mensajeExito(Operacion.AJUSTE_ENTRADA, d("3"), "kg", "Harina"));
    }
}
