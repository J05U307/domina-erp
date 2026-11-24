package com.domina.erp.ui.componentes.entradas;

import atlantafx.base.controls.CustomTextField;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.TextFormatter;
import javafx.scene.input.KeyEvent;

import java.math.BigDecimal;

/**
 * Número decimal ({@link BigDecimal}). Acepta coma o punto, no acepta
 * letras; flechas ↑/↓ suman o restan el paso; al salir muestra el formato.
 *
 * <pre>{@code
 * CampoNumero factor = new CampoNumero().decimales(4).minimo(BigDecimal.ZERO);
 * }</pre>
 */
public class CampoNumero implements Entrada<BigDecimal> {

    protected final CustomTextField campo = new CustomTextField();
    private final ObjectProperty<BigDecimal> valor = new SimpleObjectProperty<>();
    private int decimales = 4;
    private boolean negativos;
    private boolean decimalesFijos;
    private BigDecimal minimo;
    private BigDecimal maximo;
    private BigDecimal paso = BigDecimal.ONE;
    private boolean sincronizando;
    private boolean invalido;

    public CampoNumero() {
        campo.getStyleClass().addAll("dm-campo", "dm-campo--numero");
        campo.setAlignment(Pos.CENTER_RIGHT);
        campo.setTextFormatter(new TextFormatter<String>(c ->
                ParserNumeros.esParcialValido(c.getControlNewText(), negativos, decimales) ? c : null));
        campo.textProperty().addListener((o, a, b) -> {
            if (sincronizando) {
                return;
            }
            sincronizando = true;
            try {
                valor.set(ParserNumeros.parsear(b));
                invalido = false;
            } catch (ParserNumeros.FormatoInvalido ex) {
                valor.set(null);
                invalido = b != null && !b.isBlank() && !b.equals("-");
            } finally {
                sincronizando = false;
            }
        });
        valor.addListener((o, a, b) -> {
            if (!sincronizando) {
                mostrarFormateado(b);
            }
        });
        campo.focusedProperty().addListener((o, a, enfocado) -> {
            if (!enfocado) {
                mostrarFormateado(valor.get());
            }
        });
        campo.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            switch (e.getCode()) {
                case UP -> {
                    sumar(paso);
                    e.consume();
                }
                case DOWN -> {
                    sumar(paso.negate());
                    e.consume();
                }
                default -> { }
            }
        });
    }

    public CampoNumero decimales(int cantidad) {
        this.decimales = cantidad;
        return this;
    }

    /** Siempre muestra {@code decimales} cifras al salir (p. ej. 2 en moneda). */
    public CampoNumero decimalesFijos(int cantidad) {
        this.decimales = cantidad;
        this.decimalesFijos = true;
        return this;
    }

    public CampoNumero permitirNegativos() {
        this.negativos = true;
        return this;
    }

    public CampoNumero minimo(BigDecimal valorMinimo) {
        this.minimo = valorMinimo;
        return this;
    }

    public CampoNumero maximo(BigDecimal valorMaximo) {
        this.maximo = valorMaximo;
        return this;
    }

    public CampoNumero paso(BigDecimal valorPaso) {
        this.paso = valorPaso;
        return this;
    }

    public CampoNumero placeholder(String texto) {
        campo.setPromptText(texto);
        return this;
    }

    public BigDecimal getMinimo() {
        return minimo;
    }

    public BigDecimal getMaximo() {
        return maximo;
    }

    public CustomTextField control() {
        return campo;
    }

    private void sumar(BigDecimal delta) {
        BigDecimal actual = valor.get() == null ? BigDecimal.ZERO : valor.get();
        BigDecimal nuevo = actual.add(delta);
        if (minimo != null && nuevo.compareTo(minimo) < 0) {
            nuevo = minimo;
        }
        if (maximo != null && nuevo.compareTo(maximo) > 0) {
            nuevo = maximo;
        }
        if (!negativos && nuevo.signum() < 0) {
            nuevo = BigDecimal.ZERO;
        }
        valor.set(nuevo);
        campo.end();
    }

    private void mostrarFormateado(BigDecimal v) {
        sincronizando = true;
        campo.setText(ParserNumeros.formatear(v, decimalesFijos ? decimales : -1));
        invalido = false;
        sincronizando = false;
    }

    @Override
    public boolean textoInvalido() {
        return invalido;
    }

    @Override
    public ObjectProperty<BigDecimal> valorProperty() {
        return valor;
    }

    @Override
    public void setError(boolean conError) {
        campo.pseudoClassStateChanged(ERROR, conError);
    }

    @Override
    public void setDeshabilitada(boolean deshabilitada) {
        campo.setDisable(deshabilitada);
    }

    @Override
    public void enfocar() {
        campo.requestFocus();
        campo.selectAll();
    }

    @Override
    public Node nodo() {
        return campo;
    }
}
