package com.domina.erp.ui.componentes.bloques;

import atlantafx.base.controls.Popover;
import com.domina.erp.ui.componentes.basicos.Chip;
import com.domina.erp.ui.componentes.entradas.CampoBusqueda;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.entradas.Entrada;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Barra de búsqueda y filtros que se aplican al cambiar (sin botón "Buscar").
 * Muestra los filtros activos como chips, "Limpiar filtros" y un contador.
 *
 * <pre>{@code
 * BarraFiltros filtros = BarraFiltros.nueva()
 *     .busqueda("Buscar insumo…")
 *     .combo("estado", "Estado", ComboEnum.de(Estado.class).opcionTodos("Todos"))
 *     .porDefecto("estado", Estado.ACTIVO)
 *     .check("bajoStock", "Solo bajo stock")
 *     .alCambiar(f -> tabla.recargar());
 * }</pre>
 */
public final class BarraFiltros {

    private static final int VISIBLES = 3;
    private static final Map<String, Filtros> RECORDADOS = new ConcurrentHashMap<>();

    private record Definicion(String clave, String etiqueta, Entrada<Object> entrada,
                              Function<Object, String> texto, Node nodo) {
    }

    private final VBox raiz = new VBox(Tokens.ESPACIO_SM);
    private final FlowPane fila1 = new FlowPane(Tokens.ESPACIO_SM, Tokens.ESPACIO_SM);
    private final HBox fila2 = new HBox(Tokens.ESPACIO_SM);
    private final HBox chips = new HBox(Tokens.ESPACIO_SM);
    private final Hyperlink limpiar = new Hyperlink("Limpiar filtros");
    private final Label contador = new Label();
    private final Map<String, Definicion> definiciones = new LinkedHashMap<>();
    private final Map<String, Object> porDefecto = new HashMap<>();
    private final List<Consumer<Filtros>> oyentes = new ArrayList<>();
    private CampoBusqueda busqueda;
    private String idRecordar;
    private boolean silenciar;
    private Filtros ultimos;

    private BarraFiltros() {
        raiz.getStyleClass().add("dm-barra-filtros");
        fila1.setAlignment(Pos.CENTER_LEFT);
        fila1.setRowValignment(javafx.geometry.VPos.CENTER);
        fila2.setAlignment(Pos.CENTER_LEFT);
        fila2.getStyleClass().add("dm-barra-filtros__activos");
        chips.setAlignment(Pos.CENTER_LEFT);
        limpiar.getStyleClass().add("dm-enlace");
        limpiar.setOnAction(e -> limpiar());
        limpiar.setVisible(false);
        limpiar.setManaged(false);
        contador.getStyleClass().addAll("texto-muted", "texto-pequeno", "dm-barra-filtros__contador");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        fila2.getChildren().addAll(chips, limpiar, espacio, contador);
        raiz.getChildren().addAll(fila1, fila2);
    }

    public static BarraFiltros nueva() {
        return new BarraFiltros();
    }

    public BarraFiltros busqueda(String placeholder) {
        busqueda = new CampoBusqueda(placeholder);
        ((Region) busqueda.nodo()).setPrefWidth(320);
        ((Region) busqueda.nodo()).setMaxWidth(420);
        ((Region) busqueda.nodo()).setMinWidth(200);
        busqueda.textoBuscadoProperty().addListener((o, a, b) -> emitir());
        fila1.getChildren().add(0, busqueda.nodo());
        return this;
    }

    @SuppressWarnings("unchecked")
    public <T> BarraFiltros combo(String clave, String etiqueta, Entrada<T> entrada) {
        Function<Object, String> texto;
        if (entrada instanceof ComboEnum<?> ce) {
            texto = v -> textoEnum(ce, v);
            ((Region) ce.nodo()).setPrefWidth(150);
        } else if (entrada instanceof ComboBuscable<?> cb) {
            texto = v -> ((ComboBuscable<Object>) cb).textoDe(v);
            ((Region) cb.nodo()).setPrefWidth(200);
        } else {
            texto = String::valueOf;
        }
        Label lbl = new Label(etiqueta);
        lbl.getStyleClass().addAll("texto-etiqueta");
        HBox caja = new HBox(6, lbl, entrada.nodo());
        caja.setAlignment(Pos.CENTER_LEFT);
        registrar(new Definicion(clave, etiqueta, (Entrada<Object>) entrada, texto, caja));
        return this;
    }

