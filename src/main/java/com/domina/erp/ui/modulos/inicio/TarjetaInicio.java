package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

import java.util.List;

/**
 * Tarjeta de Inicio: cabecera (título, subtítulo y algo a la derecha), cuerpo y un pie opcional con
 * línea arriba. Si la rejilla la estira para igualar a su vecina de fila, el espacio sobrante queda
 * entre el cuerpo y el pie (el pie siempre va abajo) o, en el estado vacío, alrededor del mensaje
 * centrado; nunca un hueco suelto bajo la última fila.
 */
final class TarjetaInicio extends Tarjeta {

    private final Label subtitulo = new Label();
    private final HBox derecha = new HBox(Tokens.ESPACIO_SM);
    private final VBox cuerpo = new VBox();
    private final HBox pie = new HBox(Tokens.ESPACIO_SM);

    TarjetaInicio(String titulo) {
        Label t = new Label(titulo);
        t.getStyleClass().addAll("texto-subtitulo", "dm-tablero__titulo");
        subtitulo.getStyleClass().addAll("texto-muted", "texto-pequeno");
        mostrar(subtitulo, false);
        VBox textos = new VBox(2, t, subtitulo);
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        derecha.setAlignment(Pos.CENTER_RIGHT);
        HBox cabecera = new HBox(Tokens.ESPACIO_SM, textos, r, derecha);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        pie.getStyleClass().add("dm-inicio__pie");
        pie.setAlignment(Pos.CENTER_LEFT);
        mostrar(pie, false);
        getChildren().addAll(cabecera, cuerpo, pie);
        VBox.setVgrow(cuerpo, Priority.ALWAYS);
        getStyleClass().addAll("dm-tablero__tarjeta", "dm-inicio__tarjeta");
    }

    TarjetaInicio subtitulo(String texto) {
        subtitulo.setText(texto);
        mostrar(subtitulo, texto != null && !texto.isBlank());
        return this;
    }

    /** Lo que va a la derecha del título (badge, enlace). */
    TarjetaInicio derecha(Node... nodos) {
        derecha.getChildren().setAll(nodos);
        return this;
    }

    /** Contenido normal, arriba; si la tarjeta se estira, el sobrante queda antes del pie. */
    void contenido(Node nodo) {
        cuerpo.setAlignment(Pos.TOP_LEFT);
        cuerpo.getChildren().setAll(nodo);
        VBox.setVgrow(nodo, Priority.NEVER);
    }

    /** Contenido que crece con la tarjeta (un gráfico). */
    void contenidoElastico(Node nodo) {
        cuerpo.getChildren().setAll(nodo);
        VBox.setVgrow(nodo, Priority.ALWAYS);
    }

    /** Filas de una lista (la última sin línea debajo). */
    void filas(List<? extends Node> filas) {
        VBox lista = new VBox();
        for (int i = 0; i < filas.size(); i++) {
            Node f = filas.get(i);
            if (i == filas.size() - 1) {
                f.getStyleClass().add("dm-inicio__fila--ultima");
            }
            lista.getChildren().add(f);
        }
        contenido(lista);
    }

    /** Estado vacío amable, centrado en el alto que tenga la tarjeta. */
    void vacio(Ikon icono, String titulo, String texto, Boton accion) {
        EstadoVacio v = EstadoVacio.sinDatos(icono, titulo, texto, accion);
        v.getStyleClass().add("dm-inicio__vacio");
        v.setMaxHeight(Double.MAX_VALUE);
        cuerpo.setAlignment(Pos.CENTER);
        cuerpo.getChildren().setAll(v);
        VBox.setVgrow(v, Priority.ALWAYS);
    }

    /** Marcadores de carga con {@code lineas} renglones. */
    void cargando(int lineas) {
        contenido(Esqueleto.lineas(lineas));
    }

    /** Aviso de error (en gris; F5 reintenta). */
    void error() {
        Label l = new Label("No se pudieron cargar los datos. Presiona F5 para reintentar.");
        l.getStyleClass().addAll("texto-muted", "texto-pequeno");
        l.setWrapText(true);
        contenido(l);
    }

    /** Pie: texto a la izquierda (opcional) y acciones a la derecha. {@code null} lo oculta. */
    void pie(String texto, Node... acciones) {
        pie.getChildren().clear();
        if (texto == null && acciones.length == 0) {
            mostrar(pie, false);
            return;
        }
        if (texto != null) {
            Label l = new Label(texto);
            l.getStyleClass().add("dm-inicio__pie-texto");
            pie.getChildren().add(l);
        }
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        pie.getChildren().add(r);
        pie.getChildren().addAll(acciones);
        mostrar(pie, true);
    }

    static void mostrar(Node n, boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }
}
