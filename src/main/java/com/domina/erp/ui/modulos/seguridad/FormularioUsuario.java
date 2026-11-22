package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.seguridad.controller.UsuarioController;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.seguridad.dto.UsuarioUpdateRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Modal de usuario (SEG-03 crear, SEG-04 editar). Al editar, el usuario se muestra
 * bloqueado y no hay contraseña (se cambia con "Cambiar contraseña"). Claves de campo =
 * componentes de {@code UsuarioCreateRequest}/{@code UsuarioUpdateRequest}.
 */
final class FormularioUsuario {

    private FormularioUsuario() {
    }

    /** Roles que se ofrecen: los activos y, al editar, el rol actual aunque esté inactivo. */
    static List<RolResponse> rolesOfrecidos(List<RolResponse> todos, UsuarioResponse existente) {
        List<RolResponse> r = new ArrayList<>();
        for (RolResponse x : todos) {
            boolean actual = existente != null && existente.rol() != null && x.id().equals(existente.rol().id());
            if (x.estado() == Estado.ACTIVO || actual) {
                r.add(x);
            }
        }
        return r;
    }

    /** Crear ({@code x == null}), editar o ver (rol de solo lectura). */
    static void abrir(UsuarioController usuarios, List<RolResponse> todosLosRoles, UsuarioResponse x,
                      boolean escribe, Consumer<UsuarioResponse> alGuardar) {
        List<RolResponse> ofrecidos = rolesOfrecidos(todosLosRoles, x);
        ComboBuscable<RolResponse> combo = new ComboBuscable<RolResponse>()
                .texto(RolResponse::nombre).items(ofrecidos).placeholder("Elige un rol");
        CampoFormulario<RolResponse> rol = CampoFormulario.combo("idRol", "Rol", combo).obligatorio();
        if (x != null && x.rol() != null) {
            ofrecidos.stream().filter(r -> r.id().equals(x.rol().id())).findFirst().ifPresent(rol::setValor);
        }
        CampoFormulario<String> nombres = CampoFormulario.texto("nombres", "Nombres").obligatorio().max(100)
                .valor(x, UsuarioResponse::nombres);
        CampoFormulario<String> apellidos = CampoFormulario.texto("apellidos", "Apellidos").obligatorio().max(100)
                .valor(x, UsuarioResponse::apellidos);
        CampoFormulario<String> username = CampoFormulario.texto("username", "Usuario").obligatorio().max(60)
                .valor(x, UsuarioResponse::username);

        ModalFormulario<Object, UsuarioResponse> m = ModalFormulario.<Object, UsuarioResponse>nuevo(
                x == null ? "Nuevo usuario" : escribe ? "Editar usuario" : "Usuario");
        m.columnas(2);
        if (x == null) {
            m.campo(nombres, apellidos, username,
                    CampoFormulario.password("password", "Contraseña").obligatorio().ayuda("Mínimo 6 caracteres."),
                    rol.anchoCompleto())
             .construir(v -> new UsuarioCreateRequest(v.idDe("idRol", RolResponse::id), v.texto("nombres"),
                     v.texto("apellidos"), v.texto("username"), (String) v.get("password"))) // sin recortar
             .guardar(q -> usuarios.crear((UsuarioCreateRequest) q))
             .guardarYCrearOtro(true, "Guardar y crear otro");
        } else {
            m.campo(nombres, apellidos, username.deshabilitado(), rol)
             .construir(v -> new UsuarioUpdateRequest(v.idDe("idRol", RolResponse::id), v.texto("nombres"),
                     v.texto("apellidos")))
             .guardar(q -> usuarios.actualizar(x.id(), (UsuarioUpdateRequest) q));
        }
        m.soloLectura(!escribe)
         .exito(r -> "Usuario guardado: " + r.username())
         .alGuardar(alGuardar)
         .abrir();
    }
}
