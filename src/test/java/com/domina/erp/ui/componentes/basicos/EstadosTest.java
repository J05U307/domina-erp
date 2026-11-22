package com.domina.erp.ui.componentes.basicos;

import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.shared.enums.Estado;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EstadosTest {

    /** Enum no registrado: debe caer en el texto legible con tono neutro. */
    private enum Prueba {
        VALOR_RARO
    }

    @Test
    void estadoActivoEstaRegistrado() {
        Estados.Presentacion p = Estados.presentacion(Estado.ACTIVO);

        assertThat(p.texto()).isEqualTo("Activo");
        assertThat(p.tono()).isEqualTo(Tono.EXITO);
    }

    @Test
    void mermaEstaRegistrada() {
        Estados.Presentacion p = Estados.presentacion(TipoMovimiento.MERMA);

        assertThat(p.texto()).isEqualTo("Merma");
        assertThat(p.tono()).isEqualTo(Tono.PELIGRO);
    }

    @Test
    void enumNoRegistradoUsaTextoLegibleYNeutro() {
        Estados.Presentacion p = Estados.presentacion(Prueba.VALOR_RARO);

        assertThat(p.texto()).isEqualTo("Valor raro");
        assertThat(p.tono()).isEqualTo(Tono.NEUTRO);
        assertThat(p.icono()).isNull();
    }

    @Test
    void nullDevuelveTextoVacio() {
        assertThat(Estados.texto(null)).isEmpty();
        assertThat(Estados.presentacion(null).tono()).isEqualTo(Tono.NEUTRO);
    }
}
