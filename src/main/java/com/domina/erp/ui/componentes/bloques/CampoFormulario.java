package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.entradas.CampoArea;
import com.domina.erp.ui.componentes.entradas.CampoCantidad;
import com.domina.erp.ui.componentes.entradas.CampoFecha;
import com.domina.erp.ui.componentes.entradas.CampoMoneda;
import com.domina.erp.ui.componentes.entradas.CampoNumero;
import com.domina.erp.ui.componentes.entradas.CampoPassword;
import com.domina.erp.ui.componentes.entradas.CampoTexto;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.entradas.Entrada;
import com.domina.erp.ui.componentes.entradas.SegmentedControl;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import javafx.beans.value.ObservableValue;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Etiqueta (+ "*" si es obligatorio) + entrada + línea de ayuda o error.
 * Conoce su {@code clave}, que debe coincidir con el nombre del campo del
 * Request DTO para que los errores del backend caigan en el lugar correcto.
 *
 * <pre>{@code
 * CampoFormulario.texto("nombre", "Nombre").obligatorio().max(80).valor(existente, CategoriaResponse::nombre);
 * CampoFormulario.moneda("precio", "Precio").validar(p -> p.signum() < 0 ? "No puede ser negativo" : null);
 * }</pre>
 */
public class CampoFormulario<V> {

    private final String clave;
    private final Entrada<V> entrada;
    private final Label etiqueta;
    private final Label mensaje = new Label();
    private final VBox caja;
    private final List<Function<V, String>> validadores = new ArrayList<>();
    private String ayuda;
    private Tono tonoAyuda = Tono.NEUTRO;
    private boolean obligatorio;
    private boolean conError;
    private boolean tocado;
    private boolean anchoCompleto;

    public CampoFormulario(String clave, String textoEtiqueta, Entrada<V> entrada) {
        this.clave = clave;
        this.entrada = entrada;
        this.etiqueta = new Label(textoEtiqueta);
        etiqueta.getStyleClass().add("dm-campo-form__etiqueta");
        etiqueta.setLabelFor(entrada.nodo());
        mensaje.getStyleClass().add("dm-campo-form__mensaje");
        mensaje.setWrapText(true);
        mensaje.setManaged(false);
        mensaje.setVisible(false);
        caja = new VBox(6, etiqueta, entrada.nodo(), mensaje);
        caja.getStyleClass().add("dm-campo-form");
        if (entrada.nodo() instanceof Region r) {
            r.setMaxWidth(Double.MAX_VALUE);
        }
        entrada.valorProperty().addListener((o, a, b) -> {
            tocado = true;
            if (conError) {
                validarLocal();
            }
        });
        entrada.nodo().focusedProperty().addListener((o, a, enfocado) -> {
            if (!enfocado && tocado) {
                validarLocal();
            }
        });
    }

    // ===== Fábricas =====

    public static CampoFormulario<String> texto(String clave, String etiqueta) {
        return new CampoFormulario<>(clave, etiqueta, new CampoTexto());
    }

    public static CampoFormulario<String> area(String clave, String etiqueta) {
        CampoFormulario<String> c = new CampoFormulario<>(clave, etiqueta, new CampoArea());
        c.anchoCompleto = true;
        return c;
    }

    public static CampoFormulario<String> password(String clave, String etiqueta) {
        return new CampoFormulario<>(clave, etiqueta, new CampoPassword());
    }

    public static CampoFormulario<BigDecimal> numero(String clave, String etiqueta) {
        return new CampoFormulario<>(clave, etiqueta, new CampoNumero());
    }

    public static CampoFormulario<BigDecimal> moneda(String clave, String etiqueta) {
        return new CampoFormulario<>(clave, etiqueta, new CampoMoneda());
    }

    public static CampoFormulario<BigDecimal> cantidad(String clave, String etiqueta) {
        return new CampoFormulario<>(clave, etiqueta, new CampoCantidad());
    }

    public static CampoFormulario<LocalDate> fecha(String clave, String etiqueta) {
        return new CampoFormulario<>(clave, etiqueta, new CampoFecha());
    }

