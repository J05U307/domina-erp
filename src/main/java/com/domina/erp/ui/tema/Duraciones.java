package com.domina.erp.ui.tema;

import com.domina.erp.ui.infra.Preferencias;
import javafx.util.Duration;

/**
 * Duraciones de animación centralizadas (doc 12 · 03 §2). Si el usuario
 * activa "Reducir animaciones", todas devuelven {@link Duration#ZERO}.
 */
public final class Duraciones {

    private static volatile java.util.function.BooleanSupplier reducir =
            () -> Preferencias.get().isReducirAnimaciones();

    private Duraciones() {
    }

    public static Duration rapida() {
        return ms(120);
    }

    public static Duration normal() {
        return ms(200);
    }

    public static Duration lenta() {
        return ms(300);
    }

    public static Duration conteo() {
        return ms(600);
    }

    public static Duration de(double milisegundos) {
        return ms(milisegundos);
    }

    public static boolean reducidas() {
        return reducir.getAsBoolean();
    }

    /** Solo para pruebas: reemplaza la fuente de la preferencia. */
    static void usarFuente(java.util.function.BooleanSupplier fuente) {
        reducir = fuente;
    }

    private static Duration ms(double valor) {
        return reducidas() ? Duration.ZERO : Duration.millis(valor);
    }
}
