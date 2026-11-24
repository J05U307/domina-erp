package com.domina.erp.ui.componentes.tabla;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BotonesFilaTest {

    private record Compra(String numero, boolean borrador, Estado estado) {
    }

    private static final Compra BORRADOR = new Compra("C-1", true, Estado.ACTIVO);
    private static final Compra CONFIRMADA = new Compra("C-2", false, Estado.ACTIVO);

    private final AccionFila<Compra> editar = AccionFila.editar(c -> { });
    private final AccionFila<Compra> confirmar = AccionFila.<Compra>nueva("Confirmar", Iconos.CHECK)
            .visibleSi(Compra::borrador);
    private final AccionFila<Compra> anular = AccionFila.<Compra>nueva("Anular", Iconos.ELIMINAR)
            .tipo(TipoAccion.PELIGRO).requiereEscritura();
    private final AccionFila<Compra> estado = AccionFila.cambiarEstado(Compra::estado, (c, e) -> null);
    private final AccionFila<Compra> kardex = AccionFila.<Compra>nueva("Kardex", Iconos.KARDEX).roles("ALMACEN");

    @Test
    void repartePrincipalContextualYMenu() {
        ConjuntoAcciones<Compra> c = ConjuntoAcciones.resolver(editar, confirmar, List.of(anular, estado),
                true, r -> true);
        BotonesFila<Compra> b = c.paraFila(BORRADOR);

        assertThat(b.principal().texto(BORRADOR)).isEqualTo("Editar");
        assertThat(b.contextual().texto(BORRADOR)).isEqualTo("Confirmar");
        assertThat(b.menu()).extracting(a -> a.texto(BORRADOR)).containsExactly("Desactivar", "Anular");
        assertThat(b.todas()).hasSize(4);
        assertThat(c.huecos()).isEqualTo(3);
    }

    @Test
    void contextualSeOcultaPorFila() {
        ConjuntoAcciones<Compra> c = ConjuntoAcciones.resolver(editar, confirmar, List.of(), true, r -> true);
        BotonesFila<Compra> b = c.paraFila(CONFIRMADA);

        assertThat(b.contextual()).isNull();
        assertThat(b.todas()).hasSize(1);
    }

    @Test
    void soloLecturaConvierteEditarEnVerYOcultaEscritura() {
        ConjuntoAcciones<Compra> c = ConjuntoAcciones.resolver(editar, null, List.of(anular, estado),
                false, r -> true);
        BotonesFila<Compra> b = c.paraFila(BORRADOR);

        assertThat(b.principal().texto(BORRADOR)).isEqualTo("Ver");
        assertThat(b.menu()).isEmpty();
        assertThat(c.huecos()).isEqualTo(1);
    }

    @Test
    void sinPermisoDeRolNoHayAccionesNiColumna() {
        ConjuntoAcciones<Compra> c = ConjuntoAcciones.resolver(null, kardex, List.of(), true, r -> r.length == 0);

        assertThat(c.vacio()).isTrue();
        assertThat(c.huecos()).isZero();
        assertThat(c.paraFila(BORRADOR).vacio()).isTrue();
    }

    @Test
    void suprEncuentraCambiarEstado() {
        ConjuntoAcciones<Compra> c = ConjuntoAcciones.resolver(editar, null, List.of(estado), true, r -> true);

        assertThat(c.paraFila(BORRADOR).conAtajo(KeyCode.DELETE)).containsSame(estado);
        assertThat(c.paraFila(BORRADOR).conAtajo(KeyCode.F2)).isEmpty();
    }
}
