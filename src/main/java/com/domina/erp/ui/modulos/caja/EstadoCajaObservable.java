package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.ui.infra.Hilos;
import com.domina.erp.ui.infra.Tareas;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Último estado conocido de la caja de ESTA PC, observable desde la UI. Lo
 * publican quienes lo consultan o lo cambian ({@link PantallaCaja} al cargar,
 * abrir o cerrar; Inicio al cargar) y lo escuchan el indicador del
 * {@code Sidebar} (vía {@code Shell}) y quien lo necesite.
 *
 * <pre>{@code
 * observable.estadoProperty().addListener((o, a, e) -> pintar(e));
 * observable.refrescar();          // consulta CajaController.estado() en segundo plano
 * observable.publicar(estado);     // tras abrir/cerrar
 * }</pre>
 *
 * <p>{@code null} = desconocido (sin sesión o sin permiso): el indicador se oculta.
 * Siempre cambia en el hilo de UI.</p>
 */
@Component
@Lazy
public class EstadoCajaObservable {

    private static final Logger log = LoggerFactory.getLogger(EstadoCajaObservable.class);

    private final CajaController caja;
    private final ReadOnlyObjectWrapper<EstadoCajaResponse> estado = new ReadOnlyObjectWrapper<>();

    public EstadoCajaObservable(CajaController caja) {
        this.caja = caja;
    }

    public ReadOnlyObjectProperty<EstadoCajaResponse> estadoProperty() {
        return estado.getReadOnlyProperty();
    }

    public EstadoCajaResponse getEstado() {
        return estado.get();
    }

    /** Consulta el estado en segundo plano y lo publica; si falla, lo deja como estaba. */
    public void refrescar() {
        Tareas.ejecutar(caja::estado, this::publicar,
                e -> log.warn("No se pudo consultar el estado de la caja", Tareas.desenvolver(e)));
    }

    /** Publica un estado ya consultado (desde cualquier hilo). */
    public void publicar(EstadoCajaResponse nuevo) {
        Hilos.enUi(() -> estado.set(nuevo));
    }

    /** Olvida el estado (al cerrar sesión o abrir un Shell nuevo). */
    public void limpiar() {
        publicar(null);
    }
}
