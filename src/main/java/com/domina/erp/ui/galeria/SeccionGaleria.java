package com.domina.erp.ui.galeria;

import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Una sección de la Galería: título, descripción y filas etiquetadas
 * ("Normal", "Deshabilitado", "Error", "Cargando"...). Las filas se arman con
 * {@link #fila}, {@link #bloque} y {@link #subtitulo}; todo se encadena.
 *
 * <pre>{@code
 * SeccionGaleria.nueva("basicos", "Básicos", "Botones, badges...")
 *     .subtitulo("Botones")
 *     .fila("Primario", Boton.primario("Guardar"), Boton.primario("Deshabilitado").deshabilitado(true));
 * }</pre>
 */
public final class SeccionGaleria {

    private static final double ANCHO_ETIQUETA = 150;

    private final String id;
    private final String titulo;
    private final String descripcion;
    private final VBox raiz = new VBox(Tokens.ESPACIO_LG);
    private final GridPane grilla = new GridPane();
    private int fila;

    private SeccionGaleria(String id, String titulo, String descripcion) {
        this.id = id;
        this.titulo = titulo;
        this.descripcion = descripcion;
        raiz.getStyleClass().add("dm-galeria__seccion");
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("texto-titulo");
        Label lblDescripcion = new Label(descripcion);
        lblDescripcion.getStyleClass().add("texto-muted");
        lblDescripcion.setWrapText(true);
        VBox cabecera = new VBox(4, lblTitulo, lblDescripcion);
        grilla.setHgap(Tokens.ESPACIO_LG);
        grilla.setVgap(Tokens.ESPACIO_MD);
        ColumnConstraints etiqueta = new ColumnConstraints(ANCHO_ETIQUETA);
        etiqueta.setMinWidth(ANCHO_ETIQUETA);
        ColumnConstraints contenido = new ColumnConstraints();
        contenido.setHgrow(Priority.ALWAYS);
        contenido.setFillWidth(true);
        grilla.getColumnConstraints().addAll(etiqueta, contenido);
        raiz.getChildren().addAll(cabecera, grilla);
    }

    public static SeccionGaleria nueva(String id, String titulo, String descripcion) {
        return new SeccionGaleria(id, titulo, descripcion);
    }

    /** Encabezado intermedio dentro de la sección. */
    public SeccionGaleria subtitulo(String texto) {
        Label lbl = new Label(texto);
        lbl.getStyleClass().addAll("texto-subtitulo", "dm-galeria__subtitulo");
        GridPane.setMargin(lbl, new Insets(fila == 0 ? 0 : Tokens.ESPACIO_LG, 0, 0, 0));
        grilla.add(lbl, 0, fila++, 2, 1);
        return this;
    }

    /** Fila "Etiqueta: nodos..."; los nodos saltan de línea si no caben. */
    public SeccionGaleria fila(String etiqueta, Node... nodos) {
        FlowPane flujo = new FlowPane(Tokens.ESPACIO_MD, Tokens.ESPACIO_SM, nodos);
        flujo.setAlignment(Pos.CENTER_LEFT);
        flujo.setColumnHalignment(HPos.LEFT);
        flujo.setRowValignment(VPos.CENTER);
        return agregarFila(etiqueta, flujo);
    }

    /** Fila con un solo nodo que ocupa todo el ancho (tarjetas, formularios, tablas). */
    public SeccionGaleria bloque(String etiqueta, Node nodo) {
        return agregarFila(etiqueta, nodo);
    }

    /** Nodo suelto a todo el ancho, sin etiqueta. */
    public SeccionGaleria agregar(Node nodo) {
        grilla.add(nodo, 0, fila++, 2, 1);
        return this;
    }

    private SeccionGaleria agregarFila(String etiqueta, Node contenido) {
        Label lbl = new Label(etiqueta);
        lbl.getStyleClass().addAll("texto-etiqueta", "dm-galeria__etiqueta");
        lbl.setWrapText(true);
        lbl.setMaxWidth(ANCHO_ETIQUETA);
        GridPane.setValignment(lbl, VPos.CENTER);
        grilla.add(lbl, 0, fila);
        grilla.add(contenido, 1, fila);
        fila++;
        return this;
    }

    /** Pequeña caja con leyenda arriba, útil para mostrar estados lado a lado. */
    public static VBox conLeyenda(String leyenda, Node nodo) {
        Label lbl = new Label(leyenda);
        lbl.getStyleClass().addAll("texto-pequeno", "texto-muted");
        VBox caja = new VBox(4, lbl, nodo);
        caja.setAlignment(Pos.TOP_LEFT);
        return caja;
    }

    public String id() {
        return id;
    }

    public String titulo() {
        return titulo;
    }

    public String descripcion() {
        return descripcion;
    }

    public Node nodo() {
        return raiz;
    }
}
