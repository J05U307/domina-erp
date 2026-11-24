package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.complejos.ListaTarjetas;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.Node;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

/**
 * Pantalla de catálogo pequeño en tarjetas (roles, unidades, medios de pago):
 * igual que {@link PantallaLista} pero con {@link ListaTarjetas} (solo origen
 * local) y secciones con {@link ConfigTarjetas#agruparPor}.
 *
 * <pre>{@code
 * public class PantallaUnidades extends PantallaTarjetas<UnidadMedidaResponse> {
 *     protected void configurar(ConfigTarjetas<UnidadMedidaResponse> c) {
 *         c.pagina(PaginaMenu.UNIDADES).escritura(Roles.ADMINISTRADOR)
 *          .origenLocal(ctrl::listar)
 *          .porDefecto(u -> Iconos.UNIDAD, UnidadMedidaResponse::nombre, UnidadMedidaResponse::simbolo,
 *                      UnidadMedidaResponse::estado)
 *          .agruparPor(u -> Estados.texto(u.magnitud()))
 *          .accionPrincipal(AccionFila.editar(this::abrir))
 *          .nuevo("Nueva unidad", () -> abrir(null));
 *     }
 * }
 * }</pre>
 */
public abstract class PantallaTarjetas<T> extends PantallaBase {

    private ConfigTarjetas<T> config;
    private EncabezadoPagina encabezado;
    private BarraFiltros filtros;
    private ListaTarjetas<T> lista;
    private FilaKpis<T> kpis;

    /** Declara la pantalla. Se llama una sola vez y no debe crear nodos. */
    protected abstract void configurar(ConfigTarjetas<T> c);

    final ConfigTarjetas<T> config() {
        if (config == null) {
            ConfigTarjetas<T> c = new ConfigTarjetas<>();
            configurar(c);
            c.validar();
            config = c;
        }
        return config;
    }

    @Override
    public PaginaMenu pagina() {
        return config().pagina();
    }

    @Override
    protected String titulo() {
        return config().tituloEfectivo();
    }

    @Override
    protected Node construir() {
        ConfigTarjetas<T> c = config();
        encabezado = Piezas.encabezado(c.tituloEfectivo(), c.subtitulo(), c.icono());
        if (c.accionNuevo() != null) {
            botonNuevo(encabezado, c.textoNuevo(), c.accionNuevo(), c.rolesNuevo());
        }
        VBox raiz = Piezas.raiz(encabezado);
        if (c.kpis() != null) {
            kpis = new FilaKpis<>();
            c.kpis().accept(kpis);
            raiz.getChildren().add(kpis.nodo());
        }
        filtros = Piezas.barra(c, getClass());
        raiz.getChildren().add(filtros.nodo());

        lista = ListaTarjetas.<T>nueva()
                .accionPrincipal(c.accionPrincipal())
                .accionContextual(c.accionContextual())
                .sustantivo(c.singular(), c.plural())
                .origen(OrigenLocal.de(c.origenLocal()))
                .vacio(c.icono() == null ? Iconos.INFO : c.icono(), c.tituloVacio(), c.textoVacio(),
                        Piezas.botonVacio(c));
        c.acciones().forEach(a -> lista.acciones(a));
        // Primero la búsqueda explícita: porDefecto solo agrega título/subtítulo si no hay ninguna.
        for (Function<T, String> f : c.busqueda()) {
            lista.busquedaPor(f);
        }
        if (c.tarjeta() != null) {
            lista.tarjeta(c.tarjeta());
        } else {
            lista.porDefecto(c.iconoTarjeta(), c.tituloTarjeta(), c.subtituloTarjeta(), c.estadoTarjeta());
        }
        if (c.inactivaSi() != null) {
            lista.inactivaSi(c.inactivaSi());
        }
        if (c.grupo() != null) {
            lista.agruparPor(c.grupo());
        }
        if (c.ordenGrupos() != null) {
            lista.ordenGrupos(c.ordenGrupos());
        }
        if (c.orden() != null) {
            lista.ordenarPor(c.orden());
        }
        if (c.escritura() != null) {
            lista.escritura(c.escritura());
        }
        c.filtrosLocalesEfectivos().forEach(lista::filtroLocal);
        if (c.id() != null) {
            lista.id(c.id());
        }
        if (c.alSeleccionar() != null) {
            lista.alSeleccionar(c.alSeleccionar());
        }
        lista.alCargar(this::alCargarDatos);

        Node nodoLista = lista.nodo();
        VBox.setVgrow(nodoLista, Priority.ALWAYS);
        raiz.getChildren().add(nodoLista);
        lista.conectar(filtros);
        cancelarAlOcultar(lista::cancelar);
        return raiz;
    }

    private void alCargarDatos(List<T> datos) {
        if (kpis != null) {
            kpis.actualizar(datos);
        }
        if (config.alCargar() != null) {
            config.alCargar().accept(datos);
        }
    }

    @Override
    protected void buscar() {
        if (filtros != null) {
            filtros.enfocarBusqueda();
        }
    }

    @Override
    protected void refrescar() {
        if (lista != null) {
            lista.recargar();
        }
    }

    /**
     * ¿El rol de la sesión puede escribir en esta pantalla? Para formularios
     * que se abren como "Ver" ({@code ModalFormulario.soloLectura(!puedeEscribir())}).
     */
    protected final boolean puedeEscribir() {
        return config().permiteEscribir();
    }

    /** Recarga y resalta la tarjeta con ese id (tras guardar en un modal). */
    protected final void recargarYResaltar(Object id) {
        lista.recargarYResaltarId(id);
    }

    protected final ListaTarjetas<T> lista() {
        return lista;
    }

    protected final BarraFiltros filtros() {
        return filtros;
    }

    protected final EncabezadoPagina encabezado() {
        return encabezado;
    }

    protected final FilaKpis<T> kpis() {
        return kpis;
    }
}
