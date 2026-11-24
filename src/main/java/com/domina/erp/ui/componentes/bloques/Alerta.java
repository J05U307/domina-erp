package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Aviso dentro de una pantalla o formulario (errores sin campo, banners).
 *
 * <pre>{@code
 * Alerta a = Alerta.de(Tono.PELIGRO);
 * a.mostrar("No se pudo guardar");
 * }</pre>
 */
public final class Alerta extends HBox {

    private final Label texto = new Label();
    private final FontIcon icono;
    private Tono tono;

    private Alerta(Tono tono) {
        icono = Iconos.crear(Iconos.ALERTA);
        icono.getStyleClass().add("dm-alerta__icono");
        texto.setWrapText(true);
        texto.getStyleClass().add("dm-alerta__texto");
        texto.setMaxWidth(Double.MAX_VALUE);
        getChildren().addAll(icono, texto);
        setSpacing(10);
        setAlignment(Pos.TOP_LEFT);
        getStyleClass().add("dm-alerta");
        setTono(tono);
        ocultar();
    }

    public static Alerta de(Tono tono) {
        return new Alerta(tono);
    }

    public void setTono(Tono nuevo) {
        if (tono != null) {
            getStyleClass().remove("dm-alerta--" + tono.css());
        }
        tono = nuevo;
        getStyleClass().add("dm-alerta--" + tono.css());
        icono.setIconCode(switch (tono) {
            case EXITO -> Iconos.EXITO;
            case INFO, PRIMARIO, NEUTRO -> Iconos.INFO;
            case ADVERTENCIA, PELIGRO -> Iconos.ALERTA;
        });
    }

    public void mostrar(String mensaje) {
        boolean estabaOculta = !isVisible();
        texto.setText(mensaje);
        setVisible(true);
        setManaged(true);
        if (estabaOculta) {
            Movimiento.entrar(this);
        }
    }

    /** Agrega un nodo al final (por ejemplo, un botón "Ir a Caja"). */
    public Alerta conAccion(javafx.scene.Node accion) {
        getChildren().add(accion);
        return this;
    }

    public void ocultar() {
        setVisible(false);
        setManaged(false);
    }
}
