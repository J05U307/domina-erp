package com.domina.erp.ui.infra;

import org.kordamp.ikonli.Ikon;

import java.util.List;

/** Entrada de la paleta de comandos (doc 12 · 09-3 tarea 2.4). */
public record Comando(String titulo, String subtitulo, Ikon icono, List<String> palabrasClave, Runnable ejecutar) {

    public Comando {
        palabrasClave = palabrasClave == null ? List.of() : List.copyOf(palabrasClave);
    }
}
