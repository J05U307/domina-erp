package com.domina.erp.ui.app;

import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Decide qué se muestra al abrir la ventana: la pantalla inicial (login) o
 * la Galería de componentes ({@code --galeria}).
 */
@Component
@Lazy
public class ArranqueUi {

    private final ApplicationContext ctx;

    public ArranqueUi(ApplicationContext ctx) {
        this.ctx = ctx;
    }

    void mostrarPrimeraPantalla(RaizApp raiz, boolean galeria) {
        raiz.mostrarContenido(ctx.getBean(PruebaHumo.class).vista());
    }
}
