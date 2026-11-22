package com.domina.erp.ui.shell;

import com.domina.erp.seguridad.Roles;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.domina.erp.ui.shell.PaginaMenu.*;
import static org.junit.jupiter.api.Assertions.*;

/** Menú por rol contra doc 11 §3 (más Inicio para todos). */
class EstructuraMenuTest {

    @Test
    void administradorVeTodo() {
        assertEquals(List.of(PaginaMenu.values()), EstructuraMenu.visibles(Roles.ADMINISTRADOR));
    }

    @Test
    void cajero() {
        assertEquals(EnumSet.of(INICIO, POS_VENTAS, HISTORIAL_VENTAS, CAJA_APERTURA, CAJA_MOVIMIENTOS,
                        CATEGORIAS, PRODUCTOS, UNIDADES, CLIENTES, MEDIOS_PAGO),
                Set.copyOf(EstructuraMenu.visibles(Roles.CAJERO)));
    }

    @Test
    void compras() {
        assertEquals(EnumSet.of(INICIO, CATEGORIAS, INSUMOS, UNIDADES, PROVEEDORES, COMPRAS, REPORTE_COMPRAS),
                Set.copyOf(EstructuraMenu.visibles(Roles.COMPRAS)));
    }

    @Test
    void almacen() {
        assertEquals(EnumSet.of(INICIO, CATEGORIAS, INSUMOS, UNIDADES, MOVIMIENTOS, MERMAS_AJUSTES,
                        REPORTE_INVENTARIO),
                Set.copyOf(EstructuraMenu.visibles(Roles.ALMACEN)));
    }

    @Test
    void gruposSinGeneralEnOrdenYSinVacios() {
        List<String> modulos = EstructuraMenu.gruposPara(Roles.ALMACEN).stream()
                .map(EstructuraMenu.Grupo::modulo).toList();
        assertEquals(List.of("Catálogo", "Inventario", "Reportes"), modulos);
        assertEquals(List.of(INSUMOS, UNIDADES, MOVIMIENTOS, MERMAS_AJUSTES),
                EstructuraMenu.gruposPara(Roles.ALMACEN).get(1).paginas());
        assertEquals(List.of(REPORTE_INVENTARIO), EstructuraMenu.gruposPara(Roles.ALMACEN).get(2).paginas());
    }

    @Test
    void gruposDelAdministradorSiguenElEnum() {
        List<String> modulos = EstructuraMenu.gruposPara(Roles.ADMINISTRADOR).stream()
                .map(EstructuraMenu.Grupo::modulo).toList();
        assertEquals(List.of("Ventas", "Caja", "Catálogo", "Inventario", "Compras", "Clientes",
                "Reportes", "Seguridad", "Configuración"), modulos);
    }

    @Test
    void rolDesconocidoONuloNoVeNada() {
        assertTrue(EstructuraMenu.visibles("OTRO").isEmpty());
        assertTrue(EstructuraMenu.gruposPara(null).isEmpty());
    }

    @Test
    void migas() {
        assertEquals("Inicio", EstructuraMenu.migas(INICIO));
        assertEquals("Inventario › Insumos", EstructuraMenu.migas(INSUMOS));
        assertEquals("", EstructuraMenu.migas(null));
    }
}
