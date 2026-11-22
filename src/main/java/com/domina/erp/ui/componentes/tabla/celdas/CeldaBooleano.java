package com.domina.erp.ui.componentes.tabla.celdas;

import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Tono;

import java.util.function.Predicate;

/** Badge sí/no centrado ("Vendible" / "Sin receta"). */
public class CeldaBooleano<T> extends CeldaBase<T> {

    private final Predicate<T> valor;
    private final Badge badge = Badge.de("", Tono.NEUTRO);
    private final String siTexto;
    private final Tono siTono;
    private final String noTexto;
    private final Tono noTono;

    public CeldaBooleano(Predicate<T> valor, String siTexto, Tono siTono, String noTexto, Tono noTono) {
        this.valor = valor;
        this.siTexto = siTexto;
        this.siTono = siTono;
        this.noTexto = noTexto;
        this.noTono = noTono;
        getStyleClass().add("dm-celda--badge");
    }

    @Override
    protected void mostrar(T item) {
        boolean si = valor.test(item);
        String texto = si ? siTexto : noTexto;
        soloGrafico();
        if (texto == null || texto.isBlank()) {
            setGraphic(null);
            return;
        }
        badge.setText(texto);
        badge.setTono(si ? siTono : noTono);
        setGraphic(badge);
    }
}
