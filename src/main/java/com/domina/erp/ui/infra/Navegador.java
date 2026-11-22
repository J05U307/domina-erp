package com.domina.erp.ui.infra;

import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.shell.PaginaMenu;
import javafx.scene.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Navegación de la app (doc 12 · 09-3 tarea 2.3).
 *
 * <p>CONTRATO de la Fase 2: las firmas públicas de abajo las usan Login,
 * Paleta e Inicio. La implementación completa la hace la tarea 2.3.</p>
 */
@Component
@Lazy
public class Navegador {

    private static final Logger log = LoggerFactory.getLogger(Navegador.class);

    private final RaizApp raiz;

    public Navegador(@Lazy RaizApp raiz) {
        this.raiz = raiz;
    }

    /** Reemplaza todo el contenido de la ventana (sin shell). */
    public void mostrar(Node contenido) {
        raiz.mostrarContenido(contenido);
    }

    /** Tras el login: crea el Shell del usuario en sesión y va a Inicio. */
    public void abrirShell() {
        log.warn("abrirShell() pendiente (tarea 2.3)");
    }

    /** Va a una página si el rol puede verla. */
    public void ir(PaginaMenu pagina) {
        ir(pagina, null);
    }

    /** Va a una página pasándole un parámetro (si implementa {@code ConParametro}). */
    public void ir(PaginaMenu pagina, Object parametro) {
        log.warn("ir({}) pendiente (tarea 2.3)", pagina);
    }

    /** Vuelve a la página anterior (Alt+←). */
    public void atras() {
    }

    /** Página visible ahora, o {@code null} si no hay shell. */
    public PaginaMenu paginaActual() {
        return null;
    }

    /** Pregunta si hay cambios sin guardar, cierra la sesión y vuelve al login. */
    public void cerrarSesion() {
        log.warn("cerrarSesion() pendiente (tarea 2.3)");
    }

    /** Muestra la pantalla de login (arranque y tras cerrar sesión). */
    public void mostrarLogin() {
        log.warn("mostrarLogin() pendiente (tarea 2.2)");
    }
}
