package com.domina.erp.ui.infra;

import com.domina.erp.shared.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

import static org.assertj.core.api.Assertions.assertThat;

class TareasTest {

    @Test
    void desenvuelveHastaLaNegocioException() {
        ReglaNegocioException original = new ReglaNegocioException("STOCK_INSUFICIENTE", "Sin stock");
        Throwable envuelta = new CompletionException(new ExecutionException(original));
        assertThat(Tareas.desenvolver(envuelta)).isSameAs(original);
    }

    @Test
    void encuentraNegocioExceptionComoCausaDeRuntime() {
        ReglaNegocioException original = new ReglaNegocioException("X", "Regla");
        Throwable envuelta = new InvocationTargetException(new RuntimeException("capa", original));
        assertThat(Tareas.desenvolver(envuelta)).isSameAs(original);
    }

    @Test
    void sinEnvolturasDevuelveLaMisma() {
        IllegalStateException ex = new IllegalStateException("x");
        assertThat(Tareas.desenvolver(ex)).isSameAs(ex);
    }

    @Test
    void envolturaSinCausaSeDevuelveTalCual() {
        CompletionException ex = new CompletionException("sin causa", null);
        assertThat(Tareas.desenvolver(ex)).isSameAs(ex);
    }
}
