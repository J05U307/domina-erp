package com.domina.erp.ui.shell;

import com.domina.erp.ui.tema.Iconos;
import org.kordamp.ikonli.Ikon;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lógica pura del menú por rol (doc 11 §1): qué páginas y qué grupos ve cada
 * rol, y el ícono de cada módulo (sidebar colapsado y breadcrumb). Sin nodos
 * JavaFX, para poder probarla.
 *
 * <ul>
 *   <li>Un grupo (módulo) se muestra si el rol tiene al menos una página.</li>
 *   <li>Orden: el del enum {@link PaginaMenu}.</li>
 *   <li>El módulo {@link PaginaMenu#GENERAL} (Inicio) no forma grupo.</li>
 * </ul>
 */
public final class EstructuraMenu {

    /** Grupo del sidebar: módulo y sus páginas visibles. */
    public record Grupo(String modulo, List<PaginaMenu> paginas) {
        public Grupo {
            paginas = List.copyOf(paginas);
        }

        /** Ícono del módulo ({@link EstructuraMenu#iconoModulo(String)}). */
        public Ikon icono() {
            return iconoModulo(modulo);
        }

        /** Primera página visible del grupo (destino al pulsar el módulo). */
        public PaginaMenu primera() {
            return paginas.get(0);
        }
    }

    /** Ícono de cada módulo, en el orden del enum. */
    private static final Map<String, Ikon> ICONOS_MODULO = Map.ofEntries(
            Map.entry(PaginaMenu.GENERAL, Iconos.INICIO),
            Map.entry("Ventas", Iconos.MODULO_VENTAS),
            Map.entry("Caja", Iconos.MODULO_CAJA),
            Map.entry("Catálogo", Iconos.MODULO_CATALOGO),
            Map.entry("Inventario", Iconos.MODULO_INVENTARIO),
            Map.entry("Compras", Iconos.MODULO_COMPRAS),
            Map.entry("Clientes", Iconos.MODULO_CLIENTES),
            Map.entry("Reportes", Iconos.MODULO_REPORTES),
            Map.entry("Seguridad", Iconos.MODULO_SEGURIDAD),
            Map.entry("Configuración", Iconos.MODULO_CONFIGURACION));

    private EstructuraMenu() {
    }

    /** Páginas visibles para el rol, en orden del enum (incluye Inicio). */
    public static List<PaginaMenu> visibles(String rol) {
        List<PaginaMenu> r = new ArrayList<>();
        if (rol == null) {
            return r;
        }
        for (PaginaMenu p : PaginaMenu.values()) {
            if (p.visiblePara(rol)) {
                r.add(p);
            }
        }
        return r;
    }

    /** Grupos del sidebar para el rol (sin el módulo General). */
    public static List<Grupo> gruposPara(String rol) {
        Map<String, List<PaginaMenu>> porModulo = new LinkedHashMap<>();
        for (PaginaMenu p : visibles(rol)) {
            if (!PaginaMenu.GENERAL.equals(p.modulo())) {
                porModulo.computeIfAbsent(p.modulo(), k -> new ArrayList<>()).add(p);
            }
        }
        List<Grupo> grupos = new ArrayList<>();
        porModulo.forEach((m, ps) -> grupos.add(new Grupo(m, ps)));
        return grupos;
    }

    /**
     * Ícono del módulo; si no tiene uno propio (módulo nuevo sin registrar),
     * el de su primera página del enum.
     */
    public static Ikon iconoModulo(String modulo) {
        Ikon propio = modulo == null ? null : ICONOS_MODULO.get(modulo);
        if (propio != null) {
            return propio;
        }
        for (PaginaMenu p : PaginaMenu.values()) {
            if (p.modulo().equals(modulo)) {
                return p.icono();
            }
        }
        return Iconos.INICIO;
    }

    /** Grupo del rol que contiene la página, o {@code null} (Inicio o no visible). */
    public static Grupo grupoDe(String rol, PaginaMenu pagina) {
        if (pagina == null) {
            return null;
        }
        for (Grupo g : gruposPara(rol)) {
            if (g.paginas().contains(pagina)) {
                return g;
            }
        }
        return null;
    }

    /** Texto del breadcrumb: "Inventario › Insumos" (Inicio va solo). */
    public static String migas(PaginaMenu pagina) {
        if (pagina == null) {
            return "";
        }
        return PaginaMenu.GENERAL.equals(pagina.modulo())
                ? pagina.titulo()
                : pagina.modulo() + " › " + pagina.titulo();
    }
}
