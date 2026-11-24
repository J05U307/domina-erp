package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.ui.componentes.bloques.Filtros;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;

/** Lógica pura de la pantalla Movimientos (kardex). */
final class LogicaMovimientos {

    static final String CLAVE_FECHAS = "fechas";
    static final String CLAVE_TIPO = "tipo";
    static final String CLAVE_INSUMO = "insumo";

    private LogicaMovimientos() {
    }

    /** Filtros de la barra → {@link MovimientoFiltro} (el insumo va aparte, como primer parámetro). */
    static MovimientoFiltro aFiltro(Filtros f) {
        TipoMovimiento tipo = f.valor(CLAVE_TIPO);
        return new MovimientoFiltro(f.desde(CLAVE_FECHAS), f.hasta(CLAVE_FECHAS), tipo);
    }

    /** Sin orden elegido, lo más reciente primero. */
    static Pageable conOrdenPorDefecto(Pageable p) {
        return p.getSort().isSorted() ? p
                : PageRequest.of(p.getPageNumber(), p.getPageSize(), Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
    }

    /** Cantidad con signo según el tipo (entradas +, salidas −). */
    static BigDecimal cantidadConSigno(MovimientoInventarioResponse m) {
        BigDecimal v = m.cantidad().abs();
        return m.tipo().esEntrada() ? v : v.negate();
    }

    /** Origen del movimiento para el detalle. */
    static String origen(MovimientoInventarioResponse m) {
        return switch (m.tipo()) {
            case ENTRADA_COMPRA -> "Compra a proveedor";
            case SALIDA_VENTA -> "Venta";
            case MERMA -> "Merma registrada";
            case AJUSTE_ENTRADA, AJUSTE_SALIDA -> "Ajuste de inventario";
        };
    }
}
