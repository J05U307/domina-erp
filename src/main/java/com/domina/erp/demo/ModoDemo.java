package com.domina.erp.demo;

import java.util.Arrays;

/**
 * Opciones de línea de comandos del cargador de datos de demostración.
 * <ul>
 *   <li>{@code --datos-demo}: carga los datos y cierra la app sin abrir la interfaz.</li>
 *   <li>{@code --forzar}: si ya hay datos de negocio, agrega solo lo que falta (nunca borra).</li>
 * </ul>
 * Los beans del paquete solo existen con la propiedad {@value #PROPIEDAD} (Spring la crea a partir
 * de {@code --datos-demo}); el arranque normal no los carga.
 */
public final class ModoDemo {

    public static final String PROPIEDAD = "datos-demo";
    public static final String FORZAR = "forzar";

    private ModoDemo() {
    }

    /** true si los argumentos piden el cargador ({@code --datos-demo} o {@code --datos-demo=...}). */
    public static boolean solicitado(String[] args) {
        return args != null && Arrays.stream(args)
                .anyMatch(a -> a.equals("--" + PROPIEDAD) || a.startsWith("--" + PROPIEDAD + "="));
    }
}
