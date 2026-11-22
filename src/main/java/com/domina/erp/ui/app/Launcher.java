package com.domina.erp.ui.app;

import javafx.application.Application;

/**
 * Punto de entrada de la aplicación de escritorio.
 *
 * <p>No extiende {@link Application} a propósito: si la clase principal lo
 * hiciera y JavaFX estuviera en el classpath (no como módulo), Java mostraría
 * "JavaFX runtime components are missing" al ejecutar el jar.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        System.setProperty("javafx.preloader", SplashPreloader.class.getName());
        Application.launch(DominaFxApp.class, args);
    }
}
