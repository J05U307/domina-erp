package com.domina.erp.ui.infra;

import com.domina.erp.ui.tema.Tema;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.util.Optional;

/**
 * Preferencias del usuario en esta computadora (tema, animaciones, ventana,
 * sidebar, usuario recordado). Usa {@link java.util.prefs.Preferences}, que
 * funciona igual en Windows (registro) y Linux (archivos en el home).
 *
 * <pre>{@code
 * Preferencias p = Preferencias.get();
 * p.setTema(Tema.Modo.OSCURO);
 * boolean reducir = p.isReducirAnimaciones();
 * }</pre>
 */
public final class Preferencias {

    static final String TEMA = "tema";
    static final String REDUCIR_ANIMACIONES = "reducirAnimaciones";
    static final String RECORDAR_USUARIO = "recordarUsuario";
    static final String ULTIMO_USUARIO = "ultimoUsuario";
    static final String VENTANA_X = "ventana.x";
    static final String VENTANA_Y = "ventana.y";
    static final String VENTANA_ANCHO = "ventana.ancho";
    static final String VENTANA_ALTO = "ventana.alto";
    static final String VENTANA_MAXIMIZADA = "ventana.maximizada";
    static final String SIDEBAR_COLAPSADO = "sidebarColapsado";

    public static final double ANCHO_INICIAL = 1280;
    public static final double ALTO_INICIAL = 800;

    private static volatile Preferencias instancia;

    private final java.util.prefs.Preferences nodo;
    private final BooleanProperty reducirAnimaciones;

    public Preferencias(java.util.prefs.Preferences nodo) {
        this.nodo = nodo;
        this.reducirAnimaciones = new SimpleBooleanProperty(nodo.getBoolean(REDUCIR_ANIMACIONES, false));
        this.reducirAnimaciones.addListener((o, a, b) -> {
            nodo.putBoolean(REDUCIR_ANIMACIONES, b);
            guardar();
        });
    }

    public static Preferencias get() {
        if (instancia == null) {
            synchronized (Preferencias.class) {
                if (instancia == null) {
                    instancia = new Preferencias(
                            java.util.prefs.Preferences.userNodeForPackage(Preferencias.class));
                }
            }
        }
        return instancia;
    }

    public Tema.Modo getTema() {
        try {
            return Tema.Modo.valueOf(nodo.get(TEMA, Tema.Modo.CLARO.name()));
        } catch (IllegalArgumentException ex) {
            return Tema.Modo.CLARO;
        }
    }

    public void setTema(Tema.Modo modo) {
        nodo.put(TEMA, modo.name());
        guardar();
    }

    public boolean isReducirAnimaciones() {
        return reducirAnimaciones.get();
    }

    public void setReducirAnimaciones(boolean valor) {
        reducirAnimaciones.set(valor);
    }

    public BooleanProperty reducirAnimacionesProperty() {
        return reducirAnimaciones;
    }

    public boolean isRecordarUsuario() {
        return nodo.getBoolean(RECORDAR_USUARIO, false);
    }

    public Optional<String> getUltimoUsuario() {
        String valor = nodo.get(ULTIMO_USUARIO, null);
        return valor == null || valor.isBlank() ? Optional.empty() : Optional.of(valor);
    }

    /** Guarda o borra el usuario recordado según {@code recordar}. */
    public void recordarUsuario(boolean recordar, String username) {
        nodo.putBoolean(RECORDAR_USUARIO, recordar);
        if (recordar && username != null) {
            nodo.put(ULTIMO_USUARIO, username);
        } else {
            nodo.remove(ULTIMO_USUARIO);
        }
        guardar();
    }

    public EstadoVentana getVentana() {
        return new EstadoVentana(
                nodo.getDouble(VENTANA_X, Double.NaN),
                nodo.getDouble(VENTANA_Y, Double.NaN),
                nodo.getDouble(VENTANA_ANCHO, ANCHO_INICIAL),
                nodo.getDouble(VENTANA_ALTO, ALTO_INICIAL),
                nodo.getBoolean(VENTANA_MAXIMIZADA, false));
    }

    public void setVentana(EstadoVentana v) {
        nodo.putDouble(VENTANA_X, v.x());
        nodo.putDouble(VENTANA_Y, v.y());
        nodo.putDouble(VENTANA_ANCHO, v.ancho());
        nodo.putDouble(VENTANA_ALTO, v.alto());
        nodo.putBoolean(VENTANA_MAXIMIZADA, v.maximizada());
        guardar();
    }

    public boolean isSidebarColapsado() {
        return nodo.getBoolean(SIDEBAR_COLAPSADO, false);
    }

    public void setSidebarColapsado(boolean valor) {
        nodo.putBoolean(SIDEBAR_COLAPSADO, valor);
        guardar();
    }

    private void guardar() {
        try {
            nodo.flush();
        } catch (Exception ignorado) {
            // Si el sistema no permite guardar, se sigue con los valores en memoria.
        }
    }

    /** Posición y tamaño de la ventana principal. {@code x}/{@code y} son NaN si nunca se guardó. */
    public record EstadoVentana(double x, double y, double ancho, double alto, boolean maximizada) {
        public boolean tienePosicion() {
            return !Double.isNaN(x) && !Double.isNaN(y);
        }
    }
}
