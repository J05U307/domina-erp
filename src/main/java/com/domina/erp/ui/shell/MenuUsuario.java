package com.domina.erp.ui.shell;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.ui.componentes.basicos.Avatar;
import com.domina.erp.ui.componentes.basicos.Switch;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.infra.Preferencias;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Menú de usuario de la topbar (doc 12 · 04 §7): {@code Avatar} + nombre +
 * rol + chevron. Al pulsar abre un popover ({@link ContextMenu}, así hereda
 * teclado y Esc) con nombre completo y usuario, "Cambiar contraseña",
 * {@code Switch} "Reducir animaciones" (ligado a {@link Preferencias}) y
 * "Cerrar sesión" en rojo.
 *
 * <p>{@code cambiarPassword} puede ser {@code null}: entonces la opción no
 * se muestra (ver {@link ModalCambiarPassword#disponiblePara(String)}).</p>
 */
public final class MenuUsuario extends Button {

    private final ContextMenu menu = new ContextMenu();

    public MenuUsuario(UsuarioSesionResponse usuario, Runnable cambiarPassword, Runnable cerrarSesion) {
        getStyleClass().add("dm-menu-usuario");
        setMnemonicParsing(false);

        Avatar avatar = Avatar.de(usuario.nombres(), usuario.apellidos()).tamano(Tamano.SM);
        Label nombre = new Label(primerNombre(usuario.nombres(), usuario.username()));
        nombre.getStyleClass().add("dm-menu-usuario__nombre");
        Label rol = new Label(rolLegible(usuario.rol()));
        rol.getStyleClass().add("dm-menu-usuario__rol");
        VBox textos = new VBox(0, nombre, rol);
        textos.setAlignment(Pos.CENTER_LEFT);
        HBox contenido = new HBox(Tokens.ESPACIO_SM, avatar, textos, Iconos.crear(Iconos.CHEVRON_ABAJO, Tokens.ICONO_SM));
        contenido.setAlignment(Pos.CENTER_LEFT);
        setGraphic(contenido);
        setAccessibleText("Menú de usuario");

        // Popover
        Label completo = new Label(nombreCompleto(usuario));
        completo.getStyleClass().add("dm-menu-usuario__completo");
        Label username = new Label("@" + usuario.username());
        username.getStyleClass().add("dm-menu-usuario__username");
        HBox cabecera = new HBox(Tokens.ESPACIO_MD,
                Avatar.de(usuario.nombres(), usuario.apellidos()).tamano(Tamano.MD),
                new VBox(2, completo, username));
        cabecera.setAlignment(Pos.CENTER_LEFT);
        cabecera.getStyleClass().add("dm-menu-usuario__cabecera");
        CustomMenuItem itemCabecera = new CustomMenuItem(cabecera, false);
        itemCabecera.getStyleClass().add("dm-menu-usuario__fijo");

        menu.getStyleClass().add("dm-menu-usuario__popover");
        menu.getItems().addAll(itemCabecera, new SeparatorMenuItem());

        if (cambiarPassword != null) {
            MenuItem cambiar = new MenuItem("Cambiar contraseña", Iconos.crear(Iconos.LLAVE, Tokens.ICONO_SM));
            cambiar.setOnAction(e -> cambiarPassword.run());
            menu.getItems().add(cambiar);
        }

        Switch reducir = Switch.de("Reducir animaciones");
        reducir.valorProperty().bindBidirectional(Preferencias.get().reducirAnimacionesProperty());
        // Sin onAction: el Switch alterna solo al soltar el mouse dentro de él.
        // El CustomMenuItem ya dispara su acción al hacer clic en el contenido;
        // alternar aquí también lo devolvería a su valor anterior.
        CustomMenuItem itemReducir = new CustomMenuItem(reducir, false);
        itemReducir.getStyleClass().add("dm-menu-usuario__switch");
        menu.getItems().add(itemReducir);

        MenuItem salir = new MenuItem("Cerrar sesión", Iconos.crear(Iconos.SALIR, Tokens.ICONO_SM));
        salir.getStyleClass().add("dm-menu-usuario__salir");
        salir.setOnAction(e -> cerrarSesion.run());
        menu.getItems().addAll(new SeparatorMenuItem(), salir);

        setOnAction(e -> alternar());
    }

    private void alternar() {
        if (menu.isShowing()) {
            menu.hide();
        } else {
            menu.show(this, Side.BOTTOM, 0, 6);
        }
    }

    /** "ADMINISTRADOR" → "Administrador", "ALMACEN" → "Almacén". */
    static String rolLegible(String rol) {
        if (rol == null || rol.isBlank()) {
            return "";
        }
        return switch (rol) {
            case Roles.ADMINISTRADOR -> "Administrador";
            case Roles.CAJERO -> "Cajero";
            case Roles.COMPRAS -> "Compras";
            case Roles.ALMACEN -> "Almacén";
            default -> rol.substring(0, 1).toUpperCase() + rol.substring(1).toLowerCase();
        };
    }

    /** Primer nombre para la topbar ("Ana María" → "Ana"); si no hay, el username. */
    static String primerNombre(String nombres, String username) {
        if (nombres == null || nombres.isBlank()) {
            return username == null ? "" : username;
        }
        return nombres.trim().split("\\s+")[0];
    }

    static String nombreCompleto(UsuarioSesionResponse u) {
        String n = ((u.nombres() == null ? "" : u.nombres().trim()) + " "
                + (u.apellidos() == null ? "" : u.apellidos().trim())).trim();
        return n.isEmpty() ? u.username() : n;
    }
}
