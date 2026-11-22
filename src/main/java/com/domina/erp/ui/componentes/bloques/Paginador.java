package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.util.function.Consumer;

/**
 * "1–20 de 134  ‹ ›" + tamaño de página (20/50/100).
 *
 * <pre>{@code
 * Paginador p = new Paginador();
 * p.alCambiar(estado -> consultar(estado.toPageable()));
 * p.setTotal(page.getTotalElements());
 * }</pre>
 */
public final class Paginador extends HBox {

    private final Label texto = new Label();
    private final Boton anterior = Boton.icono(Iconos.FLECHA_IZQ, "Página anterior").atajo("Alt+RePág");
    private final Boton siguiente = Boton.icono(Iconos.FLECHA_DER, "Página siguiente").atajo("Alt+AvPág");
    private final ComboBox<Integer> tamanos = new ComboBox<>(FXCollections.observableArrayList(20, 50, 100));
    private EstadoPaginacion estado = EstadoPaginacion.inicial(20);
    private Consumer<EstadoPaginacion> oyente = e -> { };

    public Paginador() {
        getStyleClass().add("dm-paginador");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(Tokens.ESPACIO_SM);
        texto.getStyleClass().addAll("texto-muted", "texto-pequeno");
        tamanos.getStyleClass().addAll("dm-campo", "dm-paginador__tamano");
        tamanos.setValue(20);
        tamanos.setCellFactory(v -> new CeldaTamano());
        tamanos.setButtonCell(new CeldaTamano());
        tamanos.valueProperty().addListener((o, a, b) -> {
            if (b != null && b != estado.tamano()) {
                cambiar(estado.conTamano(b));
            }
        });
        anterior.alPulsar(this::irAnterior);
        siguiente.alPulsar(this::irSiguiente);
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        getChildren().addAll(texto, espacio, tamanos, anterior, siguiente);
        refrescar();
    }

    public void alCambiar(Consumer<EstadoPaginacion> fn) {
        this.oyente = fn;
    }

    public EstadoPaginacion estado() {
        return estado;
    }

    public void setTotal(long total) {
        estado = estado.conTotal(total);
        refrescar();
    }

    /** Vuelve a la página 1 sin emitir (al cambiar filtros). */
    public void reiniciar() {
        estado = estado.primera();
        refrescar();
    }

    public void irSiguiente() {
        if (estado.haySiguiente()) {
            cambiar(estado.siguiente());
        }
    }

    public void irAnterior() {
        if (estado.hayAnterior()) {
            cambiar(estado.anterior());
        }
    }

    private void cambiar(EstadoPaginacion nuevo) {
        estado = nuevo;
        refrescar();
        oyente.accept(estado);
    }

    private void refrescar() {
        texto.setText(estado.texto());
        anterior.setDisable(!estado.hayAnterior());
        siguiente.setDisable(!estado.haySiguiente());
    }

    private static final class CeldaTamano extends ListCell<Integer> {
        @Override
        protected void updateItem(Integer item, boolean vacio) {
            super.updateItem(item, vacio);
            setText(vacio || item == null ? null : item + " por página");
        }
    }
}
