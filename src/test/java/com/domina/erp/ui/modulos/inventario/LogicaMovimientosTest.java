package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LogicaMovimientosTest {

    private static MovimientoInventarioResponse mov(TipoMovimiento tipo, String cantidad) {
        return new MovimientoInventarioResponse(1L, 2L, "Harina", "kg", tipo, new BigDecimal(cantidad),
                LocalDateTime.now(), "x", "admin");
    }

    @Test
    void filtroTomaFechasYTipo() {
        RangoFechas.Rango r = RangoFechas.Rango.personalizado(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 7));
        MovimientoFiltro f = LogicaMovimientos.aFiltro(new Filtros(Map.of("fechas", r, "tipo", TipoMovimiento.MERMA)));
        assertEquals(LocalDate.of(2026, 11, 1), f.desde());
        assertEquals(LocalDate.of(2026, 11, 7), f.hasta());
        assertEquals(TipoMovimiento.MERMA, f.tipo());
    }

    @Test
    void sinFiltrosNoRestringe() {
        MovimientoFiltro f = LogicaMovimientos.aFiltro(new Filtros(Map.of()));
        assertNull(f.desde());
        assertNull(f.hasta());
        assertNull(f.tipo());
    }

    @Test
    void ordenPorDefectoEsLoMasRecientePrimero() {
        Sort s = LogicaMovimientos.conOrdenPorDefecto(PageRequest.of(0, 20)).getSort();
        assertEquals(Sort.Direction.DESC, s.getOrderFor("fecha").getDirection());
        assertEquals(Sort.by("cantidad"),
                LogicaMovimientos.conOrdenPorDefecto(PageRequest.of(0, 20, Sort.by("cantidad"))).getSort());
    }

    @Test
    void cantidadLlevaSignoSegunElTipo() {
        assertEquals(new BigDecimal("5"), LogicaMovimientos.cantidadConSigno(mov(TipoMovimiento.ENTRADA_COMPRA, "5")));
        assertEquals(new BigDecimal("-5"), LogicaMovimientos.cantidadConSigno(mov(TipoMovimiento.MERMA, "5")));
        assertEquals(new BigDecimal("-5"), LogicaMovimientos.cantidadConSigno(mov(TipoMovimiento.AJUSTE_SALIDA, "-5")));
    }
}
