package com.domina.erp.ui.componentes.entradas;

import atlantafx.base.controls.CustomTextField;
import com.domina.erp.ui.tema.Iconos;
import javafx.animation.PauseTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Buscador en vivo: espera 250 ms desde la última tecla y publica el texto en
 * {@link #textoBuscadoProperty()}. Botón "x" para limpiar; Esc también limpia.
 * Mientras {@link #buscandoProperty()} es true, muestra un spinner.
 *
 * <pre>{@code
 * CampoBusqueda b = new CampoBusqueda("Buscar insumo…");
 * b.textoBuscadoProperty().addListener((o, a, texto) -> recargar(texto));
 * }</pre>
 */
public class CampoBusqueda implements Entrada<String> {

    private final CustomTextField campo = new CustomTextField();
    private final ObjectProperty<String> valor = new SimpleObjectProperty<>("");
    private final ReadOnlyStringWrapper textoBuscado = new ReadOnlyStringWrapper("");
    private final BooleanProperty buscando = new SimpleBooleanProperty(false);
    private final PauseTransition espera = new PauseTransition(Duration.millis(250));

    public CampoBusqueda(String placeholder) {
        campo.getStyleClass().addAll("dm-campo", "dm-busqueda");
        campo.setPromptText(placeholder);
        campo.setLeft(Iconos.crear(Iconos.BUSCAR));

        FontIcon limpiar = Iconos.crear(Iconos.CERRAR);
        limpiar.setCursor(Cursor.HAND);
        limpiar.getStyleClass().add("dm-campo__accion");
        limpiar.setOnMouseClicked(e -> limpiar());
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.getStyleClass().add("dm-busqueda__spinner");
        spinner.setPrefSize(14, 14);
        spinner.setMaxSize(14, 14);
        limpiar.visibleProperty().bind(campo.textProperty().isNotEmpty().and(buscando.not()));
        spinner.visibleProperty().bind(buscando);
        campo.setRight(new StackPane(limpiar, spinner));

        espera.setOnFinished(e -> textoBuscado.set(normalizado()));
        campo.textProperty().addListener((o, a, b) -> {
            valor.set(b);
            espera.playFromStart();
        });
        valor.addListener((o, a, b) -> {
            if (b == null ? !campo.getText().isEmpty() : !b.equals(campo.getText())) {
                campo.setText(b == null ? "" : b);
            }
        });
        campo.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE && !campo.getText().isEmpty()) {
                limpiar();
                e.consume();
            }
        });
    }

    /** Sin espera: publica en cada tecla (búsquedas locales muy cortas, paleta). */
    public CampoBusqueda sinEspera() {
        espera.setDuration(Duration.ONE);
        return this;
    }

    public void limpiar() {
        campo.clear();
        espera.stop();
        textoBuscado.set("");
    }

    /** Fija el texto y lo publica al instante (sin espera). */
    public void establecer(String texto) {
        campo.setText(texto == null ? "" : texto);
        espera.stop();
        textoBuscado.set(normalizado());
    }

    public ReadOnlyStringProperty textoBuscadoProperty() {
        return textoBuscado.getReadOnlyProperty();
    }

    public String textoBuscado() {
        return textoBuscado.get();
    }

    public BooleanProperty buscandoProperty() {
        return buscando;
    }

    public CustomTextField control() {
        return campo;
    }

    private String normalizado() {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    @Override
    public ObjectProperty<String> valorProperty() {
        return valor;
    }

    @Override
    public void setError(boolean conError) {
        campo.pseudoClassStateChanged(ERROR, conError);
    }

    @Override
    public void setDeshabilitada(boolean deshabilitada) {
        campo.setDisable(deshabilitada);
    }

    @Override
    public void enfocar() {
        campo.requestFocus();
        campo.selectAll();
    }

    @Override
    public Node nodo() {
        return campo;
    }
}
