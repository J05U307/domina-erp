package com.domina.erp.ui.componentes.basicos;

import com.domina.erp.ui.tema.Iconos;
import javafx.scene.control.Label;
import org.kordamp.ikonli.Ikon;

/**
 * Pastilla de texto con color semántico.
 *
 * <pre>{@code
 * Badge.de("Bajo stock", Tono.ADVERTENCIA);
 * Badge.de("Activo", Tono.EXITO, Iconos.EXITO);
 * }</pre>
 */
public class Badge extends Label {

    private Tono tono;

    protected Badge(String texto, Tono tono, Ikon icono) {
        super(texto);
        getStyleClass().add("dm-badge");
        setTono(tono);
        if (icono != null) {
            setGraphic(Iconos.crear(icono, 12));
        }
        setMinWidth(USE_PREF_SIZE);
    }

    public static Badge de(String texto, Tono tono) {
        return new Badge(texto, tono, null);
    }

    public static Badge de(String texto, Tono tono, Ikon icono) {
        return new Badge(texto, tono, icono);
    }

    public void setTono(Tono nuevo) {
        if (tono != null) {
            getStyleClass().remove("dm-badge--" + tono.css());
        }
        tono = nuevo == null ? Tono.NEUTRO : nuevo;
        getStyleClass().add("dm-badge--" + tono.css());
    }

    public Tono getTono() {
        return tono;
    }
}
