package com.domina.erp.ui.componentes.entradas;

import atlantafx.base.controls.CustomTextField;
import com.domina.erp.ui.componentes.tabla.FiltroTexto;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import javafx.animation.PauseTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Combo en el que se escribe para filtrar. Muestra un texto principal y uno
 * secundario ("Leche entera · L"). Origen local ({@link #items(List)}) o
 * remoto ({@link #buscarCon(Function)}, con espera de 250 ms y cancelación
 * de la búsqueda anterior).
 *
 * <pre>{@code
 * ComboBuscable<InsumoResponse> insumo = new ComboBuscable<InsumoResponse>()
 *     .texto(InsumoResponse::nombre)
 *     .subtexto(i -> i.unidadBase().simbolo())
 *     .items(insumos);
 * }</pre>
 */
public class ComboBuscable<T> implements Entrada<T> {

    private static final int FILAS_VISIBLES = 8;

    private final CustomTextField campo = new CustomTextField();
    private final ObjectProperty<T> valor = new SimpleObjectProperty<>();
    private final ObservableList<T> fuente = FXCollections.observableArrayList();
    private final FilteredList<T> filtrados = new FilteredList<>(fuente, t -> true);
    private final ListView<T> lista = new ListView<>(filtrados);
    private final Popup popup = new Popup();
    private final PauseTransition espera = new PauseTransition(Duration.millis(250));

    private Function<T, String> texto = String::valueOf;
    private Function<T, String> subtexto;
    private Function<String, List<T>> buscador;
    private boolean permitirVacio;
    private String textoVacio = "Ninguno";
    private boolean escribiendo;
    private Tarea<List<T>> busquedaEnCurso;

    public ComboBuscable() {
        campo.getStyleClass().addAll("dm-campo", "dm-combo-buscable");
        FontIcon chevron = Iconos.crear(Iconos.CHEVRON_ABAJO);
        chevron.setCursor(Cursor.HAND);
        chevron.getStyleClass().add("dm-campo__accion");
        chevron.setOnMouseClicked(e -> alternarPopup());
        campo.setRight(chevron);

        lista.getStyleClass().add("dm-combo-buscable__lista");
        lista.setCellFactory(v -> new Celda());
        lista.setFixedCellSize(36);
        lista.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                elegir(lista.getSelectionModel().getSelectedItem(), true);
            }
        });
        VBox contenedor = new VBox(lista);
        contenedor.getStyleClass().add("dm-popup");
        popup.getContent().add(contenedor);
        // La raíz del popup hereda .root (fondo de la app); aquí debe ser transparente para ver la sombra.
        popup.getScene().getRoot().setStyle("-fx-background-color: transparent;");
        popup.setAutoHide(true);
        popup.setOnHidden(e -> restaurarTexto());

        campo.textProperty().addListener((o, a, b) -> {
            if (escribiendo) {
                return;
            }
            if (!campo.isFocused()) {
                return;
            }
            alEscribir(b);
        });
        campo.setOnMouseClicked(e -> {
            if (!popup.isShowing()) {
                mostrarPopup("");
            }
        });
        campo.focusedProperty().addListener((o, a, enfocado) -> {
            if (enfocado) {
                campo.selectAll();
            } else if (!popup.isShowing()) {
                restaurarTexto();
            }
        });
        campo.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            switch (e.getCode()) {
                case DOWN -> {
                    if (!popup.isShowing()) {
                        mostrarPopup("");
                    } else {
                        mover(1);
                    }
                    e.consume();
                }
                case UP -> {
                    if (popup.isShowing()) {
                        mover(-1);
                        e.consume();
                    }
                }
                case ENTER -> {
                    if (popup.isShowing()) {
                        elegir(lista.getSelectionModel().getSelectedItem(), true);
                        e.consume();
                    }
                }
                case ESCAPE -> {
                    if (popup.isShowing()) {
                        popup.hide();
                        e.consume();
                    }
                }
                case TAB -> {
                    if (popup.isShowing() && lista.getSelectionModel().getSelectedItem() != null
                            && !campo.getText().isBlank()) {
                        elegir(lista.getSelectionModel().getSelectedItem(), false);
                    }
                    popup.hide();
                }
                default -> { }
            }
        });
        valor.addListener((o, a, b) -> restaurarTexto());
        espera.setOnFinished(e -> buscarRemoto(campo.getText()));
    }

    public ComboBuscable<T> texto(Function<T, String> fn) {
        this.texto = fn;
        restaurarTexto();
        return this;
    }

    public ComboBuscable<T> subtexto(Function<T, String> fn) {
        this.subtexto = fn;
        return this;
    }

    /** Origen local: la lista se filtra en memoria. */
    public ComboBuscable<T> items(List<T> items) {
        setItems(items);
        return this;
    }

    public void setItems(List<T> items) {
        List<T> copia = new ArrayList<>();
        if (permitirVacio) {
            copia.add(null);
        }
        copia.addAll(items == null ? List.of() : items);
        fuente.setAll(copia);
    }

    /** Origen remoto: se llama con el texto escrito (en segundo plano, con espera de 250 ms). */
    public ComboBuscable<T> buscarCon(Function<String, List<T>> fn) {
        this.buscador = fn;
        return this;
    }

    public ComboBuscable<T> placeholder(String texto) {
        campo.setPromptText(texto);
        return this;
    }

    /** Agrega la opción "Ninguno" (valor {@code null}). */
    public ComboBuscable<T> permitirVacio() {
        this.permitirVacio = true;
        if (fuente.isEmpty() || fuente.get(0) != null) {
            fuente.add(0, null);
        }
        return this;
    }

    /** Como {@link #permitirVacio()}, con otro texto para la opción vacía (p. ej. "Todas las categorías"). */
    public ComboBuscable<T> permitirVacio(String texto) {
        this.textoVacio = texto == null ? "Ninguno" : texto;
        return permitirVacio();
    }

    public List<T> items() {
        return fuente.stream().filter(t -> t != null).toList();
    }

    public String textoDe(T item) {
        return item == null ? "" : texto.apply(item);
    }

    private void alEscribir(String consulta) {
        if (buscador != null) {
            espera.playFromStart();
            if (!popup.isShowing()) {
                mostrarPopup(consulta);
            }
            return;
        }
        filtrar(consulta);
        if (!popup.isShowing()) {
            mostrarPopup(consulta);
        }
        lista.getSelectionModel().selectFirst();
    }

    private void filtrar(String consulta) {
        filtrados.setPredicate(t -> t == null
                ? consulta == null || consulta.isBlank()
                : FiltroTexto.coincide(consulta, texto.apply(t), subtexto == null ? null : subtexto.apply(t)));
    }

    private void buscarRemoto(String consulta) {
        if (busquedaEnCurso != null) {
            busquedaEnCurso.cancelar();
        }
        String q = consulta == null ? "" : consulta.trim();
        busquedaEnCurso = Tareas.ejecutar(() -> buscador.apply(q), resultados -> {
            setItems(resultados);
            filtrados.setPredicate(t -> true);
            lista.getSelectionModel().selectFirst();
        });
    }

    private void alternarPopup() {
        if (popup.isShowing()) {
            popup.hide();
        } else {
            campo.requestFocus();
            mostrarPopup("");
        }
    }

    private void mostrarPopup(String consulta) {
        if (campo.isDisabled() || campo.getScene() == null) {
            return;
        }
        if (buscador != null) {
            // Con origen remoto se busca SIEMPRE al abrir. Antes solo se buscaba si la
            // lista estaba vacía, pero con permitirVacio() la lista ya trae la opción
            // vacía (null) y nunca se pedían los datos: solo se veía "Cliente
            // ocasional" / "Todos los…". Además así aparecen los registros recién creados.
            buscarRemoto(consulta);
        } else {
            filtrar(consulta);
        }
        Scene escena = campo.getScene();
        popup.getScene().getStylesheets().setAll(escena.getStylesheets());
        Bounds b = campo.localToScreen(campo.getBoundsInLocal());
        lista.setPrefWidth(Math.max(220, b.getWidth()));
        lista.prefHeightProperty().bind(javafx.beans.binding.Bindings.min(FILAS_VISIBLES,
                javafx.beans.binding.Bindings.max(1, javafx.beans.binding.Bindings.size(filtrados)))
                .multiply(lista.getFixedCellSize()).add(4));
        int indice = valor.get() == null ? 0 : filtrados.indexOf(valor.get());
        lista.getSelectionModel().select(Math.max(0, indice));
        lista.scrollTo(Math.max(0, indice));
        popup.show(campo, b.getMinX() - 14, b.getMaxY() + 2);
    }

    private void mover(int delta) {
        int n = filtrados.size();
        if (n == 0) {
            return;
        }
        int i = lista.getSelectionModel().getSelectedIndex() + delta;
        i = Math.max(0, Math.min(n - 1, i));
        lista.getSelectionModel().select(i);
        lista.scrollTo(Math.max(0, i - 3));
    }

    private void elegir(T item, boolean cerrar) {
        if (item == null && !permitirVacio && !filtrados.contains(null)) {
            if (cerrar) {
                popup.hide();
            }
            return;
        }
        valor.set(item);
        restaurarTexto();
        if (cerrar) {
            popup.hide();
        }
        campo.positionCaret(campo.getText().length());
    }

    private void restaurarTexto() {
        escribiendo = true;
        T actual = valor.get();
        campo.setText(actual == null ? "" : texto.apply(actual));
        escribiendo = false;
    }

    @Override
    public ObjectProperty<T> valorProperty() {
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
    }

    @Override
    public Node nodo() {
        return campo;
    }

    public CustomTextField control() {
        return campo;
    }

    private final class Celda extends ListCell<T> {
        private final Label principal = new Label();
        private final Label secundario = new Label();
        private final HBox caja;

        Celda() {
            principal.getStyleClass().add("dm-combo-buscable__texto");
            secundario.getStyleClass().addAll("dm-combo-buscable__subtexto", "texto-muted", "texto-pequeno");
            Region espacio = new Region();
            HBox.setHgrow(espacio, Priority.ALWAYS);
            caja = new HBox(8, principal, espacio, secundario);
            caja.setAlignment(Pos.CENTER_LEFT);
            getStyleClass().add("dm-combo-buscable__celda");
        }

        @Override
        protected void updateItem(T item, boolean vacio) {
            super.updateItem(item, vacio);
            if (vacio) {
                setGraphic(null);
                setText(null);
                return;
            }
            if (item == null) {
                principal.setText(textoVacio);
                secundario.setText("");
            } else {
                principal.setText(texto.apply(item));
                secundario.setText(subtexto == null ? "" : subtexto.apply(item));
            }
            setText(null);
            setGraphic(caja);
        }
    }
}
