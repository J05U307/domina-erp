package com.domina.erp.ui.componentes.estados;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Error de carga con botón "Reintentar".
 *
 * <pre>{@code
 * new EstadoError("Sin conexión a la base de datos", this::recargar);
 * }</pre>
 */
public final class EstadoError extends VBox {

    public EstadoError(String mensaje, Runnable reintentar) {
        getStyleClass().add("dm-estado-error");
        setAlignment(Pos.CENTER);
        setSpacing(Tokens.ESPACIO_SM);
        StackPane circulo = new StackPane(Iconos.crear(Iconos.ALERTA, 28));
        circulo.getStyleClass().add("dm-estado-error__icono");
        circulo.setMinSize(64, 64);
        circulo.setMaxSize(64, 64);
        Label titulo = new Label("No se pudo cargar");
        titulo.getStyleClass().add("texto-subtitulo");
        Label texto = new Label(mensaje == null ? "Ocurrió un error inesperado." : mensaje);
        texto.getStyleClass().add("texto-muted");
        texto.setWrapText(true);
        texto.setMaxWidth(420);
        texto.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        getChildren().addAll(circulo, titulo, texto);
        if (reintentar != null) {
            getChildren().add(Boton.secundario("Reintentar", Iconos.REFRESCAR).alPulsar(reintentar));
        }
    }
}
