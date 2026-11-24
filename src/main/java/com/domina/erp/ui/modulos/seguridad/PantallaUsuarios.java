package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.controller.RolController;
import com.domina.erp.seguridad.controller.UsuarioController;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.dto.UsuarioFiltro;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.ConfigColeccion;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.ModalCambiarPassword;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Usuarios del sistema (doc 12 · 09-4 tarea 3.5; HU SEG-03 a SEG-06 y SEG-10).
 * Lista paginada y filtrada en el servidor; crear/editar en {@link FormularioUsuario};
 * cambiar contraseña de otro usuario con {@link ModalCambiarPassword}. Solo ADMINISTRADOR.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.USUARIOS)
public class PantallaUsuarios extends PantallaLista<UsuarioResponse> {

    private final UsuarioController usuarios;
    private final RolController roles;
    private final SesionUsuario sesion;

    public PantallaUsuarios(UsuarioController usuarios, RolController roles, SesionUsuario sesion) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.sesion = sesion;
    }

    /** Traduce los filtros de la barra al filtro del backend. */
    static UsuarioFiltro aFiltro(Filtros f) {
        return new UsuarioFiltro(f.textoONulo(), f.valor(ConfigColeccion.CLAVE_ESTADO));
    }

    static String nombreCompleto(UsuarioResponse u) {
        return (u.nombres() + " " + u.apellidos()).trim();
    }

    @Override
    protected void configurar(ConfigLista<UsuarioResponse> c) {
        c.pagina(PaginaMenu.USUARIOS).icono(Iconos.USUARIO)
         .escritura(Roles.ADMINISTRADOR)
         .origenServidor((f, p) -> usuarios.listar(aFiltro(f), p))
         .placeholderBusqueda("Buscar por nombre o usuario")
         .filtroEstado(UsuarioResponse::estado)
         .columnas(t -> t
             .avatar("Usuario", PantallaUsuarios::nombreCompleto, u -> "@" + u.username()).principal()
             .personalizada("Rol", u -> u.rol() == null ? null : Badge.de(u.rol().nombre(), Tono.INFO))
                 .prioridad(2)
             .estado("Estado", UsuarioResponse::estado))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .acciones(
             AccionFila.<UsuarioResponse>nueva("Cambiar contraseña", Iconos.LLAVE)
                 .requiereEscritura()
                 .ejecutar(u -> ModalCambiarPassword.abrirParaOtro(usuarios, u.id(), u.username())),
             AccionFila.cambiarEstadoPorId(UsuarioResponse::estado, UsuarioResponse::id, usuarios::cambiarEstado)
                 .nombrando(PantallaUsuarios::nombreCompleto).visibleSi(u -> !esUsuarioActual(u)))
         .nuevo("Nuevo usuario", () -> abrirFormulario(null))
         .vacio("Aún no hay usuarios", "Crea el primero para dar acceso al sistema.")
         .sustantivo("usuario", "usuarios").id(UsuarioResponse::id);
    }

    private boolean esUsuarioActual(UsuarioResponse u) {
        return sesion.getUsuario() != null && u.id().equals(sesion.getUsuario().id());
    }

    /** Carga los roles en segundo plano y abre el formulario (crear si {@code x == null}). */
    private void abrirFormulario(UsuarioResponse x) {
        Tareas.ejecutar(roles::listar, todos -> FormularioUsuario.abrir(usuarios, todos, x, puedeEscribir(),
                u -> recargarYResaltar(u.id())));
    }
}
