package com.domina.erp.ui.plantillas;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class CancelablesTest {

    @Test
    void lasCancelacionesPermanentesSeLlamanCadaVez() {
        Cancelables c = new Cancelables();
        AtomicInteger veces = new AtomicInteger();
        c.siempre(veces::incrementAndGet);
        c.cancelarTodo();
        c.cancelarTodo();
        assertThat(veces).hasValue(2);
    }

    @Test
    void tareaNulaSeIgnora() {
        Cancelables c = new Cancelables();
        assertThat(c.<String>tarea(null)).isNull();
        assertThat(c.tareasPendientes()).isZero();
        c.cancelarTodo();
    }
}
