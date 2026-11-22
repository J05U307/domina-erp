package com.domina.erp.ui.app;

import org.springframework.context.ApplicationContext;

/**
 * Acceso al contexto de Spring desde clases de UI que no son beans
 * (componentes creados con {@code new}). Usar con moderación: lo normal es
 * recibir dependencias por constructor.
 */
public final class ContextoSpring {

    private static volatile ApplicationContext contexto;

    private ContextoSpring() {
    }

    static void establecer(ApplicationContext ctx) {
        contexto = ctx;
    }

    public static boolean disponible() {
        return contexto != null;
    }

    public static <T> T bean(Class<T> tipo) {
        if (contexto == null) {
            throw new IllegalStateException("El contexto de Spring aún no está listo");
        }
        return contexto.getBean(tipo);
    }
}
