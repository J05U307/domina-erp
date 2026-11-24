package com.domina.erp.ui.app;

import com.domina.erp.instalacion.controller.InstalacionController;
import com.domina.erp.ui.galeria.GaleriaComponentes;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Tareas;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Decide qué se muestra al abrir la ventana:
 * <ul>
 *   <li>{@code --galeria}: la Galería de componentes (con sesión simulada en memoria; no
 *       necesita usuarios en la BD).</li>
 *   <li>Sin ningún administrador activo (primer arranque): "Configuración inicial".</li>
 *   <li>En cualquier otro caso: el login.</li>
 * </ul>
 * La consulta a la BD corre en segundo plano ({@link Tareas}); si falla se muestra el login.
 */
@Component
@Lazy
public class ArranqueUi {

    private static final Logger log = LoggerFactory.getLogger(ArranqueUi.class);

    private final ApplicationContext ctx;

    public ArranqueUi(ApplicationContext ctx) {
        this.ctx = ctx;
    }

    void mostrarPrimeraPantalla(RaizApp raiz, boolean galeria) {
        if (galeria) {
            raiz.mostrarContenido(ctx.getBean(GaleriaComponentes.class).vista());
            return;
        }
        Navegador navegador = ctx.getBean(Navegador.class);
        InstalacionController instalacion = ctx.getBean(InstalacionController.class);
        Tareas.ejecutar(instalacion::requiereConfiguracionInicial,
                requiere -> {
                    if (Boolean.TRUE.equals(requiere)) {
                        log.info("No hay administrador activo: se muestra la configuración inicial");
                        navegador.mostrarConfiguracionInicial();
                    } else {
                        navegador.mostrarLogin();
                    }
                },
                error -> {
                    log.error("No se pudo comprobar la configuración inicial; se muestra el login", error);
                    navegador.mostrarLogin();
                });
    }
}
