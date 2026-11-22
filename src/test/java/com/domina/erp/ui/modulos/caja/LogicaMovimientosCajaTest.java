package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.dto.MovimientoUnificadoResponse;
import com.domina.erp.caja.dto.OrigenMovimientoCaja;
import com.domina.erp.caja.dto.TipoMovimientoVista;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.ui.componentes.basicos.Estados;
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

    private static MovimientoUnificadoResponse fila(TipoMovimientoVista tipo, String monto, String medio,
                                                    TipoMedioPago tipoMedio, boolean entra) {
        OrigenMovimientoCaja origen = tipo == TipoMovimientoVista.VENTA ? OrigenMovimientoCaja.VENTA : OrigenMovimientoCaja.MANUAL;
        return new MovimientoUnificadoResponse("X-1", 1L, origen, tipo, null, "Venta N.º 2 · " + medio,
                new BigDecimal(monto), medio, tipoMedio, entra, "Ana", "Caja principal", 1L, null);
    }

    @Test
    void listaUnificadaSignoTonoYMedio() {
        MovimientoUnificadoResponse yape = fila(TipoMovimientoVista.VENTA, "15", "Yape", TipoMedioPago.DIGITAL, false);
        MovimientoUnificadoResponse efectivo = fila(TipoMovimientoVista.VENTA, "10", "Efectivo", TipoMedioPago.EFECTIVO, true);
        MovimientoUnificadoResponse egreso = fila(TipoMovimientoVista.EGRESO, "-12", null, null, true);
        assertEquals("+S/ 15.00", LogicaMovimientosCaja.montoConSigno(yape.monto()));
        assertEquals("−S/ 12.00", LogicaMovimientosCaja.montoConSigno(egreso.monto()));
        assertEquals("", LogicaMovimientosCaja.montoConSigno((BigDecimal) null));
        assertEquals(Tono.NEUTRO, LogicaMovimientosCaja.tonoMonto(yape));
        assertEquals(Tono.EXITO, LogicaMovimientosCaja.tonoMonto(efectivo));
        assertEquals(Tono.PELIGRO, LogicaMovimientosCaja.tonoMonto(egreso));
        assertEquals("Yape", LogicaMovimientosCaja.textoMedio(yape));
        assertEquals("—", LogicaMovimientosCaja.textoMedio(egreso));
    }

    @Test
    void textosDelTipo() {
        assertEquals("Ventas", LogicaMovimientosCaja.textoFiltroTipo(TipoMovimientoVista.VENTA));
        assertEquals("Ingresos", LogicaMovimientosCaja.textoFiltroTipo(TipoMovimientoVista.INGRESO));
        assertEquals("Egresos", LogicaMovimientosCaja.textoFiltroTipo(TipoMovimientoVista.EGRESO));
        assertEquals("Venta", Estados.texto(TipoMovimientoVista.VENTA));
        assertEquals(Tono.PRIMARIO, Estados.presentacion(TipoMovimientoVista.VENTA).tono());
        assertEquals(Tono.EXITO, Estados.presentacion(TipoMovimientoVista.INGRESO).tono());
        assertEquals(Tono.PELIGRO, Estados.presentacion(TipoMovimientoVista.EGRESO).tono());
    }
}
