package com.domina.erp.ui.componentes.bloques;

import com.domina.erp.shared.exception.DetalleError;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MapeoErroresTest {

    @Test
    void campoConocidoVaAlCampo() {
        var r = MapeoErrores.resolver(
                List.of(new DetalleError("nombre", "es obligatorio")),
                Set.of("nombre"), Map.of());

        assertThat(r.porCampo()).containsExactly(Map.entry("nombre", "es obligatorio"));
        assertThat(r.generales()).isEmpty();
    }

    @Test
    void aliasLlevaAlCampoDelFormulario() {
        var r = MapeoErrores.resolver(
                List.of(new DetalleError("idUnidadBase", "no existe")),
                Set.of("unidad"), Map.of("idUnidadBase", "unidad"));

        assertThat(r.porCampo()).containsExactly(Map.entry("unidad", "no existe"));
    }

    @Test
    void rutaConPuntoUsaElUltimoSegmento() {
        var r = MapeoErrores.resolver(
                List.of(new DetalleError("detalles[0].cantidad", "debe ser positiva")),
                Set.of("cantidad"), Map.of());

        assertThat(r.porCampo()).containsExactly(Map.entry("cantidad", "debe ser positiva"));
        assertThat(r.generales()).isEmpty();
    }

    @Test
    void campoDesconocidoVaAGeneralesConNombreDelCampo() {
        var r = MapeoErrores.resolver(
                List.of(new DetalleError("precio", "negativo")),
                Set.of("nombre"), Map.of());

        assertThat(r.porCampo()).isEmpty();
        assertThat(r.generales()).containsExactly("precio: negativo");
    }

    @Test
    void sinCampoVaAGeneralesSoloConMensaje() {
        var r = MapeoErrores.resolver(
                List.of(new DetalleError(null, "Error general")),
                Set.of("nombre"), Map.of());

        assertThat(r.porCampo()).isEmpty();
        assertThat(r.generales()).containsExactly("Error general");
    }

    @Test
    void dosErroresDelMismoCampoQuedaElPrimero() {
        var r = MapeoErrores.resolver(
                List.of(new DetalleError("nombre", "primero"), new DetalleError("nombre", "segundo")),
                Set.of("nombre"), Map.of());

        assertThat(r.porCampo()).containsExactly(Map.entry("nombre", "primero"));
    }

    @Test
    void sinDetallesEsVacio() {
        assertThat(MapeoErrores.resolver(null, Set.of("nombre"), Map.of()).vacio()).isTrue();
        assertThat(MapeoErrores.resolver(List.of(), Set.of("nombre"), Map.of()).vacio()).isTrue();
    }
}
