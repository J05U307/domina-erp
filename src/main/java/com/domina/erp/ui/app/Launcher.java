package com.domina.erp.ui.app;

import com.domina.erp.demo.ArranqueDatosDemo;
import com.domina.erp.demo.ModoDemo;
import javafx.application.Application;

/**
 * Punto de entrada de la aplicación de escritorio.
 *
 * <p>No extiende {@link Application} a propósito: si la clase principal lo
 * hiciera y JavaFX estuviera en el classpath (no como módulo), Java mostraría
 * "JavaFX runtime components are missing" al ejecutar el jar.
 *
 * <p>Con {@code --datos-demo} no se inicia JavaFX: se cargan los datos de demostración
 * ({@link ArranqueDatosDemo}) y el proceso termina sin abrir ninguna ventana.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        if (ModoDemo.solicitado(args)) {
            System.exit(ArranqueDatosDemo.ejecutar(args));
            return;
        }
        System.setProperty("javafx.preloader", SplashPreloader.class.getName());
        Application.launch(DominaFxApp.class, args);
    }
}
