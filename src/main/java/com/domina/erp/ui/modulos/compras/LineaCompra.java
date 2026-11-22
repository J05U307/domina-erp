package com.domina.erp.ui.modulos.compras;

import com.domina.erp.compras.dto.DetalleCompraResponse;
import com.domina.erp.compras.dto.LineaCompraRequest;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.UnidadMedidaResumenResponse;

import java.math.BigDecimal;

/**
 * Línea del documento de compra en el editor (inmutable).
 *
 * @param idInsumo         insumo comprado
 * @param insumo           nombre del insumo
 * @param unidadBase       unidad en la que el insumo lleva su stock (define las unidades compatibles)
 * @param unidad           unidad de compra elegida
 * @param cantidad         cantidad en la unidad de compra
 * @param costo            costo por unidad de COMPRA
 * @param subtotalGuardado subtotal calculado por el backend ({@code null} si la línea se editó o es nueva)
 */
public record LineaCompra(Long idInsumo, String insumo, UnidadMedidaResumenResponse unidadBase,
                          UnidadMedidaResumenResponse unidad, BigDecimal cantidad, BigDecimal costo,
                          BigDecimal subtotalGuardado) {

    /** Línea guardada (viene del backend con su subtotal definitivo). */
    public static LineaCompra de(DetalleCompraResponse d) {
        return new LineaCompra(d.idInsumo(), d.insumo(), d.unidadBase(), d.unidadCompra(), d.cantidadCompra(),
                d.costoUnitario(), d.subtotal());
    }

    /** Línea nueva para un insumo: 1 unidad base y su último costo (si lo hay). */
    public static LineaCompra nueva(InsumoResponse i) {
        return new LineaCompra(i.id(), i.nombre(), i.unidadBase(), i.unidadBase(), BigDecimal.ONE,
                LogicaDocumentoCompra.costoInicial(i), null);
    }

    public LineaCompra conCantidad(BigDecimal v) {
        return new LineaCompra(idInsumo, insumo, unidadBase, unidad, v, costo, null);
    }

    public LineaCompra conUnidad(UnidadMedidaResumenResponse v) {
        return new LineaCompra(idInsumo, insumo, unidadBase, v == null ? unidad : v, cantidad, costo, null);
    }

    public LineaCompra conCosto(BigDecimal v) {
        return new LineaCompra(idInsumo, insumo, unidadBase, unidad, cantidad, v, null);
    }

    /** Sin el subtotal del backend (para comparar solo lo que edita el usuario). */
    public LineaCompra sinSubtotal() {
        return subtotalGuardado == null ? this : new LineaCompra(idInsumo, insumo, unidadBase, unidad, cantidad, costo, null);
    }

    /** El del backend si la línea está guardada; si no, el provisional (cantidad × costo). */
    public BigDecimal subtotal() {
        return subtotalGuardado != null ? subtotalGuardado : LogicaDocumentoCompra.subtotalProvisional(cantidad, costo);
    }

    public String simboloUnidad() {
        return unidad == null ? null : unidad.simbolo();
    }

    public LineaCompraRequest aRequest() {
        return new LineaCompraRequest(idInsumo, unidad == null ? null : unidad.id(), cantidad, costo);
    }
}