    public BarraFiltros check(String clave, String etiqueta) {
        CheckBox check = new CheckBox(etiqueta);
        check.getStyleClass().add("dm-check");
        Entrada<Object> entrada = new EntradaCheck(check);
        registrar(new Definicion(clave, etiqueta, entrada, v -> etiqueta, check));
        return this;
    }

    @SuppressWarnings("unchecked")
    public BarraFiltros rango(String clave, RangoFechas rango) {
        Entrada<Object> e = (Entrada<Object>) (Entrada<?>) rango;
        registrar(new Definicion(clave, "Fechas", e,
                v -> v == null ? "Todas las fechas" : ((RangoFechas.Rango) v).etiqueta(), rango.nodo()));
        porDefecto.put(clave, rango.getValor());
        return this;
    }

    /** Valor por defecto del filtro (no se muestra como chip y es el valor al limpiar). */
    public BarraFiltros porDefecto(String clave, Object valor) {
        porDefecto.put(clave, valor);
        Definicion d = definiciones.get(clave);
        if (d != null) {
            silenciar = true;
            d.entrada().setValor(valor);
            silenciar = false;
        }
        actualizarChips();
        return this;
    }

    public BarraFiltros alCambiar(Consumer<Filtros> oyente) {
        oyentes.add(oyente);
        return this;
    }

    /** Recuerda los filtros de esta pantalla mientras dure la sesión. */
    public BarraFiltros recordarComo(String idPantalla) {
        this.idRecordar = idPantalla;
        Filtros previos = RECORDADOS.get(idPantalla);
        if (previos != null) {
            aplicarSilencioso(previos);
        }
        return this;
    }

    /** Fija un filtro desde código (p. ej. al llegar desde otra pantalla) y emite. */
    public void aplicar(String clave, Object valor) {
        if (Filtros.BUSQUEDA.equals(clave) && busqueda != null) {
            busqueda.establecer(valor == null ? "" : valor.toString());
            return;
        }
        Definicion d = definiciones.get(clave);
        if (d != null) {
            d.entrada().setValor(valor);
        }
    }

    public Filtros valores() {
        Map<String, Object> m = new HashMap<>();
        if (busqueda != null) {
            m.put(Filtros.BUSQUEDA, busqueda.textoBuscado());
        }
        for (Definicion d : definiciones.values()) {
            m.put(d.clave(), d.entrada().getValor());
        }
        return new Filtros(m);
    }

    /** ¿Hay búsqueda o algún filtro distinto del valor por defecto? */
    public boolean hayFiltrosActivos() {
        if (busqueda != null && !busqueda.textoBuscado().isBlank()) {
            return true;
        }
        return definiciones.values().stream().anyMatch(this::esActivo);
    }

    public void limpiar() {
        silenciar = true;
        if (busqueda != null) {
            busqueda.limpiar();
        }
        for (Definicion d : definiciones.values()) {
            d.entrada().setValor(porDefecto.get(d.clave()));
        }
        silenciar = false;
        emitir();
    }

    public void setContador(String texto) {
        contador.setText(texto);
    }

    public void setBuscando(boolean valor) {
        if (busqueda != null) {
            busqueda.buscandoProperty().set(valor);
        }
    }

    public void enfocarBusqueda() {
        if (busqueda != null) {
            busqueda.enfocar();
        }
    }

    public CampoBusqueda campoBusqueda() {
        return busqueda;
    }

