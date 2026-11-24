package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.shell.PaginaMenu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Qué puede hacer cada uno de los cuatro roles fijos, para mostrarlo en el panel de Roles.
 * Combina {@link PaginaMenu#visiblePara} (qué páginas ve) con las acciones de cada página,
 * escritas a partir de doc 7 §27.2 y de los {@code requerirRol} reales de los Services.
 *
 * <p>Clase pura (sin JavaFX ni Spring) para poder probarla. Si cambia un permiso en un
 * Service o en {@code PaginaMenu}, hay que ajustar aquí; {@code PermisosRolTest} lo vigila.</p>
 */
public final class PermisosRol {

    /** Orden de los módulos en el panel ("General" es Inicio). */
    public static final List<String> MODULOS = List.of("General", "Ventas", "Caja", "Catálogo",
            "Inventario", "Compras", "Clientes", "Reportes", "Seguridad", "Configuración");

    public enum Nivel {
        GESTION("Gestión"), CONSULTA("Solo lectura");

        private final String texto;

        Nivel(String texto) {
            this.texto = texto;
        }

        public String texto() {
            return texto;
        }
    }

    /** Lo que un rol puede hacer en una página. */
    public record Permiso(PaginaMenu pagina, Nivel nivel, List<String> acciones) {
    }

    private record Regla(Nivel nivel, List<String> acciones) {
    }

    private static final Map<String, Map<PaginaMenu, Regla>> REGLAS = Map.of(
            Roles.CAJERO, cajero(),
            Roles.ALMACEN, almacen(),
            Roles.COMPRAS, compras());

    private PermisosRol() {
    }

    private static Regla g(String... acciones) {
        return new Regla(Nivel.GESTION, List.of(acciones));
    }

    private static Regla c(String... acciones) {
        return new Regla(Nivel.CONSULTA, List.of(acciones));
    }

    private static Map<PaginaMenu, Regla> cajero() {
        Map<PaginaMenu, Regla> m = new LinkedHashMap<>();
        m.put(PaginaMenu.INICIO, c("Resumen de sus ventas del día"));
        m.put(PaginaMenu.POS_VENTAS, g("Registrar ventas y cobrar"));
        m.put(PaginaMenu.HISTORIAL_VENTAS, c("Solo sus propias ventas", "Ver sus tickets y guardarlos en PDF"));
        m.put(PaginaMenu.CAJA_APERTURA, g("Abrir y cerrar caja"));
        m.put(PaginaMenu.CAJA_MOVIMIENTOS, g("Registrar ingresos y egresos", "Consultar los movimientos de caja"));
        m.put(PaginaMenu.CATEGORIAS, c("Solo consulta"));
        m.put(PaginaMenu.PRODUCTOS, c("Solo consulta"));
        m.put(PaginaMenu.UNIDADES, c("Solo consulta"));
        m.put(PaginaMenu.CLIENTES, g("Registrar y editar clientes", "Activar o desactivar clientes"));
        m.put(PaginaMenu.MEDIOS_PAGO, c("Solo consulta, para cobrar"));
        return m;
    }

    private static Map<PaginaMenu, Regla> almacen() {
        Map<PaginaMenu, Regla> m = new LinkedHashMap<>();
        m.put(PaginaMenu.INICIO, c("Resumen y alertas de stock"));
        m.put(PaginaMenu.CATEGORIAS, c("Solo consulta"));
        m.put(PaginaMenu.UNIDADES, c("Solo consulta"));
        m.put(PaginaMenu.INSUMOS, c("Solo consulta del catálogo y su stock"));
        m.put(PaginaMenu.MOVIMIENTOS, g("Consultar el kardex de cada insumo"));
        m.put(PaginaMenu.MERMAS_AJUSTES, g("Registrar mermas", "Registrar ajustes de inventario"));
        m.put(PaginaMenu.REPORTE_INVENTARIO, c("Solo el reporte de inventario"));
        return m;
    }

    private static Map<PaginaMenu, Regla> compras() {
        Map<PaginaMenu, Regla> m = new LinkedHashMap<>();
        m.put(PaginaMenu.INICIO, c("Resumen de compras"));
        m.put(PaginaMenu.CATEGORIAS, c("Solo consulta"));
        m.put(PaginaMenu.UNIDADES, c("Solo consulta"));
        m.put(PaginaMenu.INSUMOS, c("Solo consulta del catálogo y su stock"));
        m.put(PaginaMenu.PROVEEDORES, g("Registrar y editar proveedores", "Activar o desactivar proveedores"));
        m.put(PaginaMenu.COMPRAS, g("Crear y editar compras", "Confirmar compras (suma stock)",
                "Eliminar borradores", "Adjuntar comprobantes"));
        m.put(PaginaMenu.REPORTE_COMPRAS, c("Solo el reporte de compras"));
        return m;
    }

    /** El ADMINISTRADOR es superusuario: ve y hace todo. */
    public static boolean accesoTotal(String rol) {
        return Roles.ADMINISTRADOR.equals(rol);
    }

    /** Páginas que el rol ve, en el orden del menú, con su nivel y acciones. */
    public static List<Permiso> permisos(String rol) {
        List<Permiso> r = new ArrayList<>();
        for (PaginaMenu p : PaginaMenu.values()) {
            if (!p.visiblePara(rol)) {
                continue;
            }
            Regla regla = accesoTotal(rol)
                    ? new Regla(Nivel.GESTION, List.of("Consulta y gestión completas"))
                    : REGLAS.getOrDefault(rol, Map.of()).getOrDefault(p, c("Solo consulta"));
            r.add(new Permiso(p, regla.nivel(), regla.acciones()));
        }
        return r;
    }

    /** Páginas que el rol no ve. */
    public static List<PaginaMenu> sinAcceso(String rol) {
        List<PaginaMenu> r = new ArrayList<>();
        for (PaginaMenu p : PaginaMenu.values()) {
            if (!p.visiblePara(rol)) {
                r.add(p);
            }
        }
        return r;
    }

    /** Permisos agrupados por módulo, en el orden de {@link #MODULOS}. */
    public static Map<String, List<Permiso>> porModulo(String rol) {
        return agrupar(permisos(rol));
    }

    /** Páginas sin acceso agrupadas por módulo. */
    public static Map<String, List<PaginaMenu>> sinAccesoPorModulo(String rol) {
        Map<String, List<PaginaMenu>> r = new LinkedHashMap<>();
        for (String modulo : MODULOS) {
            List<PaginaMenu> l = sinAcceso(rol).stream().filter(p -> p.modulo().equals(modulo)).toList();
            if (!l.isEmpty()) {
                r.put(modulo, l);
            }
        }
        return r;
    }

    private static Map<String, List<Permiso>> agrupar(List<Permiso> permisos) {
        Map<String, List<Permiso>> r = new LinkedHashMap<>();
        for (String modulo : MODULOS) {
            List<Permiso> l = permisos.stream().filter(p -> p.pagina().modulo().equals(modulo)).toList();
            if (!l.isEmpty()) {
                r.put(modulo, l);
            }
        }
        return r;
    }
}
