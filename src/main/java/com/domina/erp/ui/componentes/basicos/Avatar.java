package com.domina.erp.ui.componentes.basicos;

import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/**
 * Círculo con las iniciales de una persona. El color se elige de forma
 * estable a partir del nombre (6 combinaciones de tokens suaves).
 *
 * <pre>{@code
 * Avatar.de("Ana María", "Pérez Soto");             // "AP"
 * Avatar.de("Ana", "Pérez").tamano(Tamano.LG);
 * }</pre>
 */
public final class Avatar extends StackPane {

    public static final int COLORES = 6;
    private final Label iniciales;

    private Avatar(String nombres, String apellidos) {
        iniciales = new Label(iniciales(nombres, apellidos));
        iniciales.getStyleClass().add("dm-avatar__texto");
        getChildren().add(iniciales);
        getStyleClass().addAll("dm-avatar", "dm-avatar--md",
                "dm-avatar--c" + indiceColor((nombres == null ? "" : nombres) + " " + (apellidos == null ? "" : apellidos)));
        setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
    }

    public static Avatar de(String nombres, String apellidos) {
        return new Avatar(nombres, apellidos);
    }

    public Avatar tamano(Tamano tamano) {
        getStyleClass().removeAll("dm-avatar--sm", "dm-avatar--md", "dm-avatar--lg");
        getStyleClass().add("dm-avatar--" + tamano.name().toLowerCase());
        return this;
    }

    /** Primera letra de nombres + primera de apellidos, en mayúsculas. */
    public static String iniciales(String nombres, String apellidos) {
        String a = primeraLetra(nombres);
        String b = primeraLetra(apellidos);
        String r = (a + b).toUpperCase();
        return r.isEmpty() ? "?" : r;
    }

    /** Índice de color estable (0..5) derivado del nombre completo. */
    public static int indiceColor(String nombreCompleto) {
        String n = nombreCompleto == null ? "" : nombreCompleto.trim().toLowerCase();
        return Math.floorMod(n.hashCode(), COLORES);
    }

    private static String primeraLetra(String texto) {
        if (texto == null) {
            return "";
        }
        String t = texto.trim();
        return t.isEmpty() ? "" : t.substring(0, 1);
    }
}
