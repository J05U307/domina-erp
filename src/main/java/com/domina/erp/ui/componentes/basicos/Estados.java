package com.domina.erp.ui.componentes.basicos;

import com.domina.erp.caja.dto.TipoMovimientoVista;
import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.inventario.entity.Magnitud;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.tema.Iconos;
import org.kordamp.ikonli.Ikon;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registro central enum → presentación (texto, tono, ícono). Así cada estado
 * se ve igual en toda la app (badges, combos, filtros).
 *
 * <pre>{@code
 * Estados.registrar(EstadoCompra.BORRADOR, new Estados.Presentacion("Borrador", Tono.ADVERTENCIA, null));
 * Estados.presentacion(Estado.ACTIVO).texto(); // "Activo"
 * }</pre>
 */
public final class Estados {

    public record Presentacion(String texto, Tono tono, Ikon icono) {
    }

    private static final Map<Enum<?>, Presentacion> REGISTRO = new ConcurrentHashMap<>();

    static {
        registrar(Estado.ACTIVO, new Presentacion("Activo", Tono.EXITO, null));
        registrar(Estado.INACTIVO, new Presentacion("Inactivo", Tono.NEUTRO, null));

        registrar(TipoProducto.PREPARADO, new Presentacion("Preparado", Tono.PRIMARIO, Iconos.PRODUCTO));
        registrar(TipoProducto.REVENTA, new Presentacion("Reventa", Tono.INFO, Iconos.INSUMO));

        registrar(TipoMovimiento.ENTRADA_COMPRA, new Presentacion("Compra", Tono.EXITO, Iconos.ENTRADA));
        registrar(TipoMovimiento.AJUSTE_ENTRADA, new Presentacion("Ajuste entrada", Tono.EXITO, Iconos.ENTRADA));
        registrar(TipoMovimiento.SALIDA_VENTA, new Presentacion("Venta", Tono.INFO, Iconos.SALIDA));
        registrar(TipoMovimiento.MERMA, new Presentacion("Merma", Tono.PELIGRO, Iconos.MERMA));
        registrar(TipoMovimiento.AJUSTE_SALIDA, new Presentacion("Ajuste salida", Tono.ADVERTENCIA, Iconos.SALIDA));

        registrar(Magnitud.MASA, new Presentacion("Masa", Tono.NEUTRO, null));
        registrar(Magnitud.VOLUMEN, new Presentacion("Volumen", Tono.NEUTRO, null));
        registrar(Magnitud.UNIDAD, new Presentacion("Unidad", Tono.NEUTRO, null));

        registrar(TipoMedioPago.EFECTIVO, new Presentacion("Efectivo", Tono.EXITO, Iconos.EFECTIVO));
        registrar(TipoMedioPago.TARJETA, new Presentacion("Tarjeta", Tono.INFO, Iconos.TARJETA));
        registrar(TipoMedioPago.DIGITAL, new Presentacion("Digital", Tono.PRIMARIO, Iconos.DIGITAL));
        registrar(TipoMedioPago.OTRO, new Presentacion("Otro", Tono.NEUTRO, Iconos.OTRO_PAGO));

        registrar(TipoCliente.PERSONA, new Presentacion("Persona", Tono.INFO, Iconos.USUARIO));
        registrar(TipoCliente.EMPRESA, new Presentacion("Empresa", Tono.PRIMARIO, Iconos.EMPRESA));

        registrar(TipoDocumento.DNI, new Presentacion("DNI", Tono.NEUTRO, null));
        registrar(TipoDocumento.RUC, new Presentacion("RUC", Tono.NEUTRO, null));
        registrar(TipoDocumento.OTRO, new Presentacion("Otro", Tono.NEUTRO, null));

        registrar(EstadoCompra.EN_PROCESO, new Presentacion("Borrador", Tono.ADVERTENCIA, Iconos.EDITAR));
        registrar(EstadoCompra.CONFIRMADA, new Presentacion("Confirmada", Tono.EXITO, Iconos.CHECK));

        registrar(EstadoSesionCaja.ABIERTA, new Presentacion("Abierta", Tono.EXITO, null));
        registrar(EstadoSesionCaja.CERRADA, new Presentacion("Cerrada", Tono.NEUTRO, null));
        registrar(TipoMovimientoCaja.INGRESO, new Presentacion("Ingreso", Tono.EXITO, Iconos.ENTRADA));
        registrar(TipoMovimientoCaja.EGRESO, new Presentacion("Egreso", Tono.PELIGRO, Iconos.SALIDA));
        // Lista unificada de caja: los pagos de ventas se muestran junto a ingresos y egresos.
        registrar(TipoMovimientoVista.VENTA, new Presentacion("Venta", Tono.PRIMARIO, Iconos.POS));
        registrar(TipoMovimientoVista.INGRESO, new Presentacion("Ingreso", Tono.EXITO, Iconos.ENTRADA));
        registrar(TipoMovimientoVista.EGRESO, new Presentacion("Egreso", Tono.PELIGRO, Iconos.SALIDA));

        registrar(TipoComprobante.FACTURA, new Presentacion("Factura", Tono.NEUTRO, null));
        registrar(TipoComprobante.BOLETA, new Presentacion("Boleta", Tono.NEUTRO, null));
        registrar(TipoComprobante.NOTA_VENTA, new Presentacion("Nota de venta", Tono.NEUTRO, null));
        registrar(TipoComprobante.GUIA_REMISION, new Presentacion("Guía de remisión", Tono.NEUTRO, null));
        registrar(TipoComprobante.OTRO, new Presentacion("Otro", Tono.NEUTRO, null));
    }

    private Estados() {
    }

    public static void registrar(Enum<?> valor, Presentacion presentacion) {
        REGISTRO.put(valor, presentacion);
    }

    /** Presentación registrada o, si no hay, texto legible con tono neutro. */
    public static Presentacion presentacion(Enum<?> valor) {
        if (valor == null) {
            return new Presentacion("", Tono.NEUTRO, null);
        }
        Presentacion p = REGISTRO.get(valor);
        return p != null ? p : new Presentacion(Formato.legible(valor), Tono.NEUTRO, null);
    }

    public static String texto(Enum<?> valor) {
        return presentacion(valor).texto();
    }
}
