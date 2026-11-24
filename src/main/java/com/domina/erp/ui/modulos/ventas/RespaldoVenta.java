package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.modulos.ventas.pos.LineaCarrito;
import com.domina.erp.ui.modulos.ventas.pos.VariantePos;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Respaldo local de la venta en curso (decisión 1, opción B): el carrito y el
 * cliente elegido, tal como se guardan en {@code venta-en-curso.json} de esta
 * PC (ver {@link ArchivoVentaEnCurso}). No va a la BD: al cobrar se registra la
 * venta y el respaldo se borra.
 *
 * <pre>{@code
 * String json = RespaldoVenta.de(carrito.lineas(), cliente).aJson();
 * RespaldoVenta.deJson(json).ifPresent(r -> carrito.lineas().setAll(r.lineasCarrito()));
 * }</pre>
 *
 * <p>Los precios guardados son solo de referencia: antes de cobrar el POS
 * consulta los vigentes ({@code cotizar}).</p>
 *
 * @param version   formato del archivo (hoy 1)
 * @param guardado  fecha y hora local en ISO ("2026-11-22T10:42:05"), para el aviso
 * @param cliente   cliente elegido o {@code null} (ocasional)
 * @param lineas    líneas del carrito en orden
 */
public record RespaldoVenta(int version, String guardado, Cliente cliente, List<Linea> lineas) {

    public static final int VERSION = 1;

    private static final JsonMapper JSON = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    /** Cliente del respaldo (lo justo para volver a mostrarlo en el combo). */
    public record Cliente(Long id, String nombre, TipoCliente tipoCliente, TipoDocumento tipoDocumento,
                          String numeroDocumento) {
    }

    /** Línea del respaldo: variante (con sus nombres y el último precio visto) y cantidad. */
    public record Linea(long idVariante, String producto, String variante, BigDecimal precio, int cantidad) {
    }

    public RespaldoVenta {
        lineas = lineas == null ? List.of() : List.copyOf(lineas);
    }

    public static RespaldoVenta de(List<LineaCarrito> carrito, ClienteResumenResponse cliente, String guardado) {
        List<Linea> lineas = new ArrayList<>(carrito.size());
        for (LineaCarrito l : carrito) {
            VariantePos v = l.variante();
            lineas.add(new Linea(v.id(), v.producto(), v.nombre(), v.precio(), l.cantidad()));
        }
        Cliente c = cliente == null || cliente.id() == null ? null
                : new Cliente(cliente.id(), cliente.nombreMostrado(), cliente.tipoCliente(), cliente.tipoDocumento(),
                        cliente.numeroDocumento());
        return new RespaldoVenta(VERSION, guardado, c, lineas);
    }

    /** ¿Hay algo que ofrecer? (al menos una línea válida). */
    public boolean vacio() {
        return lineasCarrito().isEmpty();
    }

    /** Líneas válidas como {@link LineaCarrito} (se descartan cantidades &lt; 1 o variantes repetidas). */
    public List<LineaCarrito> lineasCarrito() {
        List<LineaCarrito> r = new ArrayList<>(lineas.size());
        for (Linea l : lineas) {
            if (l == null || l.cantidad() < 1 || l.precio() == null
                    || r.stream().anyMatch(x -> x.variante().id() == l.idVariante())) {
                continue;
            }
            r.add(new LineaCarrito(new VariantePos(l.idVariante(), l.producto(), l.variante(), l.precio()),
                    l.cantidad()));
        }
        return r;
    }

    /** Cliente como opción del combo, o {@code null}. */
    public ClienteResumenResponse clienteCombo() {
        return cliente == null || cliente.id() == null ? null
                : new ClienteResumenResponse(cliente.id(), cliente.tipoCliente(), cliente.nombre(),
                        cliente.tipoDocumento(), cliente.numeroDocumento());
    }

    public String aJson() {
        return JSON.writerWithDefaultPrettyPrinter().writeValueAsString(this);
    }

    /** Lee un respaldo; vacío si el texto está en blanco, dañado o es de otra versión. */
    public static Optional<RespaldoVenta> deJson(String json) {
        if (json == null || json.isBlank()) {
            return Optional.empty();
        }
        try {
            RespaldoVenta r = JSON.readValue(json, RespaldoVenta.class);
            return r == null || r.version() != VERSION ? Optional.empty() : Optional.of(r);
        } catch (JacksonException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
