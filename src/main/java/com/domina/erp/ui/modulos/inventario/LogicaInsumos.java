package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.infra.Formato;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;

/** Lógica pura de la pantalla Insumos (sin toolkit, para probarla). */
final class LogicaInsumos {

    /** Clave del check "Solo bajo stock" en la barra de filtros. */
    static final String CLAVE_BAJO_STOCK = "bajoStock";

    private LogicaInsumos() {
    }

    /** Filtros de la barra → {@link InsumoFiltro} del backend. */
    static InsumoFiltro aFiltro(Filtros f) {
        Estado estado = f.valor("estado");
        return new InsumoFiltro(f.textoONulo(), estado, f.activo(CLAVE_BAJO_STOCK) ? Boolean.TRUE : null);
    }

    /** Sin orden elegido, alfabético por nombre. */
    static Pageable conOrdenPorDefecto(Pageable p) {
        return p.getSort().isSorted() ? p
                : PageRequest.of(p.getPageNumber(), p.getPageSize(), Sort.by("nombre").ascending());
    }

    /** Texto informativo del formulario (INV-04: el stock no se edita aquí). */
    static String textoStockActual(InsumoResponse i) {
        return "Stock actual: " + Formato.cantidad(i.stockActual()) + " " + i.unidadBase().simbolo()
                + " (se modifica con compras, mermas o ajustes)";
    }

    /** El stock mínimo no puede ser negativo (mensaje de error o {@code null}). */
    static String validarMinimo(BigDecimal v) {
        return v != null && v.signum() < 0 ? "El stock mínimo no puede ser negativo" : null;
    }
}
