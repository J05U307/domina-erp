package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Tono;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Fábrica de {@link Toast}. Se puede llamar desde cualquier hilo; el toast
 * aparece cuando termina el turno actual, por lo que se puede encadenar:
 * <pre>{@code
 * Toasts.exito("Producto eliminado").accion("Deshacer", () -> restaurar());
 * }</pre>
 * Máximo {@value #MAXIMO} a la vez (sale el más viejo). Sin aplicación
 * iniciada (pruebas) solo registra en el log.
 */
public final class Toasts {

    public static final int MAXIMO = 4;

    private static final Logger log = LoggerFactory.getLogger(Toasts.class);
    private static final List<Toast> ACTIVOS = new ArrayList<>();

    private Toasts() {
    }

    public static Toast exito(String mensaje) {
        return crear(Tono.EXITO, mensaje);
    }

    public static Toast error(String mensaje) {
        return crear(Tono.PELIGRO, mensaje);
    }

    public static Toast info(String mensaje) {
        return crear(Tono.INFO, mensaje);
    }

    public static Toast advertencia(String mensaje) {
        return crear(Tono.ADVERTENCIA, mensaje);
    }

    private static Toast crear(Tono tono, String mensaje) {
        Toast toast = new Toast(tono, mensaje);
        Runnable mostrar = () -> {
            RaizApp app = RaizApp.actual();
            if (app == null) {
                log.info("Toast ({}): {}", tono, mensaje);
                return;
            }
            while (ACTIVOS.size() >= MAXIMO) {
                ACTIVOS.get(0).cerrar();
            }
            ACTIVOS.add(toast);
            toast.mostrar(app);
        };
        try {
            Platform.runLater(mostrar);
        } catch (IllegalStateException toolkitNoIniciado) {
            log.info("Toast ({}): {}", tono, mensaje);
        }
        return toast;
    }

    static void olvidar(Toast toast) {
        ACTIVOS.remove(toast);
    }
}
