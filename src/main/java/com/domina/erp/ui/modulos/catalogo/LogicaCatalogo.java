package com.domina.erp.ui.modulos.catalogo;

import com.domina.erp.catalogo.dto.DetalleRecetaRequest;
import com.domina.erp.catalogo.dto.DetalleRecetaResponse;
import com.domina.erp.catalogo.dto.InsumoResumenResponse;
import com.domina.erp.catalogo.dto.ProductoFiltro;
import com.domina.erp.catalogo.dto.RecetaRequest;
import com.domina.erp.catalogo.dto.RecetaResponse;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.shared.enums.Estado;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Reglas puras (sin JavaFX) de Productos, variantes y recetas, para poder
 * probarlas sin toolkit.
 */
final class LogicaCatalogo {

    /** Hasta cuántas variantes se elige con {@code SegmentedControl}; más, con combo. */
    static final int MAX_SEGMENTADO = 4;

    private LogicaCatalogo() {
    }

    /** Una línea del editor de receta (inmutable). */
    record LineaReceta(InsumoResumenResponse insumo, BigDecimal cantidad) {

        Long idInsumo() {
            return insumo == null ? null : insumo.id();
        }

        String simbolo() {
            return insumo == null ? null : insumo.simbolo();
        }

        LineaReceta conCantidad(BigDecimal nueva) {
            return new LineaReceta(insumo, nueva);
        }

        LineaReceta conInsumo(InsumoResumenResponse nuevo) {
            return new LineaReceta(nuevo, cantidad);
        }
    }

    /** Filtro del servidor: texto vacío → {@code null} (sin filtrar). */
    static ProductoFiltro filtro(String buscar, Estado estado, Long idCategoria, TipoProducto tipo) {
        String q = buscar == null || buscar.isBlank() ? null : buscar.trim();
        return new ProductoFiltro(q, estado, idCategoria, tipo);
    }

    /** Líneas a partir de la receta guardada ({@code null} = sin receta = sin líneas). */
    static List<LineaReceta> lineasDe(RecetaResponse receta) {
        if (receta == null || receta.insumos() == null) {
            return List.of();
        }
        List<LineaReceta> r = new ArrayList<>();
        for (DetalleRecetaResponse d : receta.insumos()) {
            r.add(new LineaReceta(new InsumoResumenResponse(d.idInsumo(), d.nombre(), d.unidad()), d.cantidad()));
        }
        return r;
    }

    /** Request para {@code RecetaController.guardar}. */
    static RecetaRequest request(List<LineaReceta> lineas) {
        return new RecetaRequest(lineas.stream()
                .map(l -> new DetalleRecetaRequest(l.idInsumo(), l.cantidad()))
                .toList());
    }

    /**
     * Error de una línea o {@code null}. {@code activos} son los ids de los
     * insumos activos ({@code null} = no se conocen y no se revisa).
     */
    static String validarLinea(LineaReceta l, Set<Long> activos) {
        if (l.idInsumo() == null) {
            return "Elige un insumo";
        }
        if (activos != null && !activos.contains(l.idInsumo())) {
            return "El insumo «" + l.insumo().nombre() + "» no está activo; cámbialo o quítalo";
        }
        if (l.cantidad() == null || l.cantidad().signum() <= 0) {
            return "La cantidad debe ser mayor que cero";
        }
        return null;
    }

    /** ¿Las líneas difieren de las guardadas? (mismo orden, insumo y cantidad numérica). */
    static boolean hayCambios(List<LineaReceta> originales, List<LineaReceta> actuales) {
        if (originales.size() != actuales.size()) {
            return true;
        }
        for (int i = 0; i < originales.size(); i++) {
            LineaReceta a = originales.get(i);
            LineaReceta b = actuales.get(i);
            if (!Objects.equals(a.idInsumo(), b.idInsumo()) || !mismoNumero(a.cantidad(), b.cantidad())) {
                return true;
            }
        }
        return false;
    }

    private static boolean mismoNumero(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return a == b;
        }
        return a.compareTo(b) == 0;
    }

    /** ¿Ya hay otra línea (distinta de {@code indice}) con ese insumo? */
    static boolean insumoRepetido(List<LineaReceta> lineas, int indice, Long idInsumo) {
        for (int i = 0; i < lineas.size(); i++) {
            if (i != indice && Objects.equals(lineas.get(i).idInsumo(), idInsumo)) {
                return true;
            }
        }
        return false;
    }

    /** Texto del badge "Vendible" según el tipo: sin receta (PREPARADO) o sin insumo (REVENTA). */
    static String textoNoVendible(TipoProducto tipo) {
        return tipo == TipoProducto.REVENTA ? "Sin insumo" : "Sin receta";
    }

    /** "3 variantes · 1 sin receta". */
    static String resumenVariantes(List<VarianteResponse> variantes, TipoProducto tipo) {
        int n = variantes.size();
        long sin = variantes.stream().filter(v -> !v.vendible()).count();
        String base = n == 1 ? "1 variante" : n + " variantes";
        if (sin == 0 || n == 0) {
            return base;
        }
        return base + " · " + sin + " " + textoNoVendible(tipo).toLowerCase();
    }

    /** Título de la pestaña: "Variantes" o "Variantes · 3". */
    static String tituloVariantes(List<VarianteResponse> variantes) {
        return variantes.isEmpty() ? "Variantes" : "Variantes · " + variantes.size();
    }

    /** Título de la pestaña: "Receta" o "Receta · 2 sin receta" (se recalcula tras guardar). */
    static String tituloReceta(List<VarianteResponse> variantes) {
        long sin = variantes.stream().filter(v -> !v.vendible()).count();
        return sin == 0 ? "Receta" : "Receta · " + sin + " sin receta";
    }

    /** ¿Alguna variante sin receta? (para activar "Solo sin receta" por defecto). */
    static boolean haySinReceta(List<VarianteResponse> variantes) {
        return variantes.stream().anyMatch(v -> !v.vendible());
    }

    /** "Capuccino Grande" (producto + variante, sin repetir si coinciden). */
    static String nombreCompleto(VarianteResponse v) {
        String p = v.productoNombre() == null ? "" : v.productoNombre().trim();
        String n = v.nombre() == null ? "" : v.nombre().trim();
        if (p.isEmpty()) {
            return n;
        }
        if (n.isEmpty() || p.equalsIgnoreCase(n)) {
            return p;
        }
        return p + " " + n;
    }

    /** ¿Selector segmentado (pocas variantes) o combo? */
    static boolean usarSegmentado(int variantes) {
        return variantes > 0 && variantes <= MAX_SEGMENTADO;
    }
}
