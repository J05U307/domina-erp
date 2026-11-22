package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.modulos.reportes.FilaKpisVentas;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

import java.util.List;
import java.util.function.Consumer;

/** Piezas de UI de Inicio (filas, íconos, enlaces, accesos): solo combinan componentes y tokens. */
final class PiezasInicio {

    /** Ancho base de un acceso rápido (los accesos se reparten parejo en filas y crecen igual). */
    static final double ANCHO_ACCESO = 280;
    private static final double ANCHO_BARRA = 72;

    private PiezasInicio() {
    }

    /** Fila de lista: [ícono] título + detalle … derecha. Con {@code alPulsar}, hover y clic. */
    static HBox fila(Node icono, String titulo, String detalle, Node derecha, Runnable alPulsar) {
        Label t = new Label(titulo);
        t.getStyleClass().add("dm-inicio__fila-titulo");
        t.setMinWidth(0);
        VBox textos = new VBox(2, t);
        if (detalle != null && !detalle.isBlank()) {
            Label d = new Label(detalle);
            d.getStyleClass().add("dm-inicio__fila-detalle");
            d.setMinWidth(0);
            textos.getChildren().add(d);
        }
        textos.setMinWidth(0);
        HBox.setHgrow(textos, Priority.ALWAYS);
        textos.setMaxWidth(Double.MAX_VALUE);
        HBox fila = new HBox(Tokens.ESPACIO_MD);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.getStyleClass().add("dm-inicio__fila");
        if (icono != null) {
            fila.getChildren().add(icono);
        }
        fila.getChildren().add(textos);
        if (derecha != null) {
            if (derecha instanceof Region r) {
                r.setMinWidth(Region.USE_PREF_SIZE);
            }
            fila.getChildren().add(derecha);
        }
        if (alPulsar != null) {
            fila.getStyleClass().add("dm-inicio__fila--interactiva");
            fila.setCursor(Cursor.HAND);
            fila.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    alPulsar.run();
                }
            });
        }
        return fila;
    }

    /** Ícono de 16 px en un círculo de 34 px con el color del tono. */
    static StackPane icono(Ikon ikon, Tono tono) {
        StackPane c = new StackPane(Iconos.crear(ikon, Tokens.ICONO_SM));
        c.getStyleClass().addAll("dm-inicio__icono", "dm-inicio__icono--" + tono.css());
        c.setMinSize(34, 34);
        c.setMaxSize(34, 34);
        return c;
    }

    /** Puesto del ranking ("1", "2", …), el primero resaltado. */
    static Label puesto(int n) {
        Label l = new Label(String.valueOf(n));
        l.getStyleClass().add("dm-inicio__puesto");
        if (n == 1) {
            l.getStyleClass().add("dm-inicio__puesto--primero");
        }
        l.setMinSize(28, 28);
        l.setMaxSize(28, 28);
        return l;
    }

    /** Monto (o cifra) a la derecha, con una nota debajo opcional. */
    static VBox monto(String valor, String nota) {
        Label v = new Label(valor);
        v.getStyleClass().add("dm-inicio__fila-monto");
        VBox caja = new VBox(2, v);
        caja.setAlignment(Pos.CENTER_RIGHT);
        if (nota != null && !nota.isBlank()) {
            Label n = new Label(nota);
            n.getStyleClass().add("dm-inicio__fila-detalle");
            caja.getChildren().add(n);
        }
        caja.setMinWidth(Region.USE_PREF_SIZE);
        return caja;
    }

    /** Barra horizontal de proporción (0–1) con la paleta de gráficos. */
    static Node barra(double proporcion) {
        Region pista = new Region();
        pista.getStyleClass().add("dm-barra-proporcion__pista");
        Region relleno = new Region();
        relleno.getStyleClass().add("dm-barra-proporcion__relleno");
        relleno.setMaxWidth(Region.USE_PREF_SIZE);
        relleno.setPrefWidth(proporcion > 0 ? Math.max(4, ANCHO_BARRA * proporcion) : 0);
        StackPane barra = new StackPane(pista, relleno);
        StackPane.setAlignment(relleno, Pos.CENTER_LEFT);
        barra.setMinSize(ANCHO_BARRA, 6);
        barra.setPrefSize(ANCHO_BARRA, 6);
        barra.setMaxSize(ANCHO_BARRA, 6);
        return barra;
    }

    /** Enlace "Ver todos →" (botón fantasma pequeño). */
    static Boton enlace(String texto, Runnable accion) {
        Boton b = Boton.fantasma(texto, Iconos.FLECHA_DER).tamano(Tamano.SM).alPulsar(accion);
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    /** Accesos rápidos: mosaicos clicables repartidos parejo en filas (sin huecos a la derecha). */
    static FilaKpisVentas accesos(List<PaginaMenu> paginas, Consumer<PaginaMenu> ir) {
        FilaKpisVentas fila = new FilaKpisVentas(ANCHO_ACCESO);
        for (PaginaMenu p : paginas) {
            fila.agregar(acceso(p, () -> ir.accept(p)));
        }
        return fila;
    }

    private static Tarjeta acceso(PaginaMenu p, Runnable alPulsar) {
        Label titulo = new Label(p.titulo());
        titulo.getStyleClass().add("dm-inicio__acceso-titulo");
        Label texto = new Label(LogicaInicio.descripcionAcceso(p));
        texto.getStyleClass().add("dm-inicio__acceso-texto");
        VBox textos = new VBox(2, titulo, texto);
        textos.setMinWidth(0);
        HBox.setHgrow(textos, Priority.ALWAYS);
        var flecha = Iconos.crear(Iconos.FLECHA_DER, Tokens.ICONO_SM);
        flecha.getStyleClass().add("dm-inicio__flecha");
        HBox fila = new HBox(Tokens.ESPACIO_MD, icono(p.icono(), Tono.PRIMARIO), textos, flecha);
        fila.setAlignment(Pos.CENTER_LEFT);
        Tarjeta t = new Tarjeta(fila).interactiva(alPulsar);
        t.getStyleClass().add("dm-inicio__acceso");
        // Mismo ancho base para todos: las filas de accesos quedan alineadas.
        t.setPrefWidth(ANCHO_ACCESO);
        return t;
    }
}
