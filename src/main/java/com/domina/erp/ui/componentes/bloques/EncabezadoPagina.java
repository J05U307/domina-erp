package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Título de página + subtítulo/contador + acciones a la derecha.
 *
 * <pre>{@code
 * EncabezadoPagina e = new EncabezadoPagina("Insumos");
 * e.setSubtitulo("48 insumos");
 * e.acciones().agregar(Boton.primario("Nuevo insumo", Iconos.MAS), Roles.ADMINISTRADOR);
 * }</pre>
 */
public final class EncabezadoPagina extends HBox {

    private final Label titulo = new Label();
    private final Label subtitulo = new Label();
    private final BarraAcciones acciones = new BarraAcciones();
    private final VBox textos;

    public EncabezadoPagina(String textoTitulo) {
        titulo.setText(textoTitulo);
        titulo.getStyleClass().add("texto-titulo");
        subtitulo.getStyleClass().addAll("texto-muted");
        subtitulo.setManaged(false);
        subtitulo.setVisible(false);
        textos = new VBox(2, titulo, subtitulo);
        HBox.setHgrow(textos, Priority.ALWAYS);
        getChildren().addAll(textos, acciones);
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(Tokens.ESPACIO_LG);
        getStyleClass().add("dm-encabezado");
    }

    public void setTitulo(String texto) {
        titulo.setText(texto);
    }

    public void setSubtitulo(String texto) {
        boolean hay = texto != null && !texto.isBlank();
        subtitulo.setText(texto);
        subtitulo.setManaged(hay);
        subtitulo.setVisible(hay);
    }

    /** Nodo opcional a la izquierda del título (ícono, botón volver). */
    public void setInicio(Node nodo) {
        if (getChildren().size() > 2) {
            getChildren().remove(0);
        }
        getChildren().add(0, nodo);
    }

    /**
     * Nodo en la misma línea que el título, justo a su derecha (p. ej. el
     * badge de estado de un documento). {@code null} lo quita.
     */
    public void setJuntoAlTitulo(Node nodo) {
        Node primero = textos.getChildren().get(0);
        if (primero instanceof HBox fila && fila.getStyleClass().contains("dm-encabezado__linea-titulo")) {
            fila.getChildren().setAll(titulo);
            if (nodo != null) {
                fila.getChildren().add(nodo);
            }
            return;
        }
        if (nodo == null) {
            return;
        }
        textos.getChildren().remove(titulo);
        HBox fila = new HBox(Tokens.ESPACIO_MD, titulo, nodo);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.getStyleClass().add("dm-encabezado__linea-titulo");
        textos.getChildren().add(0, fila);
    }

    public BarraAcciones acciones() {
        return acciones;
    }

    public Label tituloLabel() {
        return titulo;
    }
}
