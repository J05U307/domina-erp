package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;

/**
 * Acciones de página alineadas a la derecha. No agrega los botones que el
 * rol de la sesión no puede usar.
 *
 * <pre>{@code
 * acciones.agregar(Boton.primario("Nuevo", Iconos.MAS), Roles.ADMINISTRADOR);
 * }</pre>
 */
public final class BarraAcciones extends HBox {

    public BarraAcciones() {
        super(Tokens.ESPACIO_SM);
        setAlignment(Pos.CENTER_RIGHT);
        getStyleClass().add("dm-barra-acciones");
    }

    /** Agrega el botón solo si la sesión tiene alguno de los roles (sin roles: siempre). */
    public BarraAcciones agregar(Boton boton, String... rolesRequeridos) {
        if (Permisos.permite(rolesRequeridos)) {
            getChildren().add(boton);
        }
        return this;
    }

    public BarraAcciones agregarNodo(Node nodo) {
        getChildren().add(nodo);
        return this;
    }
}
