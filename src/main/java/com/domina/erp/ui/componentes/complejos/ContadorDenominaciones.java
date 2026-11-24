package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.ui.componentes.entradas.CampoCantidad;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabla compacta para contar el efectivo por denominaciones de soles: columna
 * "Billetes" (S/ 200 a S/ 10) y columna "Monedas" (S/ 5 a S/ 0.10). Cada fila
 * tiene la denominación, un campo de cantidad entera (≥ 0) y su subtotal; abajo
 * un total grande que cuenta en vivo.
 *
 * <p>Teclado: Tab y Enter pasan al siguiente campo, ↑/↓ suman o restan una unidad.
 *
 * <pre>{@code
 * ContadorDenominaciones contador = new ContadorDenominaciones();
 * contador.totalProperty().addListener((o, a, total) -> campoMoneda.setValor(total));
 * }</pre>
 */
public final class ContadorDenominaciones {

    private static final int MAX_CANTIDAD = 99_999;

    private final VBox raiz = new VBox(Tokens.ESPACIO_MD);
    private final Map<BigDecimal, CampoCantidad> campos = new LinkedHashMap<>();
    private final Map<BigDecimal, Label> subtotales = new LinkedHashMap<>();
    private final List<CampoCantidad> orden = new ArrayList<>();
    private final Label totalLabel = new Label();
    private final ObjectProperty<BigDecimal> total = new SimpleObjectProperty<>(LogicaDenominaciones.total(null));
    private boolean limpiando;

    public ContadorDenominaciones() {
        raiz.getStyleClass().add("dm-contador");
        HBox columnas = new HBox(Tokens.ESPACIO_XL,
                columna("Billetes", LogicaDenominaciones.BILLETES),
                columna("Monedas", LogicaDenominaciones.MONEDAS));
        columnas.setAlignment(Pos.TOP_LEFT);

        Label etiquetaTotal = new Label("Total contado");
        etiquetaTotal.getStyleClass().add("dm-contador__total-etiqueta");
        totalLabel.getStyleClass().add("dm-contador__total");
        totalLabel.setText(Formato.moneda(total.get()));
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox pie = new HBox(Tokens.ESPACIO_SM, etiquetaTotal, espacio, totalLabel);
        pie.setAlignment(Pos.CENTER_LEFT);
        pie.getStyleClass().add("dm-contador__pie");

        raiz.getChildren().addAll(columnas, pie);
    }

    private Node columna(String titulo, List<BigDecimal> denominaciones) {
        Label cabecera = new Label(titulo);
        cabecera.getStyleClass().add("dm-contador__titulo");
        VBox caja = new VBox(Tokens.ESPACIO_SM, cabecera);
        HBox.setHgrow(caja, Priority.ALWAYS);
        caja.setPrefWidth(200);
        caja.setMaxWidth(Double.MAX_VALUE);
        for (BigDecimal d : denominaciones) {
            caja.getChildren().add(fila(d));
        }
        return caja;
    }

    private Node fila(BigDecimal denominacion) {
        Label etiqueta = new Label(LogicaDenominaciones.etiqueta(denominacion));
        etiqueta.getStyleClass().add("dm-contador__denominacion");
        etiqueta.setMinWidth(56);
        etiqueta.setPrefWidth(56);

        CampoCantidad campo = new CampoCantidad();
        campo.decimales(0).minimo(BigDecimal.ZERO).maximo(BigDecimal.valueOf(MAX_CANTIDAD)).placeholder("0");
        campo.control().setPrefWidth(76);
        campo.control().setMinWidth(76);
        campo.control().setMaxWidth(76);
        campo.control().getStyleClass().add("dm-contador__campo");
        campo.control().addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                irAlSiguiente(campo);
                e.consume();
            }
        });
        campo.valorProperty().addListener((o, a, b) -> recalcular());

        Label subtotal = new Label(Formato.decimal2(BigDecimal.ZERO));
        subtotal.getStyleClass().addAll("dm-contador__subtotal", "dm-contador__subtotal--vacio");
        subtotal.setMinWidth(72);
        subtotal.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(subtotal, Priority.ALWAYS);
        subtotal.setAlignment(Pos.CENTER_RIGHT);

        campos.put(denominacion, campo);
        subtotales.put(denominacion, subtotal);
        orden.add(campo);

        HBox fila = new HBox(Tokens.ESPACIO_SM, etiqueta, campo.nodo(), subtotal);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.getStyleClass().add("dm-contador__fila");
        return fila;
    }

    private void irAlSiguiente(CampoCantidad actual) {
        int i = orden.indexOf(actual);
        if (i >= 0 && i < orden.size() - 1) {
            orden.get(i + 1).enfocar();
        }
    }

    private void recalcular() {
        if (limpiando) {
            return;
        }
        Map<BigDecimal, Integer> cantidades = cantidades();
        subtotales.forEach((d, label) -> {
            BigDecimal sub = LogicaDenominaciones.subtotal(d, cantidades.get(d));
            label.setText(Formato.decimal2(sub));
            label.getStyleClass().remove("dm-contador__subtotal--vacio");
            if (sub.signum() == 0) {
                label.getStyleClass().add("dm-contador__subtotal--vacio");
            }
        });
        BigDecimal anterior = total.get();
        BigDecimal nuevo = LogicaDenominaciones.total(cantidades);
        Movimiento.contar(totalLabel, anterior, nuevo, Formato::moneda);
        total.set(nuevo);
    }

    /** Total contado, exacto (2 decimales). */
    public ReadOnlyObjectProperty<BigDecimal> totalProperty() {
        return total;
    }

    /** Cantidad contada por denominación (solo las mayores que cero). */
    public Map<BigDecimal, Integer> cantidades() {
        Map<BigDecimal, Integer> mapa = new LinkedHashMap<>();
        campos.forEach((d, campo) -> {
            BigDecimal v = campo.getValor();
            if (v != null && v.signum() > 0) {
                mapa.put(d, v.intValue());
            }
        });
        return mapa;
    }

    /** Pone todas las cantidades en cero. */
    public void limpiar() {
        limpiando = true;
        try {
            campos.values().forEach(c -> c.setValor(null));
        } finally {
            limpiando = false;
        }
        recalcular();
    }

    /** Enfoca el primer campo (S/ 200). */
    public void enfocar() {
        orden.get(0).enfocar();
    }

    public Node nodo() {
        return raiz;
    }
}
