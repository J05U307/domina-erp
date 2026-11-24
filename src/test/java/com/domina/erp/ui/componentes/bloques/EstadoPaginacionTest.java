package com.domina.erp.ui.componentes.bloques;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import static org.assertj.core.api.Assertions.assertThat;

class EstadoPaginacionTest {

    // Guion en-dash (U+2013), no guion normal.
    private static final String GUION = "–";

    @Test
    void textoPrimeraPagina() {
        assertThat(new EstadoPaginacion(0, 20, 134).texto()).isEqualTo("1" + GUION + "20 de 134");
    }

    @Test
    void textoUltimaPagina() {
        assertThat(new EstadoPaginacion(6, 20, 134).texto()).isEqualTo("121" + GUION + "134 de 134");
    }

    @Test
    void textoSinResultados() {
        assertThat(new EstadoPaginacion(0, 20, 0).texto()).isEqualTo("0 resultados");
    }

    @Test
    void hayAnteriorYSiguiente() {
        EstadoPaginacion primera = new EstadoPaginacion(0, 20, 134);
        EstadoPaginacion ultima = new EstadoPaginacion(6, 20, 134);
        assertThat(primera.hayAnterior()).isFalse();
        assertThat(primera.haySiguiente()).isTrue();
        assertThat(ultima.hayAnterior()).isTrue();
        assertThat(ultima.haySiguiente()).isFalse();
    }

    @Test
    void navegacionNoSaleDelRango() {
        EstadoPaginacion ultima = new EstadoPaginacion(6, 20, 134);
        assertThat(ultima.siguiente()).isEqualTo(ultima);
        assertThat(new EstadoPaginacion(0, 20, 134).anterior().pagina()).isZero();
        assertThat(ultima.anterior().pagina()).isEqualTo(5);
    }

    @Test
    void conTamanoVuelveAPaginaCero() {
        EstadoPaginacion e = new EstadoPaginacion(3, 20, 134).conTamano(50);
        assertThat(e.pagina()).isZero();
        assertThat(e.tamano()).isEqualTo(50);
        assertThat(e.total()).isEqualTo(134);
    }

    @Test
    void conTotalAjustaPaginaFueraDeRango() {
        EstadoPaginacion e = new EstadoPaginacion(5, 20, 134).conTotal(50);
        assertThat(e.totalPaginas()).isEqualTo(3);
        assertThat(e.pagina()).isEqualTo(2);
        assertThat(e.total()).isEqualTo(50);
    }

    @Test
    void conTotalCeroDejaPaginaCero() {
        assertThat(new EstadoPaginacion(5, 20, 134).conTotal(0).pagina()).isZero();
    }

    @Test
    void toPageableUsaPaginaYTamano() {
        Pageable p = new EstadoPaginacion(2, 20, 134).toPageable();
        assertThat(p.getPageNumber()).isEqualTo(2);
        assertThat(p.getPageSize()).isEqualTo(20);
    }
}
