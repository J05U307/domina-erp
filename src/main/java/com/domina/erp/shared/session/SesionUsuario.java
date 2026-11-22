package com.domina.erp.shared.session;

import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.exception.NoAutorizadoException;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class SesionUsuario {

    private static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";

    private volatile UsuarioSesionResponse usuario;

    public boolean haySesion() {
        return usuario != null;
    }

    public UsuarioSesionResponse getUsuario() {
        return usuario;
    }

    public void iniciar(UsuarioSesionResponse usuario) {
        this.usuario = usuario;
    }

    public void cerrar() {
        this.usuario = null;
    }

    public void requerirSesion() {
        if (!haySesion()) {
            throw NoAutorizadoException.sinSesion();
        }
    }

    public void requerirRol(String... roles) {
        requerirSesion();
        if (roles == null || roles.length == 0) {
            return;
        }
        if (esAdministrador()) {
            return;
        }
        String rolActual = usuario.rol();
        boolean autorizado = Arrays.stream(roles)
                .anyMatch(rol -> rol.equals(rolActual));
        if (!autorizado) {
            throw NoAutorizadoException.sinPermiso(roles);
        }
    }

    public boolean tieneRol(String... roles) {
        if (!haySesion()) {
            return false;
        }
        if (esAdministrador()) {
            return true;
        }
        if (roles == null || roles.length == 0) {
            return true;
        }
        String rolActual = usuario.rol();
        return Arrays.stream(roles)
                .anyMatch(rol -> rol.equals(rolActual));
    }

    private boolean esAdministrador() {
        return haySesion() && ROL_ADMINISTRADOR.equals(usuario.rol());
    }
}
