package com.domina.erp.ui.componentes.basicos;

/**
 * Badge de un enum de estado/tipo según {@link Estados}.
 *
 * <pre>{@code
 * EstadoBadge.de(Estado.ACTIVO);          // verde "Activo"
 * EstadoBadge.de(TipoMovimiento.MERMA);   // rojo "Merma"
 * }</pre>
 */
public final class EstadoBadge extends Badge {

    private EstadoBadge(Estados.Presentacion p) {
        super(p.texto(), p.tono(), p.icono());
        getStyleClass().add("dm-estado-badge");
    }

    public static EstadoBadge de(Enum<?> valor) {
        return new EstadoBadge(Estados.presentacion(valor));
    }

    /** Cambia el valor mostrado (el color cambia con transición CSS). */
    public void mostrar(Enum<?> valor) {
        Estados.Presentacion p = Estados.presentacion(valor);
        setText(p.texto());
        setTono(p.tono());
        setGraphic(p.icono() == null ? null : com.domina.erp.ui.tema.Iconos.crear(p.icono(), 12));
    }
}
