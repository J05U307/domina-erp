package com.domina.erp.ui.infra;

import com.domina.erp.shared.exception.NegocioException;
import javafx.concurrent.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Ejecuta llamadas a Controllers en segundo plano para no congelar la UI
 * (reemplaza a {@code SwingWorker}). {@code alTerminar} y {@code alFallar}
 * se ejecutan siempre en el hilo de UI.
 *
 * <pre>{@code
 * Tareas.ejecutar(() -> ctrl.listar(), lista -> tabla.setItems(lista));
 * Tareas.ejecutar(() -> ctrl.crear(req), r -> Toasts.exito("Guardado"), formulario::mostrarErrores);
 * }</pre>
 */
public final class Tareas {

    private static final Logger log = LoggerFactory.getLogger(Tareas.class);
    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static volatile ExecutorService ejecutor = crearEjecutor();

    private Tareas() {
    }

    public static <T> Tarea<T> ejecutar(Callable<T> trabajo, Consumer<T> alTerminar) {
        return ejecutar(trabajo, alTerminar, Errores::mostrar);
    }

    public static Tarea<Void> ejecutar(Runnable trabajo, Runnable alTerminar) {
        return ejecutar(() -> {
            trabajo.run();
            return null;
        }, r -> alTerminar.run(), Errores::mostrar);
    }

    public static <T> Tarea<T> ejecutar(Callable<T> trabajo, Consumer<T> alTerminar, Consumer<Throwable> alFallar) {
        Tarea<T> tarea = new Tarea<>();
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return trabajo.call();
            }
        };
        task.setOnSucceeded(e -> {
            tarea.terminar();
            if (!tarea.cancelada() && alTerminar != null) {
                alTerminar.accept(task.getValue());
            }
        });
        task.setOnFailed(e -> {
            tarea.terminar();
            Throwable error = desenvolver(task.getException());
            if (!(error instanceof NegocioException)) {
                log.error("Error inesperado en tarea de fondo", error);
            }
            if (!tarea.cancelada() && alFallar != null) {
                alFallar.accept(error);
            }
        });
        // NUNCA interrumpir el hilo (cancel(false)): si el trabajo está leyendo o
        // escribiendo en la BD, la interrupción cierra el FileChannel de H2
        // (ClosedByInterruptException) y TODA consulta posterior falla con
        // "MVStoreException: Reading from file … failed" hasta reiniciar la app.
        // Al cancelar basta con descartar el resultado (no se llama alTerminar
        // ni alFallar), y el trabajo en curso termina solo.
        tarea.alCancelar(() -> task.cancel(false));
        ejecutor().execute(task);
        return tarea;
    }

    /**
     * Quita las envolturas técnicas ({@code CompletionException},
     * {@code ExecutionException}, reflexión) hasta llegar a la excepción
     * original, normalmente una {@link NegocioException}.
     */
    public static Throwable desenvolver(Throwable error) {
        Throwable actual = error;
        int guardia = 0;
        while (actual != null && guardia++ < 20) {
            boolean envoltura = actual instanceof CompletionException
                    || actual instanceof ExecutionException
                    || actual instanceof InvocationTargetException
                    || actual instanceof UndeclaredThrowableException;
            if (!envoltura || actual.getCause() == null) {
                break;
            }
            actual = actual.getCause();
        }
        Throwable negocio = actual;
        int g = 0;
        while (negocio != null && g++ < 20) {
            if (negocio instanceof NegocioException) {
                return negocio;
            }
            negocio = negocio.getCause();
        }
        return actual;
    }

    /**
     * Detiene los hilos de fondo. Se llama al cerrar la aplicación. Sin
     * {@code shutdownNow()}: interrumpir un hilo que escribe en la BD cierra el
     * archivo de H2 a medias. Los hilos son daemon, no impiden salir.
     */
    public static synchronized void apagar() {
        ejecutor.shutdown();
    }

    private static synchronized ExecutorService ejecutor() {
        if (ejecutor.isShutdown()) {
            ejecutor = crearEjecutor();
        }
        return ejecutor;
    }

    private static ExecutorService crearEjecutor() {
        ThreadFactory fabrica = r -> {
            Thread hilo = new Thread(r, "domina-tarea-" + CONTADOR.incrementAndGet());
            hilo.setDaemon(true);
            return hilo;
        };
        return Executors.newFixedThreadPool(4, fabrica);
    }
}
