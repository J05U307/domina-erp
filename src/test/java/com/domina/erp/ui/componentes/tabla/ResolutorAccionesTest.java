package com.domina.erp.ui.componentes.tabla;

import com.domina.erp.ui.tema.Iconos;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class ResolutorAccionesTest {

    private record Fila(String nombre, boolean activo) {
    }

    private static final Fila FILA = new Fila("Harina", true);

    @Test
    void editarSinEscrituraSeConvierteEnVer() {
        AccionFila<Fila> editar = AccionFila.<Fila>editar(f -> { });

        assertThat(editar.resolver(false).texto(FILA)).isEqualTo("Ver");
        assertThat(editar.resolver(true).texto(FILA)).isEqualTo("Editar");
    }

    @Test
    void accionConRolSeOcultaSiPredicadoNoPermite() {
        AccionFila<Fila> kardex = AccionFila.<Fila>nueva("Kardex", Iconos.OJO).roles("ALMACEN");
        List<AccionFila<Fila>> todas = List.of(kardex);

        assertThat(ResolutorAcciones.porPermiso(todas, true, roles -> false)).isEmpty();
        assertThat(ResolutorAcciones.porPermiso(todas, true, roles -> true)).hasSize(1);
    }

    @Test
    void predicadoRecibeLosRolesDeLaAccion() {
        AccionFila<Fila> kardex = AccionFila.<Fila>nueva("Kardex", Iconos.OJO).roles("ALMACEN");
        AtomicReference<String[]> recibidos = new AtomicReference<>();

        ResolutorAcciones.porPermiso(List.of(kardex), true, roles -> {
            recibidos.set(roles);
            return true;
        });

        assertThat(Arrays.asList(recibidos.get())).containsExactly("ALMACEN");
    }

    @Test
    void paraFilaRespetaVisibleSi() {
        AccionFila<Fila> desactivar = AccionFila.<Fila>nueva("Desactivar", Iconos.DESACTIVAR)
                .visibleSi(Fila::activo);
        AccionFila<Fila> ver = AccionFila.<Fila>nueva("Ver", Iconos.OJO);
        List<AccionFila<Fila>> aplicables = List.of(desactivar, ver);

        assertThat(ResolutorAcciones.paraFila(aplicables, FILA))
                .extracting(a -> a.texto(FILA))
                .containsExactly("Desactivar", "Ver");

        Fila inactiva = new Fila("Sal", false);
        assertThat(ResolutorAcciones.paraFila(aplicables, inactiva))
                .extracting(a -> a.texto(inactiva))
                .containsExactly("Ver");
    }

    @Test
    void ordenMenuDejaLasPeligrosasAlFinal() {
        AccionFila<Fila> eliminar = AccionFila.<Fila>nueva("Eliminar", Iconos.ELIMINAR)
                .tipo(TipoAccion.PELIGRO);
        AccionFila<Fila> editar = AccionFila.<Fila>nueva("Editar", Iconos.EDITAR);
        AccionFila<Fila> ver = AccionFila.<Fila>nueva("Ver", Iconos.OJO);

        List<AccionFila<Fila>> orden = ResolutorAcciones.ordenMenu(List.of(eliminar, editar, ver));

        assertThat(orden)
                .extracting(a -> a.texto(FILA))
                .containsExactly("Editar", "Ver", "Eliminar");
    }
}
