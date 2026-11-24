package com.domina.erp.ui.app;

import com.domina.erp.DominaErpApplication;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Tema;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;

/**
 * Aplicación JavaFX: arranca Spring en {@link #init()} (fuera del hilo de UI),
 * construye la escena en {@link #start(Stage)} y cierra Spring en {@link #stop()}.
 */
public class DominaFxApp extends Application {

    private static final Logger log = LoggerFactory.getLogger(DominaFxApp.class);

    private ConfigurableApplicationContext ctx;
    private Throwable errorArranque;

    @Override
    public void init() {
        try {
            String[] args = getParameters().getRaw().toArray(String[]::new);
            ctx = new SpringApplicationBuilder(DominaErpApplication.class)
                    .web(WebApplicationType.NONE)
                    .headless(false)
                    .run(args);
            ContextoSpring.establecer(ctx);
        } catch (Throwable ex) {
            log.error("No se pudo iniciar Spring", ex);
            errorArranque = ex;
        }
    }

    @Override
    public void start(Stage ventana) {
        Tema.cargarFuentes();
        if (errorArranque != null) {
            mostrarErrorArranque(errorArranque);
            Platform.exit();
            return;
        }
        List<String> args = getParameters().getRaw();
        RaizApp raiz = ctx.getBean(RaizApp.class);
        raiz.iniciar(ventana, args.contains("--galeria"));
    }

    @Override
    public void stop() {
        Tareas.apagar();
        if (ctx != null) {
            ctx.close();
        }
        Platform.exit();
    }

    static String mensajeArranque(Throwable ex) {
        Throwable t = ex;
        while (t != null) {
            String msg = t.getMessage();
            if (msg != null && (msg.contains("already in use") || msg.contains("Database may be already in use")
                    || msg.contains("locked by another process"))) {
                return "No se pudo iniciar: la base de datos está en uso por otra ventana de Domina ERP.\n"
                        + "Cierra la otra ventana e inténtalo de nuevo.";
            }
            t = t.getCause();
        }
        Throwable raiz = ex;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        return "No se pudo iniciar Domina ERP.\n\n" + raiz.getClass().getSimpleName()
                + (raiz.getMessage() == null ? "" : ": " + raiz.getMessage());
    }

    private void mostrarErrorArranque(Throwable ex) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Domina ERP");
        alerta.setHeaderText("Error al iniciar");
        alerta.setContentText(mensajeArranque(ex));
        alerta.showAndWait();
    }
}
