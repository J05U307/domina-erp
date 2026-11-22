package com.domina.erp.ui.shell;

/**
 * Pantalla que puede abrirse con un parámetro (p. ej. Movimientos filtrado
 * por insumo, Mermas con el insumo ya elegido). El {@code Navegador} llama a
 * {@link #aplicarParametro} después de {@code vista()} y antes de
 * {@code alMostrar()}.
 *
 * <pre>{@code
 * public class PantallaMermas extends PantallaOperacion<MovimientoResponse>
 *         implements ConParametro<Long> {
 *     public void aplicarParametro(Long idInsumo) { formulario().campo("insumo").setValor(...); }
 * }
 * }</pre>
 *
 * @param <P> tipo del parámetro
 */
public interface ConParametro<P> {

    void aplicarParametro(P parametro);
}
