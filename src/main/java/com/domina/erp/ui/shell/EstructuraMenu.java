package com.domina.erp.ui.shell;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lógica pura del menú por rol (doc 11 §1): qué páginas y qué grupos ve cada
 * rol. Sin JavaFX, para poder probarla.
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
    }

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
