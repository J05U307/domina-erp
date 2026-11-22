package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.shell.PaginaMenu;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/** Reglas puras de Inicio (sin JavaFX): saludo, accesos por rol y conteos. */
final class LogicaInicio {

    /** Máximo de accesos rápidos mostrados. */
    static final int MAX_ACCESOS = 4;

    /**
     * Accesos por rol, en orden. Quien vende (CAJERO y ADMINISTRADOR) tiene primero el
     * Punto de Venta y el Historial de Ventas; Caja no va aquí porque tiene su tarjeta propia.
     */
    private static final Map<String, List<PaginaMenu>> PREFERIDAS = Map.of(
            Roles.ADMINISTRADOR, List.of(PaginaMenu.POS_VENTAS, PaginaMenu.HISTORIAL_VENTAS,
                    PaginaMenu.INSUMOS, PaginaMenu.PRODUCTOS),
            Roles.ALMACEN, List.of(PaginaMenu.INSUMOS, PaginaMenu.MOVIMIENTOS,
                    PaginaMenu.MERMAS_AJUSTES, PaginaMenu.UNIDADES),
            Roles.COMPRAS, List.of(PaginaMenu.INSUMOS, PaginaMenu.PROVEEDORES,
                    PaginaMenu.COMPRAS, PaginaMenu.UNIDADES),
            Roles.CAJERO, List.of(PaginaMenu.POS_VENTAS, PaginaMenu.HISTORIAL_VENTAS,
                    PaginaMenu.PRODUCTOS, PaginaMenu.CATEGORIAS));

    private LogicaInicio() {
    }

    /** "Buenos días" (5–11 h), "Buenas tardes" (12–18 h) o "Buenas noches". */
    static String saludo(LocalTime hora) {
        int h = hora.getHour();
        if (h >= 5 && h < 12) {
            return "Buenos días";
        }
        return h >= 12 && h < 19 ? "Buenas tardes" : "Buenas noches";
    }

    /** "Buenos días, Ana María" (sin nombres: solo el saludo). */
    static String saludoCompleto(LocalTime hora, String nombres) {
        String s = saludo(hora);
        return nombres == null || nombres.isBlank() ? s : s + ", " + nombres.trim();
    }

    /** Hasta {@value #MAX_ACCESOS} páginas preferidas del rol que este puede ver. */
    static List<PaginaMenu> accesosRapidos(String rol) {
        List<PaginaMenu> base = PREFERIDAS.getOrDefault(rol, List.of());
        return base.stream()
                .filter(p -> p != PaginaMenu.INICIO && p.visiblePara(rol))
                .limit(MAX_ACCESOS)
                .toList();
    }

    /** KPIs de insumos: ADMINISTRADOR y ALMACEN. */
    static boolean verKpisInsumos(String rol) {
        return Roles.ADMINISTRADOR.equals(rol) || Roles.ALMACEN.equals(rol);
    }

    /** Tarjeta "Compras en borrador": quien puede abrir Compras (ADMINISTRADOR y COMPRAS). */
    static boolean verComprasBorrador(String rol) {
        return PaginaMenu.COMPRAS.visiblePara(rol);
    }

    /** Acción "Registrar compra" en la lista de bajo stock: quien puede abrir Compras. */
    static boolean puedeRegistrarCompra(String rol) {
        return PaginaMenu.COMPRAS.visiblePara(rol);
    }

    /** Lista de bajo stock: quien puede abrir Insumos (ADMIN, COMPRAS, ALMACEN). */
    static boolean verBajoStock(String rol) {
        return PaginaMenu.INSUMOS.visiblePara(rol);
    }

    /** Últimos movimientos: quien puede abrir Movimientos (ADMIN, ALMACEN). */
    static boolean verMovimientos(String rol) {
        return PaginaMenu.MOVIMIENTOS.visiblePara(rol);
    }

    /** Tarjeta "Caja" (estado de la caja de esta PC): quien puede abrir Caja (ADMINISTRADOR y CAJERO). */
    static boolean verCaja(String rol) {
        return PaginaMenu.CAJA_APERTURA.visiblePara(rol);
    }

    /** Tarjeta "Ventas de hoy": quien puede vender en el POS (ADMINISTRADOR y CAJERO). */
    static boolean verVentasHoy(String rol) {
        return PaginaMenu.POS_VENTAS.visiblePara(rol);
    }

    /** El CAJERO ve solo sus ventas ("Mis ventas de hoy"); el ADMINISTRADOR, todas. */
    static String tituloVentasHoy(String rol) {
        return Roles.CAJERO.equals(rol) ? "Mis ventas de hoy" : "Ventas de hoy";
    }

    /** Insumos sin existencias (stock ≤ 0) dentro de la lista dada. */
    static long contarSinStock(List<InsumoResponse> insumos) {
        return insumos.stream()
                .filter(i -> i.stockActual() == null || i.stockActual().signum() <= 0)
                .count();
    }
}
