package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.modulos.ventas.ticket.LogicaTicket;
import com.domina.erp.ventas.dto.CajeroResumen;
import com.domina.erp.ventas.dto.ResumenHistorialResponse;
import com.domina.erp.ventas.dto.VentaFiltro;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;

/**
 * Lógica pura del Historial de ventas (sin JavaFX): filtros → {@link VentaFiltro},
 * búsqueda por número, textos de las celdas y columnas según el rol.
 */
final class LogicaHistorialVentas {

    static final String CLAVE_FECHAS = "fechas";
    static final String CLAVE_CLIENTE = "cliente";
    static final String CLAVE_MEDIO = "medioPago";
    static final String CLAVE_CAJA = "caja";
    static final String CLAVE_CAJERO = "cajero";

    static final String COL_NUMERO = "N.º";
    static final String COL_FECHA = "Fecha y hora";
    static final String COL_CLIENTE = "Cliente";
    static final String COL_CAJERO = "Cajero";
    static final String COL_CAJA = "Caja";
    static final String COL_MEDIOS = "Medios de pago";
    static final String COL_TOTAL = "Total";

    /** Número imposible: un texto que no es un número de venta no debe traer resultados. */
    static final long SIN_COINCIDENCIA = -1L;

    private LogicaHistorialVentas() {
    }

    /**
     * Filtros de la barra → {@link VentaFiltro}. El cajero solo se envía si quien mira es
     * ADMINISTRADOR (para el CAJERO el backend fuerza de todos modos sus propias ventas).
     */
    static VentaFiltro aFiltro(Filtros f, boolean esAdministrador) {
        ClienteResumenResponse cliente = f.valor(CLAVE_CLIENTE);
        MedioPagoResponse medio = f.valor(CLAVE_MEDIO);
        CajaResponse caja = f.valor(CLAVE_CAJA);
        CajeroResumen cajero = esAdministrador ? f.valor(CLAVE_CAJERO) : null;
        return new VentaFiltro(f.desde(CLAVE_FECHAS), f.hasta(CLAVE_FECHAS),
                cliente == null ? null : cliente.id(),
                cajero == null ? null : cajero.id(),
                null, null,
                caja == null ? null : caja.id(),
                medio == null ? null : medio.id(),
                numeroBuscado(f.textoONulo()));
    }

    /**
     * Número de venta escrito en la búsqueda: "128", "000128", "N.º 128" o "#128" → 128.
     * Vacío → {@code null} (sin filtro); texto sin dígitos o demasiado largo →
     * {@link #SIN_COINCIDENCIA}.
     */
    static Long numeroBuscado(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String digitos = texto.replaceAll("\\D", "");
        if (digitos.isEmpty() || digitos.length() > 18) {
            return SIN_COINCIDENCIA;
        }
        return Long.parseLong(digitos);
    }

    /** Sin orden elegido, lo más reciente primero. */
    static Pageable conOrdenPorDefecto(Pageable p) {
        return p.getSort().isSorted() ? p
                : PageRequest.of(p.getPageNumber(), p.getPageSize(),
                        Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
    }

    /** "000128". */
    static String textoNumero(Long id) {
        return id == null ? "—" : LogicaTicket.numero(id);
    }

    /** Nombre del cliente o "Cliente ocasional". */
    static String textoCliente(String cliente) {
        return cliente == null || cliente.isBlank() ? LogicaTicket.CLIENTE_OCASIONAL : cliente.trim();
    }

    /** ¿El cliente de la fila es ocasional? (se muestra atenuado). */
    static boolean esOcasional(String cliente) {
        return cliente == null || cliente.isBlank();
    }

    /** "Yape + Efectivo" o "—" si la venta no tiene pagos. */
    static String textoMedios(String medios) {
        return medios == null || medios.isBlank() ? "—" : medios.trim();
    }

    /** La columna y el filtro "Cajero" solo los ve el ADMINISTRADOR. */
    static boolean muestraCajero(boolean esAdministrador) {
        return esAdministrador;
    }

    /** Títulos de las columnas visibles, en orden. */
    static List<String> columnas(boolean esAdministrador) {
        List<String> c = new ArrayList<>(List.of(COL_NUMERO, COL_FECHA, COL_CLIENTE));
        if (muestraCajero(esAdministrador)) {
            c.add(COL_CAJERO);
        }
        c.addAll(List.of(COL_CAJA, COL_MEDIOS, COL_TOTAL));
        return c;
    }

    /** Subtítulo de la página según el rol. */
    static String subtitulo(boolean esAdministrador) {
        return esAdministrador ? "Ventas registradas en todas las cajas" : "Tus ventas registradas";
    }

    /** Texto del estado vacío según el rol. */
    static String textoVacio(boolean esAdministrador) {
        return esAdministrador
                ? "No hay ventas con estos filtros. Prueba con otro rango de fechas."
                : "Aún no registras ventas con estos filtros. Prueba con otro rango de fechas.";
    }

    /** Contador con el total del filtro: "12 ventas · S/ 540.20" ("1 venta · S/ 8.50"). */
    static String textoTotales(ResumenHistorialResponse r) {
        long n = r.cantidad();
        return n + (n == 1 ? " venta" : " ventas") + " · " + com.domina.erp.ui.infra.Formato.moneda(r.total());
    }
}
