package com.domina.erp.demo;

import com.domina.erp.DominaErpApplication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.Map;

/**
 * Arranque sin interfaz para {@code --datos-demo}: levanta Spring sin JavaFX (no se abre ninguna
 * ventana), el {@link EjecutorDatosDemo} carga los datos, se cierra el contexto y se devuelve el
 * código de salida (0 = cargado, 2 = falta el administrador, 3 = ya hay datos, 1 = error).
 */
public final class ArranqueDatosDemo {

    private static final Logger log = LoggerFactory.getLogger(ArranqueDatosDemo.class);

    private ArranqueDatosDemo() {
    }

    public static int ejecutar(String[] args) {
        try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(DominaErpApplication.class)
                .web(WebApplicationType.NONE)
                .headless(true)
                .bannerMode(Banner.Mode.OFF)
                // Menos ruido: solo los mensajes del cargador (se puede subir con --logging.level...).
                .properties(Map.of(
                        "logging.level.com.domina.erp", "WARN",
                        "logging.level.com.domina.erp.demo", "INFO",
                        "logging.level.org.springframework", "WARN",
                        "logging.level.org.hibernate", "WARN",
                        "logging.level.com.zaxxer", "WARN",
                        "logging.level.org.flywaydb", "WARN"))
                .run(args)) {
            return ctx.getBean(EjecutorDatosDemo.class).codigoSalida();
        } catch (Throwable ex) {
            log.error("No se pudieron cargar los datos de demostración: {}", causa(ex), ex);
            return 1;
        }
    }

    private static String causa(Throwable ex) {
        Throwable t = ex;
        while (t != null) {
            String msg = t.getMessage();
            if (msg != null && (msg.contains("already in use") || msg.contains("locked by another process"))) {
                return "la base de datos está en uso. Cierra Domina ERP y vuelve a intentarlo.";
            }
            t = t.getCause();
        }
        Throwable raiz = ex;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        return raiz.getClass().getSimpleName() + (raiz.getMessage() == null ? "" : ": " + raiz.getMessage());
    }
}