    public static <T> CampoFormulario<T> combo(String clave, String etiqueta, ComboBuscable<T> combo) {
        return new CampoFormulario<>(clave, etiqueta, combo);
    }

    public static <E extends Enum<E>> CampoFormulario<E> enumeracion(String clave, String etiqueta, Class<E> tipo) {
        return new CampoFormulario<>(clave, etiqueta, ComboEnum.de(tipo));
    }

    public static <E extends Enum<E>> CampoFormulario<E> segmentado(String clave, String etiqueta, Class<E> tipo) {
        return new CampoFormulario<>(clave, etiqueta, SegmentedControl.de(tipo));
    }

    public static <V> CampoFormulario<V> de(String clave, String etiqueta, Entrada<V> entrada) {
        return new CampoFormulario<>(clave, etiqueta, entrada);
    }

    // ===== Configuración fluida =====

    public CampoFormulario<V> obligatorio() {
        this.obligatorio = true;
        etiqueta.setText(etiqueta.getText() + " *");
        return this;
    }

    public CampoFormulario<V> ayuda(String texto) {
        this.ayuda = texto;
        mostrarAyuda();
        return this;
    }

    /**
     * Cambia la línea de ayuda con un tono (EXITO, ADVERTENCIA; otro = neutro). {@code null} la quita.
     * Un error visible tiene prioridad hasta que se limpie.
     */
    public CampoFormulario<V> ayuda(String texto, Tono tono) {
        this.tonoAyuda = tono == null ? Tono.NEUTRO : tono;
        return ayuda(texto);
    }

    public CampoFormulario<V> placeholder(String texto) {
        if (entrada instanceof CampoTexto t) {
            t.placeholder(texto);
        } else if (entrada instanceof CampoArea a) {
            a.placeholder(texto);
        } else if (entrada instanceof CampoNumero n) {
            n.placeholder(texto);
        } else if (entrada instanceof ComboBuscable<?> c) {
            c.placeholder(texto);
        } else if (entrada instanceof CampoPassword p) {
            p.placeholder(texto);
        }
        return this;
    }

    /** Límite de caracteres (texto y área). */
    public CampoFormulario<V> max(int caracteres) {
        if (entrada instanceof CampoTexto t) {
            t.maxCaracteres(caracteres);
        } else if (entrada instanceof CampoArea a) {
            a.maxCaracteres(caracteres);
        }
        return this;
    }

    /** Validador propio: devuelve el mensaje de error o {@code null} si está bien. Solo se llama con valor no nulo. */
    public CampoFormulario<V> validar(Function<V, String> validador) {
        validadores.add(validador);
        return this;
    }

    public CampoFormulario<V> valor(V valor) {
        entrada.setValor(valor);
        tocado = false;
        return this;
    }

    /** Toma el valor de un registro existente (si es {@code null}, no hace nada). */
    public <R> CampoFormulario<V> valor(R existente, Function<R, V> getter) {
        if (existente != null) {
            valor(getter.apply(existente));
        }
        return this;
    }

    /** Muestra u oculta el campo según la condición (campos condicionales). */
    public CampoFormulario<V> visibleSi(ObservableValue<Boolean> condicion) {
        aplicarVisible(Boolean.TRUE.equals(condicion.getValue()), false);
        condicion.addListener((o, a, b) -> aplicarVisible(Boolean.TRUE.equals(b), true));
        return this;
    }

    public CampoFormulario<V> deshabilitado() {
        entrada.setDeshabilitada(true);
        return this;
    }

    public CampoFormulario<V> deshabilitado(boolean valor) {
        entrada.setDeshabilitada(valor);
        return this;
    }

    /** Ocupa las 2 columnas en un formulario de 2 columnas. */
    public CampoFormulario<V> anchoCompleto() {
        this.anchoCompleto = true;
        return this;
    }

    // ===== Validación y errores =====

    /** Valida obligatorio, formato y validadores propios. Muestra el error y devuelve si es válido. */
    public boolean validarLocal() {
        if (!estaVisible()) {
            limpiarError();
            return true;
        }
        String error = errorLocal();
        if (error != null) {
            mostrarError(error);
            return false;
        }
        limpiarError();
        return true;
    }