    public Node nodo() {
        return raiz;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String textoEnum(ComboEnum ce, Object v) {
        return ce.textoDe((Enum) v);
    }

    /** Olvida los filtros recordados de todas las pantallas (al cerrar sesión). */
    public static void olvidarTodo() {
        RECORDADOS.clear();
    }

    private void registrar(Definicion d) {
        definiciones.put(d.clave(), d);
        if (d.nodo() instanceof Region r) {
            r.setMinWidth(Region.USE_PREF_SIZE);
        }
        d.entrada().valorProperty().addListener((o, a, b) -> emitir());
        reordenar();
    }

    private void reordenar() {
        fila1.getChildren().removeIf(n -> n != (busqueda == null ? null : busqueda.nodo()));
        List<Definicion> lista = new ArrayList<>(definiciones.values());
        int max = lista.size() > VISIBLES + 1 ? VISIBLES : lista.size();
        for (int i = 0; i < max; i++) {
            fila1.getChildren().add(lista.get(i).nodo());
        }
        if (lista.size() > max) {
            VBox extras = new VBox(Tokens.ESPACIO_SM);
            extras.setPadding(new Insets(Tokens.ESPACIO_SM));
            for (int i = max; i < lista.size(); i++) {
                extras.getChildren().add(lista.get(i).nodo());
            }
            Popover pop = new Popover(extras);
            pop.setArrowLocation(Popover.ArrowLocation.TOP_RIGHT);
            pop.setDetachable(false);
            Button mas = new Button("Más filtros", Iconos.crear(Iconos.FILTRO));
            mas.getStyleClass().addAll("dm-boton", "dm-boton--secundario");
            mas.setMinWidth(Region.USE_PREF_SIZE);
            mas.setOnAction(e -> pop.show(mas));
            fila1.getChildren().add(mas);
        }
    }

    private void emitir() {
        if (silenciar) {
            return;
        }
        actualizarChips();
        Filtros f = valores();
        if (f.equals(ultimos)) {
            return;
        }
        ultimos = f;
        if (idRecordar != null) {
            RECORDADOS.put(idRecordar, f);
        }
        for (Consumer<Filtros> o : List.copyOf(oyentes)) {
            o.accept(f);
        }
    }

    private void actualizarChips() {
        chips.getChildren().clear();
        if (busqueda != null && !busqueda.textoBuscado().isBlank()) {
            chips.getChildren().add(Chip.de("«" + busqueda.textoBuscado() + "»").alCerrar(busqueda::limpiar));
        }
        for (Definicion d : definiciones.values()) {
            if (esActivo(d)) {
                Object v = d.entrada().getValor();
                String texto = v instanceof Boolean ? d.etiqueta() : d.etiqueta() + ": " + d.texto().apply(v);
                chips.getChildren().add(Chip.de(texto).alCerrar(() -> d.entrada().setValor(porDefecto.get(d.clave()))));
            }
        }
        boolean hay = !chips.getChildren().isEmpty();
        limpiar.setVisible(hay);
        limpiar.setManaged(hay);
    }

    private boolean esActivo(Definicion d) {
        Object v = d.entrada().getValor();
        Object def = porDefecto.get(d.clave());
        if (v instanceof Boolean b && !b && def == null) {
            return false;
        }
        return !Objects.equals(v, def);
    }

    private void aplicarSilencioso(Filtros f) {
        silenciar = true;
        if (busqueda != null) {
            busqueda.establecer(f.texto());
        }
        for (Definicion d : definiciones.values()) {
            if (f.comoMapa().containsKey(d.clave())) {
                d.entrada().setValor(f.valor(d.clave()));
            }
        }
        silenciar = false;
        actualizarChips();
    }

    /** Adaptador de un CheckBox a {@link Entrada}. */
    private static final class EntradaCheck implements Entrada<Object> {
        private final CheckBox check;
        private final javafx.beans.property.ObjectProperty<Object> valor =
                new javafx.beans.property.SimpleObjectProperty<>(Boolean.FALSE);

        EntradaCheck(CheckBox check) {
            this.check = check;
            check.selectedProperty().addListener((o, a, b) -> valor.set(b));
            valor.addListener((o, a, b) -> check.setSelected(Boolean.TRUE.equals(b)));
        }

        @Override
        public javafx.beans.property.ObjectProperty<Object> valorProperty() {
            return valor;
        }

        @Override
        public void setError(boolean conError) {
        }

        @Override
        public void setDeshabilitada(boolean deshabilitada) {
            check.setDisable(deshabilitada);
        }

        @Override
        public void enfocar() {
            check.requestFocus();
        }

        @Override
        public Node nodo() {
            return check;
        }
    }
}
