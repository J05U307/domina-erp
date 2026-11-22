package com.domina.erp.ui.tema;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import com.domina.erp.ui.infra.Preferencias;
import javafx.application.Application;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Tema visual: carga la fuente Inter, el tema base de AtlantaFX y las hojas
 * de estilo propias (tokens, base, componentes, utilidades). Cambiar de modo
 * claro/oscuro solo cambia el tema base y el archivo de tokens.
 *
 * <pre>{@code
 * Tema.cargarFuentes();
 * Tema.aplicar(escena, Preferencias.get().getTema());
 * Tema.alternar(); // claro <-> oscuro, guardado en Preferencias
 * }</pre>
 */
public final class Tema {

    public enum Modo { CLARO, OSCURO }

    private static final Logger log = LoggerFactory.getLogger(Tema.class);
    private static final String[] PESOS = {"Regular", "Medium", "SemiBold", "Bold"};
    private static final ObjectProperty<Modo> MODO = new SimpleObjectProperty<>(Modo.CLARO);
    private static final Set<Scene> ESCENAS = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean fuentesCargadas;

    static {
        MODO.addListener((obs, antes, ahora) -> {
            Application.setUserAgentStylesheet(temaBase(ahora));
            for (Scene escena : List.copyOf(ESCENAS)) {
                escena.getStylesheets().setAll(hojas(ahora));
            }
        });
    }

    private Tema() {
    }

    public static synchronized void cargarFuentes() {
        if (fuentesCargadas) {
            return;
        }
        for (String peso : PESOS) {
            String ruta = "/ui/fuentes/Inter-" + peso + ".ttf";
            try (InputStream in = Tema.class.getResourceAsStream(ruta)) {
                if (in == null || Font.loadFont(in, 14) == null) {
                    log.warn("No se pudo cargar la fuente {}", ruta);
                }
            } catch (Exception ex) {
                log.warn("No se pudo cargar la fuente {}", ruta, ex);
            }
        }
        fuentesCargadas = true;
    }

    /** Aplica el tema base y las hojas propias a la escena y la registra para futuros cambios de modo. */
    public static void aplicar(Scene escena, Modo modo) {
        ESCENAS.add(escena);
        MODO.set(modo);
        Application.setUserAgentStylesheet(temaBase(modo));
        escena.getStylesheets().setAll(hojas(modo));
    }

    /** Aplica el modo a una escena sin cambiar el modo global (splash, ventanas auxiliares). */
    public static void aplicarHojas(Scene escena, Modo modo) {
        Application.setUserAgentStylesheet(temaBase(modo));
        escena.getStylesheets().setAll(hojas(modo));
    }

    public static Modo modo() {
        return MODO.get();
    }

    public static ObjectProperty<Modo> modoProperty() {
        return MODO;
    }

    public static void establecer(Modo modo) {
        MODO.set(modo);
        Preferencias.get().setTema(modo);
    }

    /** Cambia claro ↔ oscuro y guarda la preferencia. */
    public static void alternar() {
        establecer(MODO.get() == Modo.CLARO ? Modo.OSCURO : Modo.CLARO);
    }

    public static List<String> hojas(Modo modo) {
        List<String> hojas = new ArrayList<>();
        hojas.add(recurso(modo == Modo.OSCURO ? "/ui/css/tokens-oscuro.css" : "/ui/css/tokens-claro.css"));
        hojas.add(recurso("/ui/css/base.css"));
        hojas.add(recurso("/ui/css/componentes.css"));
        hojas.add(recurso("/ui/css/utilidades.css"));
        return hojas;
    }

    public static List<Image> iconosVentana() {
        List<Image> iconos = new ArrayList<>();
        for (int tam : new int[]{16, 32, 64, 128, 256}) {
            InputStream in = Tema.class.getResourceAsStream("/ui/img/icono-" + tam + ".png");
            if (in != null) {
                iconos.add(new Image(in));
            }
        }
        return iconos;
    }

    private static String temaBase(Modo modo) {
        return modo == Modo.OSCURO
                ? new PrimerDark().getUserAgentStylesheet()
                : new PrimerLight().getUserAgentStylesheet();
    }

    private static String recurso(String ruta) {
        URL url = Objects.requireNonNull(Tema.class.getResource(ruta), "Falta el recurso " + ruta);
        return url.toExternalForm();
    }
}
