package com.domina.erp.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Ejecuta el cargador al terminar de arrancar Spring cuando se pasó {@code --datos-demo}
 * ({@code --forzar} opcional). El resultado queda en {@link #codigoSalida()} para que
 * {@link ArranqueDatosDemo} cierre el proceso con ese código.
 * {@code domina.demo.ejecutar-al-iniciar=false} lo desactiva (tests que llaman al cargador directo).
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class EjecutorDatosDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EjecutorDatosDemo.class);

    private final CargadorDatosDemo cargador;
    private final boolean ejecutar;
    private volatile int codigoSalida = 1;

    EjecutorDatosDemo(CargadorDatosDemo cargador,
                      @Value("${domina.demo.ejecutar-al-iniciar:true}") boolean ejecutar) {
        this.cargador = cargador;
        this.ejecutar = ejecutar;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!ejecutar) {
            codigoSalida = 0;
            return;
        }
        long inicio = System.nanoTime();
        ResultadoDemo resultado = cargador.cargar(args.containsOption(ModoDemo.FORZAR));
        codigoSalida = resultado.codigo().salida();
        if (resultado.cargado()) {
            log.info("{}{}", resultado.mensaje(), resultado.resumen());
            log.info("Terminado en {} s. Abre la aplicación normalmente (sin --datos-demo) para verlos.",
                    (System.nanoTime() - inicio) / 1_000_000_000L);
        } else {
            log.error(resultado.mensaje());
        }
    }

    int codigoSalida() {
        return codigoSalida;
    }
}
