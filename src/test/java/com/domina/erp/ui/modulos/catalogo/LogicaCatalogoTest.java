package com.domina.erp.ui.modulos.catalogo;

import com.domina.erp.catalogo.dto.DetalleRecetaResponse;
import com.domina.erp.catalogo.dto.InsumoResumenResponse;
import com.domina.erp.catalogo.dto.RecetaResponse;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.modulos.catalogo.LogicaCatalogo.LineaReceta;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicaCatalogoTest {

    private static final InsumoResumenResponse LECHE = new InsumoResumenResponse(1L, "Leche", "ml");
    private static final InsumoResumenResponse CAFE = new InsumoResumenResponse(2L, "Café", "g");

    private static VarianteResponse v(long id, String producto, String nombre, boolean vendible) {
        return new VarianteResponse(id, 1L, producto, nombre, new BigDecimal("8"), null,
                TipoProducto.PREPARADO, vendible, Estado.ACTIVO);
    }

    @Test
    void filtroNormalizaTextoVacio() {
        assertNull(LogicaCatalogo.filtro("  ", Estado.ACTIVO, null, null).buscar());
        assertEquals("latte", LogicaCatalogo.filtro(" latte ", null, 3L, TipoProducto.REVENTA).buscar());
        assertEquals(3L, LogicaCatalogo.filtro("x", null, 3L, null).idCategoria());
    }

    @Test
    void lineasYRequestIdaYVuelta() {
        RecetaResponse r = new RecetaResponse(9L, 5L, Estado.ACTIVO, List.of(
                new DetalleRecetaResponse(1L, "Leche", new BigDecimal("200"), "ml"),
                new DetalleRecetaResponse(2L, "Café", new BigDecimal("18"), "g")));
        List<LineaReceta> ls = LogicaCatalogo.lineasDe(r);
        assertEquals(2, ls.size());
        assertEquals("ml", ls.get(0).simbolo());
        var req = LogicaCatalogo.request(ls);
        assertEquals(2L, req.insumos().get(1).idInsumo());
        assertEquals(new BigDecimal("18"), req.insumos().get(1).cantidad());
        assertTrue(LogicaCatalogo.lineasDe(null).isEmpty());
    }

    @Test
    void validarLinea() {
        Set<Long> activos = Set.of(1L);
        assertNull(LogicaCatalogo.validarLinea(new LineaReceta(LECHE, BigDecimal.TEN), activos));
        assertEquals("La cantidad debe ser mayor que cero",
                LogicaCatalogo.validarLinea(new LineaReceta(LECHE, BigDecimal.ZERO), activos));
        assertEquals("La cantidad debe ser mayor que cero",
                LogicaCatalogo.validarLinea(new LineaReceta(LECHE, null), activos));
        assertTrue(LogicaCatalogo.validarLinea(new LineaReceta(CAFE, BigDecimal.ONE), activos).contains("no está activo"));
        assertNull(LogicaCatalogo.validarLinea(new LineaReceta(CAFE, BigDecimal.ONE), null));
    }

    @Test
    void cambiosComparanNumeroSinEscala() {
        List<LineaReceta> a = List.of(new LineaReceta(LECHE, new BigDecimal("200.000")));
        assertFalse(LogicaCatalogo.hayCambios(a, List.of(new LineaReceta(LECHE, new BigDecimal("200")))));
        assertTrue(LogicaCatalogo.hayCambios(a, List.of(new LineaReceta(LECHE, new BigDecimal("201")))));
        assertTrue(LogicaCatalogo.hayCambios(a, List.of()));
        assertTrue(LogicaCatalogo.hayCambios(a, List.of(new LineaReceta(CAFE, new BigDecimal("200")))));
    }

    @Test
    void repetidosIgnoranLaPropiaLinea() {
        List<LineaReceta> ls = List.of(new LineaReceta(LECHE, BigDecimal.ONE), new LineaReceta(CAFE, BigDecimal.ONE));
        assertTrue(LogicaCatalogo.insumoRepetido(ls, 1, 1L));
        assertFalse(LogicaCatalogo.insumoRepetido(ls, 0, 1L));
    }

    @Test
    void textosDeVariantes() {
        assertEquals("Sin receta", LogicaCatalogo.textoNoVendible(TipoProducto.PREPARADO));
        assertEquals("Sin insumo", LogicaCatalogo.textoNoVendible(TipoProducto.REVENTA));
        List<VarianteResponse> vs = List.of(v(1, "Latte", "Chico", true), v(2, "Latte", "Grande", false));
        assertEquals("2 variantes · 1 sin receta", LogicaCatalogo.resumenVariantes(vs, TipoProducto.PREPARADO));
        assertEquals("1 variante", LogicaCatalogo.resumenVariantes(vs.subList(0, 1), TipoProducto.PREPARADO));
        assertTrue(LogicaCatalogo.haySinReceta(vs));
        assertFalse(LogicaCatalogo.haySinReceta(vs.subList(0, 1)));
        assertEquals("Latte Grande", LogicaCatalogo.nombreCompleto(vs.get(1)));
        assertEquals("Latte", LogicaCatalogo.nombreCompleto(v(3, "Latte", "latte", true)));
    }

    @Test
    void selectorSegmentadoHastaCuatro() {
        assertFalse(LogicaCatalogo.usarSegmentado(0));
        assertTrue(LogicaCatalogo.usarSegmentado(4));
        assertFalse(LogicaCatalogo.usarSegmentado(5));
    }

    @Test
    void titulosDePestanasCuentanLasSinReceta() {
        assertEquals("Variantes", LogicaCatalogo.tituloVariantes(List.of()));
        assertEquals("Receta", LogicaCatalogo.tituloReceta(List.of()));
        List<VarianteResponse> dos = List.of(v(1, "Cappuccino", "Grande", true), v(2, "Cappuccino", "Regular", false));
        assertEquals("Variantes · 2", LogicaCatalogo.tituloVariantes(dos));
        assertEquals("Receta · 1 sin receta", LogicaCatalogo.tituloReceta(dos));
        // Tras guardar la receta que faltaba, la recarga trae ambas vendibles y el contador desaparece.
        assertEquals("Receta", LogicaCatalogo.tituloReceta(
                List.of(v(1, "Cappuccino", "Grande", true), v(2, "Cappuccino", "Regular", true))));
    }

    @Test
    void agregarUnInsumoConservaLasLineasYCuentaComoCambio() {
        List<LineaReceta> guardadas = List.of(new LineaReceta(CAFE, new BigDecimal("18")),
                new LineaReceta(LECHE, new BigDecimal("180")));
        List<LineaReceta> conNueva = new java.util.ArrayList<>(guardadas);
        conNueva.add(new LineaReceta(new InsumoResumenResponse(3L, "Canela", "g"), null));
        assertEquals(guardadas, conNueva.subList(0, 2));
        assertTrue(LogicaCatalogo.hayCambios(guardadas, conNueva));
        // Repetido: no se agrega otra línea con el mismo insumo.
        assertTrue(LogicaCatalogo.insumoRepetido(conNueva, -1, CAFE.id()));
        assertFalse(LogicaCatalogo.insumoRepetido(conNueva, 0, CAFE.id()));
        assertEquals("La cantidad debe ser mayor que cero", LogicaCatalogo.validarLinea(conNueva.get(2), null));
    }
}
