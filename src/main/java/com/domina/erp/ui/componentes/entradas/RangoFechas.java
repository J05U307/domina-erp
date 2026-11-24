package com.domina.erp.ui.componentes.entradas;

import atlantafx.base.controls.Popover;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * Selector de rango de fechas con atajos (Hoy, Ayer, Últimos 7 días, Este
 * mes, Mes anterior) y "Personalizado".
 *
 * <pre>{@code
 * RangoFechas rango = new RangoFechas(RangoFechas.Atajo.ULTIMOS_7_DIAS);
 * rango.valorProperty().addListener((o, a, r) -> recargar(r.desde(), r.hasta()));
 * }</pre>
 */
public class RangoFechas implements Entrada<RangoFechas.Rango> {

    /** Atajos de rango. */
    public enum Atajo {
        HOY("Hoy"), AYER("Ayer"), ULTIMOS_7_DIAS("Últimos 7 días"), ULTIMOS_30_DIAS("Últimos 30 días"),
        ESTE_MES("Este mes"),
        MES_ANTERIOR("Mes anterior");

        private final String texto;

        Atajo(String texto) {
            this.texto = texto;
        }

        public String texto() {
            return texto;
        }
    }

    /** Rango cerrado [desde, hasta] con su etiqueta. */
    public record Rango(LocalDate desde, LocalDate hasta, String etiqueta) {

        /** Lógica pura de los atajos (testeable). */
        public static Rango de(Atajo atajo, LocalDate hoy) {
            return switch (atajo) {
                case HOY -> new Rango(hoy, hoy, atajo.texto());
                case AYER -> new Rango(hoy.minusDays(1), hoy.minusDays(1), atajo.texto());
                case ULTIMOS_7_DIAS -> new Rango(hoy.minusDays(6), hoy, atajo.texto());
                case ULTIMOS_30_DIAS -> new Rango(hoy.minusDays(29), hoy, atajo.texto());
                case ESTE_MES -> new Rango(hoy.withDayOfMonth(1), hoy, atajo.texto());
                case MES_ANTERIOR -> {
                    LocalDate inicio = hoy.minusMonths(1).withDayOfMonth(1);
                    yield new Rango(inicio, inicio.with(TemporalAdjusters.lastDayOfMonth()), atajo.texto());
                }
            };
        }

        public static Rango personalizado(LocalDate desde, LocalDate hasta) {
            LocalDate a = desde;
            LocalDate b = hasta;
            if (a != null && b != null && a.isAfter(b)) {
                LocalDate t = a;
                a = b;
                b = t;
            }
            return new Rango(a, b, Formato.fecha(a) + " – " + Formato.fecha(b));
        }
    }

    private final Button boton = new Button();
    private final ObjectProperty<Rango> valor = new SimpleObjectProperty<>();
    private final Popover popover;

    public RangoFechas(Atajo inicial) {
        boton.getStyleClass().addAll("dm-boton", "dm-boton--secundario", "dm-rango-fechas");
        boton.setGraphic(Iconos.crear(Iconos.CALENDARIO));
        boton.setContentDisplay(ContentDisplay.LEFT);
        valor.addListener((o, a, b) -> boton.setText(b == null ? "Todas las fechas" : b.etiqueta()));

        VBox atajos = new VBox(2);
        for (Atajo atajo : Atajo.values()) {
            Button b = new Button(atajo.texto());
            b.getStyleClass().addAll("dm-menu-item");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setOnAction(e -> {
                valor.set(Rango.de(atajo, LocalDate.now()));
                ocultar();
            });
            atajos.getChildren().add(b);
        }
        CampoFecha desde = new CampoFecha();
        CampoFecha hasta = new CampoFecha();
        Boton aplicar = Boton.primario("Aplicar").alPulsar(() -> {
            if (desde.getValor() != null && hasta.getValor() != null) {
                valor.set(Rango.personalizado(desde.getValor(), hasta.getValor()));
                ocultar();
            }
        });
        Label titulo = new Label("Personalizado");
        titulo.getStyleClass().add("texto-etiqueta");
        HBox fechas = new HBox(Tokens.ESPACIO_SM, desde.nodo(), hasta.nodo());
        ((javafx.scene.control.DatePicker) desde.nodo()).setPrefWidth(140);
        ((javafx.scene.control.DatePicker) hasta.nodo()).setPrefWidth(140);
        VBox contenido = new VBox(Tokens.ESPACIO_SM, atajos, new Separator(), titulo, fechas, aplicar);
        contenido.setPadding(new Insets(Tokens.ESPACIO_SM));
        contenido.getStyleClass().add("dm-rango-fechas__popover");
        popover = new Popover(contenido);
        popover.setArrowLocation(Popover.ArrowLocation.TOP_LEFT);
        popover.setDetachable(false);
        popover.setOnShowing(e -> {
            Rango r = valor.get();
            desde.setValor(r == null ? null : r.desde());
            hasta.setValor(r == null ? null : r.hasta());
        });
        boton.setOnAction(e -> {
            if (popover.isShowing()) {
                ocultar();
            } else {
                popover.show(boton);
            }
        });
        valor.set(inicial == null ? null : Rango.de(inicial, LocalDate.now()));
        if (inicial == null) {
            boton.setText("Todas las fechas");
        }
    }

    private void ocultar() {
        popover.hide(javafx.util.Duration.ZERO);
    }

    public Button control() {
        return boton;
    }

    @Override
    public ObjectProperty<Rango> valorProperty() {
        return valor;
    }

    @Override
    public void setError(boolean conError) {
        boton.pseudoClassStateChanged(ERROR, conError);
    }

    @Override
    public void setDeshabilitada(boolean deshabilitada) {
        boton.setDisable(deshabilitada);
    }

    @Override
    public void enfocar() {
        boton.requestFocus();
    }

    @Override
    public Node nodo() {
        return boton;
    }
}
