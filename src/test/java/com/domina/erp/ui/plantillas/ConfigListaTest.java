package com.domina.erp.ui.plantillas;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.BiPredicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfigListaTest {

    record Fila(Long id, String nombre, Estado estado) { }

    private static ConfigLista<Fila> minima() {
        ConfigLista<Fila> c = new ConfigLista<>();
        c.origenLocal(List::of).columnas(t -> { });
        return c;
    }

    @Test
    void elTituloSaleDeLaPaginaSiNoSeIndica() {
        ConfigLista<Fila> c = minima().pagina(PaginaMenu.CATEGORIAS);
        assertThat(c.tituloEfectivo()).isEqualTo("Categorías");
        assertThat(c.titulo("Mis categorías").tituloEfectivo()).isEqualTo("Mis categorías");
        assertThat(c.idRecordar(ConfigListaTest.class)).isEqualTo("CATEGORIAS");
    }

    @Test
    void sinPaginaRecuerdaFiltrosPorLaClase() {
        assertThat(minima().idRecordar(ConfigListaTest.class)).isEqualTo(ConfigListaTest.class.getName());
        assertThat(minima().tituloEfectivo()).isEmpty();
    }

    @Test
    void textosPorDefectoUsanElSustantivo() {
        ConfigLista<Fila> c = minima().sustantivo("categoría", "categorías");
        assertThat(c.placeholderEfectivo()).isEqualTo("Buscar categorías…");
        assertThat(c.tituloVacio()).isEqualTo("Aún no hay categorías");
        assertThat(c.vacio("Vacío", "Crea una").tituloVacio()).isEqualTo("Vacío");
    }

    @Test
    void escrituraSinLlamarNoRestringe() {
        ConfigLista<Fila> c = minima();
        assertThat(c.escritura()).isNull();
        assertThat(c.rolesNuevo()).isEmpty();
        c.escritura(Roles.ADMINISTRADOR);
        assertThat(c.escritura()).containsExactly(Roles.ADMINISTRADOR);
        assertThat(c.rolesNuevo()).containsExactly(Roles.ADMINISTRADOR);
    }

    @Test
    void filtroEstadoAgregaElFiltroLocalPorEstado() {
        ConfigLista<Fila> c = minima().filtroEstado(Fila::estado);
        BiPredicate<Fila, Object> f = c.filtrosLocalesEfectivos().get(ConfigColeccion.CLAVE_ESTADO);
        Fila activa = new Fila(1L, "A", Estado.ACTIVO);
        assertThat(f.test(activa, Estado.ACTIVO)).isTrue();
        assertThat(f.test(activa, Estado.INACTIVO)).isFalse();
    }

    @Test
    void unFiltroLocalPropioDeEstadoNoSeReemplaza() {
        ConfigLista<Fila> c = minima().filtroLocal("estado", (x, v) -> true).filtroEstado(Fila::estado);
        assertThat(c.filtrosLocalesEfectivos().get("estado").test(new Fila(1L, "A", Estado.ACTIVO), Estado.INACTIVO))
                .isTrue();
    }

    @Test
    void validarExigeUnSoloOrigenYColumnas() {
        assertThatThrownBy(() -> new ConfigLista<Fila>().columnas(t -> { }).validar())
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("origen");
        assertThatThrownBy(() -> minima().origenServidor((f, p) -> Page.empty()).validar())
                .hasMessageContaining("no ambos");
        assertThatThrownBy(() -> new ConfigLista<Fila>().origenLocal(List::of).validar())
                .hasMessageContaining("columnas");
        ConfigLista<Fila> servidor = new ConfigLista<Fila>().origenServidor((f, p) -> Page.empty()).columnas(t -> { });
        servidor.validar();
        assertThat(servidor.esServidor()).isTrue();
    }

    @Test
    void accionesNulasSeIgnoran() {
        ConfigLista<Fila> c = minima().acciones(null, null);
        assertThat(c.acciones()).isEmpty();
    }

    @Test
    void contarSiCuentaLosQueCumplen() {
        List<Fila> filas = List.of(new Fila(1L, "A", Estado.ACTIVO), new Fila(2L, "B", Estado.INACTIVO));
        assertThat(FilaKpis.contarSi(filas, f -> f.estado() == Estado.INACTIVO)).isEqualTo(1);
        assertThat(FilaKpis.<Fila>contarSi(null, f -> true)).isZero();
    }

    @Test
    void tarjetasExigenComoDibujarLaTarjeta() {
        ConfigTarjetas<Fila> t = new ConfigTarjetas<Fila>().origenLocal(List::of);
        assertThatThrownBy(t::validar).hasMessageContaining("porDefecto");
        t.porDefecto(null, Fila::nombre, null, Fila::estado).validar();
        assertThat(t.usaPorDefecto()).isTrue();
    }
}
