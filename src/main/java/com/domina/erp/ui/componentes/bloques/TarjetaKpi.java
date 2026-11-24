package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

import java.math.BigDecimal;
import java.util.function.Function;

/**
 * Indicador: ícono en círculo de color + título + número grande (cuenta
 * animado al cambiar) + ayuda. Clicable para aplicar un filtro.
 *
 * <pre>{@code
 * TarjetaKpi bajo = new TarjetaKpi("Bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA)
 *     .alPulsar(() -> filtros.aplicar("bajoStock", true));
 * bajo.setValor(BigDecimal.valueOf(5), v -> v.toPlainString());
 * }</pre>
 */
public final class TarjetaKpi extends HBox {

    private static final PseudoClass ACTIVA = PseudoClass.getPseudoClass("activa");

    private final Label valor = new Label("—");
    private final Label ayuda = new Label();
    private BigDecimal actual = BigDecimal.ZERO;

    public TarjetaKpi(String titulo, Ikon icono, Tono tono) {
        getStyleClass().addAll("dm-kpi", "dm-kpi--" + tono.css());
        StackPane circulo = new StackPane(Iconos.crear(icono, Tokens.ICONO_MD));
        circulo.getStyleClass().add("dm-kpi__icono");
        circulo.setMinSize(44, 44);
        circulo.setMaxSize(44, 44);
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("dm-kpi__titulo");
        valor.getStyleClass().addAll("dm-kpi__valor");
        ayuda.getStyleClass().addAll("dm-kpi__ayuda", "texto-pequeno", "texto-muted");
        ayuda.setManaged(false);
        ayuda.setVisible(false);
        VBox textos = new VBox(2, lblTitulo, valor, ayuda);
        setSpacing(Tokens.ESPACIO_MD);
        setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(circulo, textos);
        setMinWidth(200);
    }

    public TarjetaKpi alPulsar(Runnable accion) {
        getStyleClass().add("dm-kpi--interactiva");
        setCursor(Cursor.HAND);
        setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                accion.run();
            }
        });
        return this;
    }

    public void setValor(BigDecimal nuevo, Function<BigDecimal, String> formato) {
        BigDecimal desde = actual;
        actual = nuevo == null ? BigDecimal.ZERO : nuevo;
        Movimiento.contar(valor, desde, actual, formato);
    }

    public void setValor(long nuevo) {
        setValor(BigDecimal.valueOf(nuevo), v -> v.setScale(0, java.math.RoundingMode.HALF_UP).toPlainString());
    }

    /** Texto fijo (sin animación), p. ej. "Abierta". */
    public void setTexto(String texto) {
        Movimiento.detener(valor);
        valor.setText(texto);
    }

    public void setAyuda(String texto) {
        setAyuda(texto, Tono.NEUTRO);
    }

    /**
     * Ayuda con color: {@code EXITO} verde, {@code PELIGRO} rojo, {@code ADVERTENCIA} ámbar; el resto,
     * gris. P. ej. la variación "↑ 12 % vs. ayer" en verde.
     */
    public void setAyuda(String texto, Tono tono) {
        boolean hay = texto != null && !texto.isBlank();
        ayuda.setText(texto);
        ayuda.setManaged(hay);
        ayuda.setVisible(hay);
        ayuda.getStyleClass().removeIf(c -> c.startsWith("dm-kpi__ayuda--"));
        if (tono == Tono.EXITO || tono == Tono.PELIGRO || tono == Tono.ADVERTENCIA) {
            ayuda.getStyleClass().add("dm-kpi__ayuda--" + tono.css());
        }
    }

    /** Marca la tarjeta cuando su filtro está aplicado. */
    public void setActiva(boolean activa) {
        pseudoClassStateChanged(ACTIVA, activa);
    }
}
