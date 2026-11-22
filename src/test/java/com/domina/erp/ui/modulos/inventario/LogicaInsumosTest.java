package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.UnidadMedidaResumenResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.bloques.Filtros;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicaInsumosTest {

    @Test
    void filtroTraduceBusquedaEstadoYBajoStock() {
        InsumoFiltro f = LogicaInsumos.aFiltro(new Filtros(Map.of(
                Filtros.BUSQUEDA, "  harina ", "estado", Estado.ACTIVO, "bajoStock", true)));
        assertEquals("harina", f.buscar());
        assertEquals(Estado.ACTIVO, f.estado());
        assertEquals(Boolean.TRUE, f.bajoStock());
    }

    @Test
    void filtroSinNadaNoRestringe() {
        InsumoFiltro f = LogicaInsumos.aFiltro(new Filtros(Map.of(Filtros.BUSQUEDA, "", "bajoStock", false)));
        assertNull(f.buscar());
        assertNull(f.estado());
        assertNull(f.bajoStock());
    }

    @Test
    void ordenPorDefectoEsNombreYRespetaElElegido() {
        assertEquals(Sort.by("nombre").ascending(),
                LogicaInsumos.conOrdenPorDefecto(PageRequest.of(2, 20)).getSort());
        assertEquals(Sort.by("stockActual").descending(),
                LogicaInsumos.conOrdenPorDefecto(PageRequest.of(0, 20, Sort.by("stockActual").descending())).getSort());
        assertEquals(2, LogicaInsumos.conOrdenPorDefecto(PageRequest.of(2, 20)).getPageNumber());
    }

    @Test
    void textoDeStockActualIncluyeUnidad() {
        InsumoResponse i = new InsumoResponse(1L, new UnidadMedidaResumenResponse(1L, "Litro", "L"), "Leche", null,
                new BigDecimal("12.5"), BigDecimal.ONE, Estado.ACTIVO);
        String t = LogicaInsumos.textoStockActual(i);
        assertTrue(t.startsWith("Stock actual: ") && t.contains(" L ") && t.contains("compras, mermas o ajustes"), t);
    }

    @Test
    void minimoNegativoSeRechaza() {
        assertNull(LogicaInsumos.validarMinimo(BigDecimal.ZERO));
        assertNull(LogicaInsumos.validarMinimo(null));
        assertTrue(LogicaInsumos.validarMinimo(new BigDecimal("-1")) != null);
    }
}
