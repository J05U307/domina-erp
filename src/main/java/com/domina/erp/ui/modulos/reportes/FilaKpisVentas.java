package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.ui.tema.Tokens;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Fila de KPIs que reparte las tarjetas en filas parejas y las estira para ocupar todo el ancho
 * (7 KPIs → 4 + 3 o 7 en una fila, nunca 6 + 1 ni 3 + 3 + 1, ni un hueco a la derecha). El ancho mínimo
 * por tarjeta es el mayor entre el pedido y el preferido de la tarjeta más ancha (nada se sale ni se corta). La cuenta vive en
 * {@link #filas(int, double, double, double)} (pura, con test). También la usa Inicio (KPIs y accesos
 * rápidos).
 */
public final class FilaKpisVentas extends VBox {

    private final List<Node> tarjetas = new ArrayList<>();
    private final double anchoMinimo;
    private List<Integer> filasActuales = List.of();
    private boolean reacomodoPendiente;

    public FilaKpisVentas(double anchoMinimo) {
        super(Tokens.ESPACIO_LG);
        this.anchoMinimo = anchoMinimo;
        getStyleClass().add("dm-fila-kpis");
    }

    public <N extends Node> N agregar(N tarjeta) {
        tarjetas.add(tarjeta);
        HBox.setHgrow(tarjeta, Priority.ALWAYS);
        if (tarjeta instanceof javafx.scene.layout.Region r) {
            // Nunca más angosta que su contenido (el monto no se corta con "…"); el sobrante
            // de la fila se reparte entre todas.
            r.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            r.setMaxWidth(Double.MAX_VALUE);
        }
        reubicar(true);
        return tarjeta;
    }

    /**
     * Tamaño de cada fila: tantas filas como hagan falta con las que caben a su ancho mínimo, y
     * las tarjetas repartidas parejo (7 que caben de a 6 → 4 + 3; de a 3 → 3 + 2 + 2).
     */
    static List<Integer> filas(int cantidad, double ancho, double anchoMinimo, double hueco) {
        if (cantidad <= 0) {
            return List.of();
        }
        int caben = (int) Math.floor((ancho + hueco) / (anchoMinimo + hueco));
        caben = Math.max(1, Math.min(cantidad, caben));
        int filas = (int) Math.ceil(cantidad / (double) caben);
        List<Integer> r = new ArrayList<>();
        for (int i = 0; i < filas; i++) {
            r.add(cantidad / filas + (i < cantidad % filas ? 1 : 0));
        }
        return r;
    }

    /**
     * Mínimo = el de la tarjeta más ancha (una por fila), no la suma de una fila: así el contenedor
     * puede darle su ancho real y el reparto en filas se calcula con él (si no, la fila de 4
     * empujaría la página hacia la derecha).
     */
    @Override
    protected double computeMinWidth(double alto) {
        double m = 0;
        for (Node t : tarjetas) {
            if (t.isManaged()) {
                m = Math.max(m, t.minWidth(-1));
            }
        }
        return snappedLeftInset() + m + snappedRightInset();
    }

    /** Preferido = mínimo: la fila nunca pide más ancho que el disponible. */
    @Override
    protected double computePrefWidth(double alto) {
        return computeMinWidth(alto);
    }

    /**
     * Revisa el reparto en cada pasada de layout (una cifra más larga puede no caber ya en la fila).
     * Si cambia, se reacomoda fuera del layout en curso para que el contenedor vuelva a medirla.
     */
    @Override
    protected void layoutChildren() {
        if (!reacomodoPendiente && !calcular().equals(filasActuales)) {
            reacomodoPendiente = true;
            Platform.runLater(() -> {
                reacomodoPendiente = false;
                reubicar(false);
            });
        }
        super.layoutChildren();
    }

    private List<Integer> calcular() {
        double ancho = getWidth() <= 0 ? 1200 : getWidth();
        // El mínimo real es el de la tarjeta más ancha (su contenido nunca se corta con "…").
        double minimo = anchoMinimo;
        for (Node t : tarjetas) {
            if (t.isManaged()) {
                minimo = Math.max(minimo, t.prefWidth(-1));
            }
        }
        return filas(tarjetas.size(), ancho, minimo, Tokens.ESPACIO_LG);
    }

    private void reubicar(boolean forzar) {
        List<Integer> tamanos = calcular();
        if (!forzar && tamanos.equals(filasActuales)) {
            return;
        }
        filasActuales = tamanos;
        for (Node fila : getChildren()) {
            ((HBox) fila).getChildren().clear();
        }
        getChildren().clear();
        int i = 0;
        for (int n : tamanos) {
            HBox fila = new HBox(Tokens.ESPACIO_LG);
            fila.getChildren().addAll(tarjetas.subList(i, i + n));
            getChildren().add(fila);
            i += n;
        }
    }
}
