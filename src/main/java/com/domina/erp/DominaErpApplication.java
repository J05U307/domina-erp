package com.domina.erp;

import com.domina.erp.ui.app.Launcher;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Configuración de Spring. La aplicación de escritorio arranca con
 * {@link Launcher}; este {@code main} solo delega para que IntelliJ y
 * {@code spring-boot:run} funcionen con cualquiera de las dos clases.
 */
@SpringBootApplication
public class DominaErpApplication {

    public static void main(String[] args) {
        Launcher.main(args);
    }
}
