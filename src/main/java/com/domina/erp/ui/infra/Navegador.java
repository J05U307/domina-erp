package com.domina.erp.ui.infra;

import com.domina.erp.ui.app.RaizApp;
import javafx.scene.Node;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/** Cambia el contenido principal de la ventana. Se completa en la Fase 2. */
@Component
@Lazy
public class Navegador {

    private final RaizApp raiz;

    public Navegador(@Lazy RaizApp raiz) {
        this.raiz = raiz;
    }

    public void mostrar(Node contenido) {
        raiz.mostrarContenido(contenido);
    }
}
