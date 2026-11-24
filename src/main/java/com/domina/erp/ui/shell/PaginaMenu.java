package com.domina.erp.ui.shell;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.tema.Iconos;
import org.kordamp.ikonli.Ikon;

import java.util.List;

/**
 * Páginas del shell JavaFX (doc 12 · 09-3 tarea 2.1). Con ícono y
 * palabras clave para la paleta de comandos.
 *
 * <p>El módulo {@link #GENERAL} no se dibuja como grupo: Inicio va suelto
 * arriba del sidebar. El ADMINISTRADOR es superusuario y ve todo
 * (igual que {@code SesionUsuario.tieneRol}).</p>
 */
public enum PaginaMenu {

    INICIO("General", "Inicio", Iconos.INICIO, List.of("dashboard", "resumen", "home"),
            Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN),

    // Ventas
    POS_VENTAS("Ventas", "Punto de Venta", Iconos.POS, List.of("vender", "pos", "pedido", "cobrar"),
            Roles.CAJERO, Roles.ADMINISTRADOR),
    HISTORIAL_VENTAS("Ventas", "Historial de Ventas", Iconos.HISTORIAL, List.of("ventas", "tickets", "boletas", "historial"),
            Roles.ADMINISTRADOR, Roles.CAJERO),

    // Caja
    CAJA_APERTURA("Caja", "Apertura y Cierre", Iconos.CAJA, List.of("abrir caja", "cerrar caja", "arqueo"),
            Roles.ADMINISTRADOR, Roles.CAJERO),
    CAJA_MOVIMIENTOS("Caja", "Movimientos de Caja", Iconos.MOVIMIENTOS_CAJA, List.of("ingresos", "egresos", "gastos"),
            Roles.CAJERO, Roles.ADMINISTRADOR),

    // Catálogo
    CATEGORIAS("Catálogo", "Categorías", Iconos.CATEGORIA, List.of("familias", "grupos"),
            Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN),
    PRODUCTOS("Catálogo", "Productos y Variantes", Iconos.PRODUCTO, List.of("bebidas", "precios", "variantes", "carta"),
            Roles.ADMINISTRADOR, Roles.CAJERO),
    RECETAS("Catálogo", "Recetas", Iconos.RECETA, List.of("ingredientes", "preparación", "costo"),
            Roles.ADMINISTRADOR),

    // Inventario
    INSUMOS("Inventario", "Insumos", Iconos.INSUMO, List.of("stock", "materia prima", "existencias"),
            Roles.ADMINISTRADOR, Roles.COMPRAS, Roles.ALMACEN),
    UNIDADES("Inventario", "Unidades de Medida", Iconos.UNIDAD, List.of("medidas", "kg", "litros", "gramos"),
            Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN),
    MOVIMIENTOS("Inventario", "Movimientos", Iconos.KARDEX, List.of("kardex", "entradas", "salidas"),
            Roles.ADMINISTRADOR, Roles.ALMACEN),
    MERMAS_AJUSTES("Inventario", "Mermas y Ajustes", Iconos.MERMA, List.of("pérdidas", "ajuste", "merma"),
            Roles.ADMINISTRADOR, Roles.ALMACEN),

    // Compras
    PROVEEDORES("Compras", "Proveedores", Iconos.PROVEEDOR, List.of("ruc", "distribuidores"),
            Roles.ADMINISTRADOR, Roles.COMPRAS),
    COMPRAS("Compras", "Compras", Iconos.COMPRA, List.of("orden", "factura", "abastecer"),
            Roles.ADMINISTRADOR, Roles.COMPRAS),

    // Clientes
    CLIENTES("Clientes", "Clientes", Iconos.CLIENTE, List.of("dni", "consumidores"),
            Roles.ADMINISTRADOR, Roles.CAJERO),

    // Reportes
    REPORTE_VENTAS("Reportes", "Reporte de Ventas", Iconos.REPORTE, List.of("estadísticas", "ingresos", "ventas"),
            Roles.ADMINISTRADOR),
    REPORTE_INVENTARIO("Reportes", "Reporte de Inventario", Iconos.REPORTE_INVENTARIO, List.of("valorizado", "stock"),
            Roles.ADMINISTRADOR, Roles.ALMACEN),
    REPORTE_COMPRAS("Reportes", "Reporte de Compras", Iconos.REPORTE_COMPRAS,
            List.of("proveedores", "gastos", "abastecimiento", "compras"),
            Roles.ADMINISTRADOR, Roles.COMPRAS),

    // Seguridad
    USUARIOS("Seguridad", "Usuarios", Iconos.USUARIO, List.of("cuentas", "contraseñas", "personal"),
            Roles.ADMINISTRADOR),
    ROLES("Seguridad", "Roles", Iconos.ROL, List.of("permisos", "perfiles"),
            Roles.ADMINISTRADOR),

    // Configuración
    MEDIOS_PAGO("Configuración", "Medios de Pago", Iconos.MEDIO_PAGO, List.of("yape", "plin", "tarjeta", "efectivo"),
            Roles.ADMINISTRADOR, Roles.CAJERO),
    CAJAS("Configuración", "Cajas", Iconos.CAJA, List.of("puntos de venta", "terminales"),
            Roles.ADMINISTRADOR);

    /** Módulo que no se dibuja como grupo en el sidebar. */
    public static final String GENERAL = "General";

    private final String modulo;
    private final String titulo;
    private final Ikon icono;
    private final List<String> palabrasClave;
    private final List<String> roles;

    PaginaMenu(String modulo, String titulo, Ikon icono, List<String> palabrasClave, String... roles) {
        this.modulo = modulo;
        this.titulo = titulo;
        this.icono = icono;
        this.palabrasClave = palabrasClave;
        this.roles = List.of(roles);
    }

    public String modulo() {
        return modulo;
    }

    public String titulo() {
        return titulo;
    }

    public Ikon icono() {
        return icono;
    }

    public List<String> palabrasClave() {
        return palabrasClave;
    }

    public List<String> roles() {
        return roles;
    }

    /** El ADMINISTRADOR es superusuario y ve todas las páginas. */
    public boolean visiblePara(String rol) {
        return Roles.ADMINISTRADOR.equals(rol) || roles.contains(rol);
    }
}