    String errorLocal() {
        if (entrada.textoInvalido()) {
            return "Ingresa un número válido";
        }
        V v = entrada.getValor();
        boolean vacio = v == null || (v instanceof String s && s.isBlank());
        if (vacio) {
            return obligatorio ? "Este campo es obligatorio" : null;
        }
        if (entrada instanceof CampoNumero n && v instanceof BigDecimal b) {
            if (n.getMinimo() != null && b.compareTo(n.getMinimo()) < 0) {
                return "Debe ser mayor o igual a " + n.getMinimo().stripTrailingZeros().toPlainString();
            }
            if (n.getMaximo() != null && b.compareTo(n.getMaximo()) > 0) {
                return "Debe ser menor o igual a " + n.getMaximo().stripTrailingZeros().toPlainString();
            }
        }
        for (Function<V, String> validador : validadores) {
            String msg = validador.apply(v);
            if (msg != null) {
                return msg;
            }
        }
        return null;
    }

    public void mostrarError(String texto) {
        boolean nuevo = !conError || !texto.equals(mensaje.getText());
        conError = true;
        entrada.setError(true);
        mensaje.setText(texto);
        mensaje.setGraphic(Iconos.crear(Iconos.ALERTA, 12));
        mensaje.getStyleClass().remove("dm-campo-form__mensaje--ayuda");
        if (!mensaje.getStyleClass().contains("dm-campo-form__mensaje--error")) {
            mensaje.getStyleClass().add("dm-campo-form__mensaje--error");
        }
        mensaje.setManaged(true);
        mensaje.setVisible(true);
        if (nuevo) {
            Movimiento.entrar(mensaje);
        }
    }

    public void limpiarError() {
        conError = false;
        entrada.setError(false);
        mostrarAyuda();
    }

    private void mostrarAyuda() {
        if (conError) {
            return;
        }
        mensaje.getStyleClass().removeAll("dm-campo-form__mensaje--error", "dm-campo-form__mensaje--advertencia",
                "dm-campo-form__mensaje--exito");
        if (ayuda == null) {
            tonoAyuda = Tono.NEUTRO;
            mensaje.setManaged(false);
            mensaje.setVisible(false);
            mensaje.setText(null);
            mensaje.setGraphic(null);
        } else {
            if (!mensaje.getStyleClass().contains("dm-campo-form__mensaje--ayuda")) {
                mensaje.getStyleClass().add("dm-campo-form__mensaje--ayuda");
            }
            mensaje.setText(ayuda);
            mensaje.setGraphic(switch (tonoAyuda) {
                case ADVERTENCIA -> Iconos.crear(Iconos.ALERTA, 12);
                case EXITO -> Iconos.crear(Iconos.EXITO, 12);
                default -> null;
            });
            if (tonoAyuda == Tono.ADVERTENCIA || tonoAyuda == Tono.EXITO) {
                mensaje.getStyleClass().remove("dm-campo-form__mensaje--ayuda");
                mensaje.getStyleClass().add("dm-campo-form__mensaje--" + tonoAyuda.css());
            }
            mensaje.setManaged(true);
            mensaje.setVisible(true);
            mensaje.setOpacity(1);
        }
    }

    private void aplicarVisible(boolean visible, boolean animar) {
        caja.setVisible(visible);
        caja.setManaged(visible);
        if (visible && animar) {
            Movimiento.entrar(caja);
        }
        if (!visible) {
            limpiarError();
        }
    }

    // ===== Acceso =====

    public String clave() {
        return clave;
    }

    public Entrada<V> entrada() {
        return entrada;
    }

    public V getValor() {
        return entrada.getValor();
    }

    public void setValor(V valor) {
        entrada.setValor(valor);
    }

    public boolean tieneError() {
        return conError;
    }

    public boolean estaVisible() {
        return caja.isVisible();
    }

    public boolean esAnchoCompleto() {
        return anchoCompleto;
    }

    public boolean esObligatorio() {
        return obligatorio;
    }

    public void reiniciarToque() {
        tocado = false;
    }

    public Node nodo() {
        return caja;
    }
}
