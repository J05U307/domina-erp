package com.domina.erp.ui.comun.menu;

import com.domina.erp.seguridad.Roles;

import java.util.List;

public enum PaginaMenu {

    // Ventas
    POS_VENTAS("Ventas", "Punto de Venta", Roles.CAJERO, Roles.ADMINISTRADOR),
    HISTORIAL_VENTAS("Ventas", "Historial de Ventas", Roles.ADMINISTRADOR, Roles.CAJERO),

    // Caja
    CAJA_APERTURA("Caja", "Apertura y Cierre", Roles.ADMINISTRADOR, Roles.CAJERO),
    CAJA_MOVIMIENTOS("Caja", "Movimientos de Caja", Roles.CAJERO, Roles.ADMINISTRADOR),

    // Catálogo
    CATEGORIAS("Catálogo", "Categorías", Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN),
    PRODUCTOS("Catálogo", "Productos y Variantes", Roles.ADMINISTRADOR, Roles.CAJERO),
    RECETAS("Catálogo", "Recetas", Roles.ADMINISTRADOR),

    // Inventario
    INSUMOS("Inventario", "Insumos", Roles.ADMINISTRADOR, Roles.COMPRAS, Roles.ALMACEN),
    UNIDADES("Inventario", "Unidades de Medida", Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN),
    MOVIMIENTOS("Inventario", "Movimientos", Roles.ADMINISTRADOR, Roles.ALMACEN),
    MERMAS_AJUSTES("Inventario", "Mermas y Ajustes", Roles.ADMINISTRADOR, Roles.ALMACEN),

    // Compras
    PROVEEDORES("Compras", "Proveedores", Roles.ADMINISTRADOR, Roles.COMPRAS),
    COMPRAS("Compras", "Registrar Compra", Roles.ADMINISTRADOR, Roles.COMPRAS),

    // Clientes
    CLIENTES("Clientes", "Clientes", Roles.ADMINISTRADOR, Roles.CAJERO),

    // Reportes
    REPORTE_VENTAS("Reportes", "Reporte de Ventas", Roles.ADMINISTRADOR),
    REPORTE_INVENTARIO("Reportes", "Reporte de Inventario", Roles.ADMINISTRADOR),

    // Seguridad
    USUARIOS("Seguridad", "Usuarios", Roles.ADMINISTRADOR),
    ROLES("Seguridad", "Roles", Roles.ADMINISTRADOR),

    // Configuración
    MEDIOS_PAGO("Configuración", "Medios de Pago", Roles.ADMINISTRADOR, Roles.CAJERO);

    private final String modulo;
    private final String titulo;
    private final List<String> roles;

    PaginaMenu(String modulo, String titulo, String... roles) {
        this.modulo = modulo;
        this.titulo = titulo;
        this.roles = List.of(roles);
    }

    public String modulo() {
        return modulo;
    }

    public String titulo() {
        return titulo;
    }

    public List<String> roles() {
        return roles;
    }

    public boolean visiblePara(String rol) {
        return roles.contains(rol);
    }
}
