package com.domina.erp.ui.infra;

import javafx.application.Platform;

/** Utilidades para ejecutar código en el hilo de UI de JavaFX. */
public final class Hilos {

    private Hilos() {
    }

    /**
     * Ejecuta en el hilo de UI: al instante si ya se está en él, o lo encola.
     * Si el toolkit de JavaFX no está iniciado (pruebas unitarias), lo ejecuta
     * directamente.
     */
    public static void enUi(Runnable accion) {
        if (Platform.isFxApplicationThread()) {
            accion.run();
            return;
        }
        try {
            Platform.runLater(accion);
        } catch (IllegalStateException toolkitNoIniciado) {
            accion.run();
        }
    }
}
