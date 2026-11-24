package com.domina.erp.ui.componentes.estados;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/**
 * Estado vacío: ícono grande en círculo suave, título, texto y botón opcional.
 *
 * <pre>{@code
 * EstadoVacio.sinDatos("Aún no hay categorías", "Crea la primera…", Boton.primario("Nueva categoría"));
 * EstadoVacio.sinResultados("café", barra::limpiar);
 * }</pre>
 */
public final class EstadoVacio extends VBox {

    private EstadoVacio(Ikon icono, String titulo, String texto, Boton accion) {
        getStyleClass().add("dm-estado-vacio");
        setAlignment(Pos.CENTER);
        setSpacing(Tokens.ESPACIO_SM);
        StackPane circulo = new StackPane(Iconos.crear(icono, 28));
        circulo.getStyleClass().add("dm-estado-vacio__icono");
        circulo.setMinSize(64, 64);
        circulo.setMaxSize(64, 64);
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("texto-subtitulo");
        lblTitulo.setWrapText(true);
        getChildren().addAll(circulo, lblTitulo);
        if (texto != null) {
            Label lblTexto = new Label(texto);
            lblTexto.getStyleClass().addAll("texto-muted");
            lblTexto.setWrapText(true);
            lblTexto.setMaxWidth(380);
            lblTexto.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            getChildren().add(lblTexto);
        }
        if (accion != null) {
            VBox.setMargin(accion, new javafx.geometry.Insets(Tokens.ESPACIO_SM, 0, 0, 0));
            getChildren().add(accion);
        }
    }

    public static EstadoVacio sinDatos(String titulo, String texto, Boton accion) {
        return new EstadoVacio(Iconos.INSUMO, titulo, texto, accion);
    }

    public static EstadoVacio sinDatos(Ikon icono, String titulo, String texto, Boton accion) {
        return new EstadoVacio(icono, titulo, texto, accion);
    }

    public static EstadoVacio sinResultados(String busqueda, Runnable limpiarFiltros) {
        String titulo = busqueda == null || busqueda.isBlank()
                ? "No hay resultados con estos filtros"
                : "No hay resultados para «" + busqueda + "»";
        Boton limpiar = limpiarFiltros == null ? null
                : Boton.secundario("Limpiar filtros", Iconos.CERRAR).alPulsar(limpiarFiltros);
        return new EstadoVacio(Iconos.BUSCAR, titulo, "Prueba con otras palabras o quita algún filtro.", limpiar);
    }
}
