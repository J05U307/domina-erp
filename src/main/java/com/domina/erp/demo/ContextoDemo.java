package com.domina.erp.demo;

import com.domina.erp.seguridad.dto.UsuarioSesionResponse;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Estado compartido por los escenarios de una carga: semilla fija ({@code Random(42)}, datos
 * reproducibles), "hoy", ids de lo creado o encontrado (por clave) y contadores para el resumen.
 */
final class ContextoDemo {

    /** Producto vendible con su peso de popularidad y los ids de sus variantes. */
    record ProductoVendible(String nombre, int peso, List<Long> variantes) {
    }

    final Random azar = new Random(42);
    final ZoneId zona = ZoneId.systemDefault();
    final ZonedDateTime ahora = ZonedDateTime.now(zona);
    final LocalDate hoy = ahora.toLocalDate();
    final int diasVentas;
    final int diasCompras;
    final boolean forzar;

    UsuarioSesionResponse admin;
    /** username → sesión del usuario demo (creado o ya existente). */
    final Map<String, UsuarioSesionResponse> usuarios = new LinkedHashMap<>();
    /** usernames demo que ya existían: no se cambió su contraseña. */
    final List<String> usuariosPreexistentes = new ArrayList<>();

    final Map<String, Long> unidades = new LinkedHashMap<>();
    final Map<String, Long> categorias = new LinkedHashMap<>();
    final Map<String, Long> insumos = new LinkedHashMap<>();
    final Map<String, Long> proveedores = new LinkedHashMap<>();
    final List<ProductoVendible> vendibles = new ArrayList<>();
    final List<Long> clientes = new ArrayList<>();
    Long cajaPrincipal;
    Long cajaBarra;
    Long efectivo;
    Long yape;
    Long plin;
    Long tarjeta;

    /** Lo creado en esta ejecución (no lo que ya existía), en orden de aparición. */
    final Map<String, Integer> creados = new LinkedHashMap<>();
    final List<String> avisos = new ArrayList<>();

    ContextoDemo(int diasVentas, int diasCompras, boolean forzar) {
        this.diasVentas = Math.max(1, diasVentas);
        // Las compras iniciales (una por proveedor, en días seguidos) terminan antes de la primera venta.
        this.diasCompras = Math.max(diasCompras, this.diasVentas + DatosCafeteria.PROVEEDORES.size());
        this.forzar = forzar;
    }

    void sumar(String que, int cantidad) {
        creados.merge(que, cantidad, Integer::sum);
    }

    UsuarioSesionResponse usuario(String username) {
        return usuarios.getOrDefault(username, admin);
    }

    LocalDate primerDiaVentas() {
        return hoy.minusDays(diasVentas - 1L);
    }

    LocalDate primerDiaCompras() {
        return hoy.minusDays(diasCompras);
    }

    /** Límite de lo que se registra hoy: nada "en el futuro" respecto de la hora real. */
    OffsetDateTime limiteHoy() {
        return ahora.minusMinutes(5).toOffsetDateTime();
    }

    OffsetDateTime momento(LocalDate dia, int hora, int minuto) {
        return dia.atTime(LocalTime.of(hora, minuto)).atZone(zona).toOffsetDateTime();
    }

    boolean esHoy(LocalDate dia) {
        return dia.equals(hoy);
    }
}
