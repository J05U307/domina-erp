package com.domina.erp.ui.modulos.compras;

import com.domina.erp.compras.dto.CompraFiltro;
import com.domina.erp.compras.dto.CompraResumenResponse;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.shell.FiltroInicial;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LogicaComprasTest {

    private static CompraResumenResponse compra(EstadoCompra estado, TipoComprobante tipo, String numero) {
        return new CompraResumenResponse(1L, LocalDateTime.now(), 2L, "Distribuidora Sur", tipo, numero,
                BigDecimal.TEN, estado, false, "admin");
    }

    @Test
    void filtroTomaFechasProveedorEstadoYBusqueda() {
        Map<String, Object> m = new HashMap<>();
        m.put("fechas", RangoFechas.Rango.personalizado(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 7)));
        m.put("proveedor", new ProveedorResumenResponse(7L, "Sur", null, null));
        m.put("estadoCompra", EstadoCompra.EN_PROCESO);
        m.put(Filtros.BUSQUEDA, " F001 ");
        CompraFiltro f = LogicaCompras.aFiltro(new Filtros(m));
        assertEquals(LocalDate.of(2026, 11, 1), f.desde());
        assertEquals(LocalDate.of(2026, 11, 7), f.hasta());
        assertEquals(7L, f.idProveedor());
        assertEquals(EstadoCompra.EN_PROCESO, f.estado());
        assertNotNull(f.buscar());
    }

    @Test
    void sinFiltrosNoRestringe() {
        CompraFiltro f = LogicaCompras.aFiltro(new Filtros(Map.of()));
        assertNull(f.desde());
        assertNull(f.idProveedor());
        assertNull(f.estado());
        assertNull(f.buscar());
    }

    @Test
    void ordenPorDefectoEsLoMasRecientePrimero() {
        Sort s = LogicaCompras.conOrdenPorDefecto(PageRequest.of(0, 20)).getSort();
        assertEquals(Sort.Direction.DESC, s.getOrderFor("fecha").getDirection());
        assertEquals(Sort.by("total"),
                LogicaCompras.conOrdenPorDefecto(PageRequest.of(0, 20, Sort.by("total"))).getSort());
    }

    @Test
    void textoDelComprobante() {
        assertEquals("Factura F001-123", LogicaCompras.textoComprobante(TipoComprobante.FACTURA, "F001-123"));
        assertEquals("Guía de remisión T001-9", LogicaCompras.textoComprobante(TipoComprobante.GUIA_REMISION, " T001-9 "));
        assertEquals("Boleta", LogicaCompras.textoComprobante(TipoComprobante.BOLETA, null));
        assertEquals("—", LogicaCompras.textoComprobante(null, null));
        assertEquals("B-1", LogicaCompras.textoComprobante(null, "B-1"));
    }

    @Test
    void accionesSegunElEstado() {
        CompraResumenResponse borrador = compra(EstadoCompra.EN_PROCESO, null, null);
        CompraResumenResponse confirmada = compra(EstadoCompra.CONFIRMADA, TipoComprobante.FACTURA, "F1");
        assertEquals("Editar", LogicaCompras.textoAccionPrincipal(borrador));
        assertEquals("Ver", LogicaCompras.textoAccionPrincipal(confirmada));
        assertTrue(LogicaCompras.puedeEliminar(borrador));
        assertFalse(LogicaCompras.puedeEliminar(confirmada));
        assertEquals("la compra a Distribuidora Sur", LogicaCompras.descripcion(borrador));
    }

    @Test
    void presentacionDeEstadosYComprobantes() {
        assertEquals("Borrador", Estados.texto(EstadoCompra.EN_PROCESO));
        assertEquals(Tono.ADVERTENCIA, Estados.presentacion(EstadoCompra.EN_PROCESO).tono());
        assertEquals("Confirmada", Estados.texto(EstadoCompra.CONFIRMADA));
        assertEquals(Tono.EXITO, Estados.presentacion(EstadoCompra.CONFIRMADA).tono());
        assertEquals("Nota de venta", Estados.texto(TipoComprobante.NOTA_VENTA));
        assertEquals("Guía de remisión", Estados.texto(TipoComprobante.GUIA_REMISION));
    }

    @Test
    void filtroInicialDeBorradoresYAtajoDe30Dias() {
        assertTrue(FiltroInicial.comprasBorrador().soloBorradores());
        assertFalse(FiltroInicial.bajoStock().soloBorradores());
        RangoFechas.Rango r = RangoFechas.Rango.de(RangoFechas.Atajo.ULTIMOS_30_DIAS, LocalDate.of(2026, 11, 30));
        assertEquals(LocalDate.of(2026, 11, 1), r.desde());
        assertEquals("Últimos 30 días", r.etiqueta());
    }
}
