package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Grilla de {@link CampoFormulario} en 1 o 2 columnas: valida, recolecta
 * valores, pinta los errores del backend en su campo y detecta cambios sin
 * guardar.
 *
 * <pre>{@code
 * Formulario f = Formulario.nuevo().columnas(2).agregar(nombre, descripcion);
 * if (f.validar()) { var v = f.valores(); ... }
 * f.mostrarErrores(negocioException);
 * }</pre>
 */
public final class Formulario {

    private final VBox raiz = new VBox(Tokens.ESPACIO_LG);
    private final GridPane grilla = new GridPane();
    private final Alerta alerta = Alerta.de(Tono.PELIGRO);
    private final List<CampoFormulario<?>> campos = new ArrayList<>();
    private final Map<String, String> alias = new HashMap<>();
    private Map<String, Object> instantanea = Map.of();
    private int columnas = 1;
    private int fila;
    private int columna;

    private Formulario() {
        raiz.getStyleClass().add("dm-formulario");
        grilla.setHgap(Tokens.ESPACIO_LG);
        // Sin vgap: el espacio vertical va como margen inferior de cada nodo, para que una fila con todos
        // sus campos ocultos (visibleSi) no deje un hueco. El margen sobrante de la última fila se anula abajo.
        grilla.setVgap(0);
        VBox.setMargin(grilla, new Insets(0, 0, -Tokens.ESPACIO_LG, 0));
        raiz.getChildren().addAll(alerta, grilla);
        aplicarColumnas();
    }

    public static Formulario nuevo() {
        return new Formulario();
    }

    public Formulario columnas(int cantidad) {
        this.columnas = Math.max(1, Math.min(2, cantidad));
        aplicarColumnas();
        return this;
    }

    public Formulario agregar(CampoFormulario<?>... nuevos) {
        for (CampoFormulario<?> c : nuevos) {
            campos.add(c);
            int span = c.esAnchoCompleto() ? columnas : 1;
            if (columna + span > columnas) {
                fila++;
                columna = 0;
            }
            GridPane.setMargin(c.nodo(), new Insets(0, 0, Tokens.ESPACIO_LG, 0));
            grilla.add(c.nodo(), columna, fila, span, 1);
            columna += span;
            if (columna >= columnas) {
                fila++;
                columna = 0;
            }
        }
        tomarInstantanea();
        return this;
    }

    /** Agrega un nodo libre que ocupa todo el ancho (ej. texto informativo, vista previa). */
    public Formulario agregarNodo(Node nodo) {
        if (columna != 0) {
            fila++;
            columna = 0;
        }
        GridPane.setMargin(nodo, new Insets(0, 0, Tokens.ESPACIO_LG, 0));
        grilla.add(nodo, 0, fila, columnas, 1);
        fila++;
        return this;
    }

    /** El backend usa {@code campoBackend}; en el formulario el campo se llama {@code clave}. */
    public Formulario alias(String campoBackend, String clave) {
        alias.put(campoBackend, clave);
        return this;
    }

    /** Valida todos los campos visibles; si hay errores enfoca el primero y sacude. */
    public boolean validar() {
        CampoFormulario<?> primero = null;
        for (CampoFormulario<?> c : campos) {
            if (!c.validarLocal() && primero == null) {
                primero = c;
            }
        }
        if (primero != null) {
            primero.entrada().enfocar();
            Movimiento.sacudir(grilla);
            return false;
        }
        alerta.ocultar();
        return true;
    }

    public Valores valores() {
        Map<String, Object> datos = new HashMap<>();
        for (CampoFormulario<?> c : campos) {
            datos.put(c.clave(), c.getValor());
        }
        return new Valores(datos);
    }

    /** Pinta los errores del backend en sus campos; los que no tienen campo van a la alerta superior. */
    public void mostrarErrores(NegocioException ex) {
        limpiarErrores();
        MapeoErrores.Resultado r = MapeoErrores.resolver(ex.getDetalles(),
                campos.stream().map(CampoFormulario::clave).collect(Collectors.toSet()), alias);
        CampoFormulario<?> primero = null;
        for (Map.Entry<String, String> e : r.porCampo().entrySet()) {
            CampoFormulario<?> c = campo(e.getKey());
            if (c != null) {
                c.mostrarError(e.getValue());
                if (primero == null) {
                    primero = c;
                }
            }
        }
        List<String> generales = new ArrayList<>(r.generales());
        if (r.porCampo().isEmpty() && generales.isEmpty()) {
            generales.add(ex.getMessage() == null ? "No se pudo guardar" : ex.getMessage());
        }
        if (!generales.isEmpty()) {
            alerta.mostrar(String.join("\n", generales));
        }
        if (primero != null) {
            primero.entrada().enfocar();
        }
        Movimiento.sacudir(grilla);
    }

    public void mostrarAlerta(String mensaje) {
        alerta.mostrar(mensaje);
        Movimiento.sacudir(grilla);
    }

    public void limpiarErrores() {
        alerta.ocultar();
        campos.forEach(CampoFormulario::limpiarError);
    }

    /** Guarda los valores actuales como referencia para {@link #hayCambios()} y {@link #limpiar()}. */
    public void tomarInstantanea() {
        Map<String, Object> m = new LinkedHashMap<>();
        for (CampoFormulario<?> c : campos) {
            m.put(c.clave(), c.getValor());
        }
        instantanea = m;
    }

    public boolean hayCambios() {
        for (CampoFormulario<?> c : campos) {
            if (!iguales(instantanea.get(c.clave()), c.getValor())) {
                return true;
            }
        }
        return false;
    }

    /** Vuelve a los valores de la instantánea (para "Guardar y crear otro"). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void limpiar() {
        for (CampoFormulario c : campos) {
            c.setValor(instantanea.get(c.clave()));
            c.reiniciarToque();
        }
        limpiarErrores();
    }

    public void enfocarPrimero() {
        campos.stream().filter(CampoFormulario::estaVisible)
                .filter(c -> !c.entrada().nodo().isDisabled())
                .findFirst().ifPresent(c -> c.entrada().enfocar());
    }

    public void deshabilitar(boolean valor) {
        grilla.setDisable(valor);
    }

    @SuppressWarnings("unchecked")
    public <V> CampoFormulario<V> campo(String clave) {
        return (CampoFormulario<V>) campos.stream().filter(c -> c.clave().equals(clave)).findFirst().orElse(null);
    }

    public List<CampoFormulario<?>> campos() {
        return List.copyOf(campos);
    }

    public Node nodo() {
        return raiz;
    }

    private void aplicarColumnas() {
        grilla.getColumnConstraints().clear();
        for (int i = 0; i < columnas; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setHgrow(Priority.ALWAYS);
            cc.setPercentWidth(100.0 / columnas);
            cc.setFillWidth(true);
            grilla.getColumnConstraints().add(cc);
        }
    }

    static boolean iguales(Object a, Object b) {
        if (a instanceof BigDecimal x && b instanceof BigDecimal y) {
            return x.compareTo(y) == 0;
        }
        if (a instanceof String s && s.isBlank()) {
            a = null;
        }
        if (b instanceof String s && s.isBlank()) {
            b = null;
        }
        return Objects.equals(a, b);
    }
}
