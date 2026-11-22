package com.domina.erp.ui.infra;

import com.domina.erp.shared.session.SesionUsuario;
import org.springframework.stereotype.Component;

/**
 * Permisos de la UI a partir de {@link SesionUsuario}. El ADMINISTRADOR
 * siempre puede (es superusuario, igual que {@code SesionUsuario.tieneRol}).
 * Sin roles indicados basta con tener sesión. El Service siempre vuelve a
 * validar: esto solo decide qué se muestra.
 *
 * <pre>{@code
 * if (Permisos.permite(Roles.ALMACEN)) { ... }
 * }</pre>
 */
@Component
public class Permisos {

    private static volatile Permisos instancia;

    private final SesionUsuario sesion;

    public Permisos(SesionUsuario sesion) {
        this.sesion = sesion;
        instancia = this;
    }

    public boolean puede(String... roles) {
        return sesion.tieneRol(roles);
    }

    public SesionUsuario sesion() {
        return sesion;
    }

    /** Atajo estático. Si no hay contexto (pruebas sin Spring) permite todo. */
    public static boolean permite(String... roles) {
        Permisos p = instancia;
        return p == null || p.puede(roles);
    }

    public static Permisos actual() {
        return instancia;
    }
}
