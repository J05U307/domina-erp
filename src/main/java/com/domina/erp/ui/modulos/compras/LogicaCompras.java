package com.domina.erp.ui.modulos.compras;

import com.domina.erp.compras.dto.CompraFiltro;
import com.domina.erp.compras.dto.CompraResumenResponse;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.bloques.Filtros;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Lógica pura de la lista de Compras (sin JavaFX). */
final class LogicaCompras {

    static final String CLAVE_FECHAS = "fechas";
    static final String CLAVE_PROVEEDOR = "proveedor";
    static final String CLAVE_ESTADO = "estadoCompra";

    private LogicaCompras() {
    }

    /** Filtros de la barra → {@link CompraFiltro} (la búsqueda es por nº de documento o proveedor). */
    static CompraFiltro aFiltro(Filtros f) {
        ProveedorResumenResponse proveedor = f.valor(CLAVE_PROVEEDOR);
        EstadoCompra estado = f.valor(CLAVE_ESTADO);
        return new CompraFiltro(f.desde(CLAVE_FECHAS), f.hasta(CLAVE_FECHAS),
                proveedor == null ? null : proveedor.id(), estado, f.textoONulo());
    }

    /** Sin orden elegido, lo más reciente primero. */
    static Pageable conOrdenPorDefecto(Pageable p) {
        return p.getSort().isSorted() ? p
                : PageRequest.of(p.getPageNumber(), p.getPageSize(),
                        Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
    }

    /** "Factura F001-123", "Factura" (sin número) o "—" si no hay comprobante. */
    static String textoComprobante(TipoComprobante tipo, String numero) {
        boolean sinNumero = numero == null || numero.isBlank();
        if (tipo == null) {
            return sinNumero ? "—" : numero.trim();
        }
        String nombre = Estados.texto(tipo);
        return sinNumero ? nombre : nombre + " " + numero.trim();
    }

    static boolean esBorrador(CompraResumenResponse c) {
        return c != null && c.estado() == EstadoCompra.EN_PROCESO;
    }

    /** Acción principal: "Editar" para el borrador, "Ver" para la confirmada. */
    static String textoAccionPrincipal(CompraResumenResponse c) {
        return esBorrador(c) ? "Editar" : "Ver";
    }

    /** Solo el borrador se puede eliminar. */
    static boolean puedeEliminar(CompraResumenResponse c) {
        return esBorrador(c);
    }

    /** Descripción de la compra para mensajes ("la compra a Distribuidora SAC"). */
    static String descripcion(CompraResumenResponse c) {
        return c.proveedor() == null || c.proveedor().isBlank() ? "la compra" : "la compra a " + c.proveedor();
    }
}
