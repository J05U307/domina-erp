package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.tema.Tokens;
import javafx.scene.Node;
import javafx.scene.layout.FlowPane;
import org.kordamp.ikonli.Ikon;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;

/**
 * Fila de {@link TarjetaKpi} de una lista o un tablero. Cada KPI puede
 * calcularse a partir de lo cargado; {@link #actualizar(List)} los recalcula
 * (las plantillas lo llaman tras cada carga; en origen local reciben todo lo
 * cargado, sin filtrar; en servidor, solo la página).
 *
 * <pre>{@code
 * c.kpis(k -> {
 *     k.contar("Insumos", Iconos.INSUMO, Tono.PRIMARIO, i -> true);
 *     k.contar("Bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA, InsumoResponse::bajoStock)
 *      .alPulsar(() -> filtros().aplicar("bajoStock", true));
 * });
 * }</pre>
 */
public final class FilaKpis<T> {

    private final FlowPane raiz = new FlowPane(Tokens.ESPACIO_LG, Tokens.ESPACIO_LG);
    private final List<Consumer<List<T>>> calculos = new ArrayList<>();

    public FilaKpis() {
        raiz.getStyleClass().add("dm-fila-kpis");
    }

    /** KPI entero calculado con los datos. */
    public TarjetaKpi kpi(String titulo, Ikon icono, Tono tono, ToLongFunction<List<T>> calculo) {
        TarjetaKpi t = agregar(new TarjetaKpi(titulo, icono, tono));
        calculos.add(datos -> t.setValor(calculo.applyAsLong(datos)));
        return t;
    }

    /** KPI decimal con formato (p. ej. {@code Formato::moneda}). */
    public TarjetaKpi kpiDecimal(String titulo, Ikon icono, Tono tono, Function<List<T>, BigDecimal> calculo,
                                 Function<BigDecimal, String> formato) {
        TarjetaKpi t = agregar(new TarjetaKpi(titulo, icono, tono));
        calculos.add(datos -> t.setValor(calculo.apply(datos), formato));
        return t;
    }

    /** KPI que cuenta los elementos que cumplen la condición. */
    public TarjetaKpi contar(String titulo, Ikon icono, Tono tono, Predicate<T> condicion) {
        return kpi(titulo, icono, tono, datos -> contarSi(datos, condicion));
    }

    /** KPI propio (su valor lo pone la pantalla). */
    public TarjetaKpi agregar(TarjetaKpi tarjeta) {
        raiz.getChildren().add(tarjeta);
        return tarjeta;
    }

    /** Recalcula todos los KPIs con estos datos. */
    public void actualizar(List<T> datos) {
        List<T> lista = datos == null ? List.of() : datos;
        calculos.forEach(c -> c.accept(lista));
    }

    public Node nodo() {
        return raiz;
    }

    static <T> long contarSi(List<T> datos, Predicate<T> condicion) {
        return datos == null ? 0 : datos.stream().filter(condicion).count();
    }
}
