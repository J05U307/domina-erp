package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.ui.componentes.tabla.FiltroTexto;
import com.domina.erp.ui.infra.Comando;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Filtrado y ordenamiento de comandos de la paleta (sin JavaFX, probable
 * con JUnit). Una búsqueda coincide si todas sus palabras aparecen en el
 * título, el subtítulo o las palabras clave ({@link FiltroTexto}).
 *
 * <p>Orden por relevancia (menor = primero): cada palabra puntúa 1 si inicia
 * una palabra del título, 2 si está dentro del título, 3 si inicia una
 * palabra clave, 4 en otro caso; el puntaje del comando es el peor de sus
 * palabras. Los empates conservan el orden original (estable).</p>
 */
public final class LogicaPaleta {

    private LogicaPaleta() {
    }

    /** Comandos que coinciden con la búsqueda, los más relevantes primero. */
    public static List<Comando> filtrar(List<Comando> comandos, String busqueda) {
        if (busqueda == null || busqueda.isBlank()) {
            return List.copyOf(comandos);
        }
        String[] palabras = FiltroTexto.normalizar(busqueda).split("\\s+");
        record Puntuado(Comando comando, int puntaje) {
        }
        List<Puntuado> encontrados = new ArrayList<>();
        for (Comando c : comandos) {
            if (FiltroTexto.coincide(busqueda, textoDe(c))) {
                encontrados.add(new Puntuado(c, puntaje(c, palabras)));
            }
        }
        // List.sort es estable: los empates conservan el orden de entrada.
        encontrados.sort(Comparator.comparingInt(Puntuado::puntaje));
        return encontrados.stream().map(Puntuado::comando).toList();
    }

    /** Nuevo índice de selección tras mover {@code delta} (cíclico). */
    public static int mover(int actual, int delta, int total) {
        if (total <= 0) {
            return -1;
        }
        return Math.floorMod(actual + delta, total);
    }

    private static String textoDe(Comando c) {
        return c.titulo() + " " + (c.subtitulo() == null ? "" : c.subtitulo()) + " " + String.join(" ", c.palabrasClave());
    }

    private static int puntaje(Comando c, String[] palabras) {
        String titulo = FiltroTexto.normalizar(c.titulo());
        int peor = 0;
        for (String p : palabras) {
            if (p.isEmpty()) {
                continue;
            }
            int s;
            if (iniciaPalabra(titulo, p)) {
                s = 1;
            } else if (titulo.contains(p)) {
                s = 2;
            } else if (c.palabrasClave().stream().anyMatch(k -> iniciaPalabra(FiltroTexto.normalizar(k), p))) {
                s = 3;
            } else {
                s = 4;
            }
            peor = Math.max(peor, s);
        }
        return peor;
    }

    private static boolean iniciaPalabra(String texto, String prefijo) {
        int i = texto.indexOf(prefijo);
        while (i >= 0) {
            if (i == 0 || !Character.isLetterOrDigit(texto.charAt(i - 1))) {
                return true;
            }
            i = texto.indexOf(prefijo, i + 1);
        }
        return false;
    }
}
