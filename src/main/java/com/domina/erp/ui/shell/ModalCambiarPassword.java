package com.domina.erp.ui.shell;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.controller.UsuarioController;
import com.domina.erp.seguridad.dto.CambioPasswordRequest;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.overlays.Toasts;

import java.util.Objects;

/**
 * Modal "Cambiar contraseña" del usuario en sesión (doc 12 · 09-3 tarea 2.6,
 * HU SEG-10): contraseña nueva + confirmación. Localmente solo se valida que
 * coincidan; la longitud la valida el backend ({@code CambioPasswordRequest})
 * y su error se muestra en el campo "Contraseña nueva".
 *
 * <p>PENDIENTE DE BACKEND (doc 08): {@code UsuarioService.cambiarPassword}
 * exige ADMINISTRADOR, así que un usuario de otro rol no puede cambiar su
 * propia contraseña. Por eso {@link #disponiblePara(String)} solo es
 * {@code true} para el ADMINISTRADOR y el menú oculta la opción al resto.</p>
 */
public final class ModalCambiarPassword {

    static final String NO_COINCIDEN = "Las contraseñas no coinciden";

    private ModalCambiarPassword() {
    }

    /** Si el rol puede cambiar su propia contraseña con el backend actual. */
    public static boolean disponiblePara(String rol) {
        return Roles.ADMINISTRADOR.equals(rol);
    }

    /** {@code null} si coinciden; si no, el mensaje de error de "Confirmar". */
    static String validarConfirmacion(String nueva, String confirmacion) {
        if (confirmacion == null || confirmacion.isEmpty()) {
            return null; // lo cubre "obligatorio"
        }
        return Objects.equals(nueva, confirmacion) ? null : NO_COINCIDEN;
    }

    /** Abre el modal para el usuario {@code idUsuario} (el de la sesión). */
    public static void abrir(UsuarioController usuarioController, Long idUsuario) {
        abrir(usuarioController, idUsuario, "Se usará la próxima vez que inicies sesión.");
    }

    /** Abre el modal para la cuenta de OTRO usuario (administración de usuarios, SEG-10). */
    public static void abrirParaOtro(UsuarioController usuarioController, Long idUsuario, String username) {
        abrir(usuarioController, idUsuario, "Para @" + username + ". La usará en su próximo inicio de sesión.");
    }

    private static void abrir(UsuarioController usuarioController, Long idUsuario, String subtitulo) {
        CampoFormulario<String> nueva = CampoFormulario.password("nueva", "Contraseña nueva")
                .obligatorio()
                .ayuda("Mínimo 6 caracteres.");
        CampoFormulario<String> confirmar = CampoFormulario.password("confirmar", "Confirmar contraseña")
                .obligatorio();
        confirmar.validar(v -> validarConfirmacion(nueva.getValor(), v));

        ModalFormulario.<CambioPasswordRequest, Boolean>nuevo("Cambiar contraseña")
                .subtitulo(subtitulo)
                .campo(nueva, confirmar)
                .columnas(1)
                .alias("passwordNueva", "nueva")
                .textoGuardar("Cambiar contraseña")
                .construir(v -> new CambioPasswordRequest((String) v.get("nueva"))) // sin recortar espacios
                .guardar(req -> {
                    usuarioController.cambiarPassword(idUsuario, req);
                    return Boolean.TRUE;
                })
                .alGuardar(r -> Toasts.exito("Contraseña actualizada"))
                .abrir();
    }
}
