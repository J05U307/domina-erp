package com.domina.erp.ui.componentes.basicos;

/** Color semántico de badges, toasts y tarjetas KPI. */
public enum Tono {
    NEUTRO, PRIMARIO, EXITO, ADVERTENCIA, PELIGRO, INFO;

    /** Sufijo CSS: {@code dm-badge--exito}. */
    public String css() {
        return name().toLowerCase();
    }
}
