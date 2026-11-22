package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.bloques.Paginador;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.componentes.tabla.OrigenServidor;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.Node;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

/**
 * Pantalla de listado: {@code EncabezadoPagina} (título, ícono, "Nuevo …")
 * → fila de KPIs (opcional) → {@code BarraFiltros} (búsqueda, estado, filtros
 * propios; recordada por página) → {@link TablaDatos} (crece) →
 * {@code Paginador} (solo origen servidor).
 *
 * <p>La subclase solo implementa {@link #configurar(ConfigLista)}; después de
 * construida la vista puede usar {@link #tabla()}, {@link #filtros()} y
 * {@link #encabezado()}. Atajos: {@code Ctrl+N} nuevo, {@code Ctrl+F}
 * búsqueda, {@code F5} recargar, {@code Alt+←/→} página (servidor).</p>
 *
 * <pre>{@code
 * @Component @Lazy
 * public class PantallaCategorias extends PantallaLista<CategoriaResponse> {
 *     private final CategoriaController ctrl;
 *     protected void configurar(ConfigLista<CategoriaResponse> c) {
 *         c.pagina(PaginaMenu.CATEGORIAS).icono(Iconos.CATEGORIA)
 *          .escritura(Roles.ADMINISTRADOR)
 *          .origenLocal(ctrl::listar)
 *          .busquedaPor(CategoriaResponse::nombre, CategoriaResponse::descripcion)
 *          .filtroEstado(CategoriaResponse::estado)
 *          .columnas(t -> t.texto("Nombre", CategoriaResponse::nombre).principal()
 *                          .estado("Estado", CategoriaResponse::estado))
 *          .accionPrincipal(AccionFila.editar(this::abrirFormulario))
 *          .acciones(AccionFila.cambiarEstadoPorId(CategoriaResponse::estado, CategoriaResponse::id, ctrl::cambiarEstado))
 *          .nuevo("Nueva categoría", () -> abrirFormulario(null))
 *          .vacio("Aún no hay categorías", "Crea la primera para organizar tus productos.");
 *     }
 * }
 * }</pre>
 */
public abstract class PantallaLista<T> extends PantallaBase {

    private ConfigLista<T> config;
    private EncabezadoPagina encabezado;
    private BarraFiltros filtros;
    private TablaDatos<T> tabla;
    private Paginador paginador;
    private FilaKpis<T> kpis;

    /** Declara la pantalla. Se llama una sola vez y no debe crear nodos. */
    protected abstract void configurar(ConfigLista<T> c);

    final ConfigLista<T> config() {
        if (config == null) {
            ConfigLista<T> c = new ConfigLista<>();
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
        ConfigLista<T> c = config();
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

        tabla = TablaDatos.<T>nueva().columnas(c.columnas())
                .accionPrincipal(c.accionPrincipal())
                .accionContextual(c.accionContextual())
                .sustantivo(c.singular(), c.plural())
                .vacio(c.icono() == null ? Iconos.INFO : c.icono(), c.tituloVacio(), c.textoVacio(),
                        Piezas.botonVacio(c));
        c.acciones().forEach(a -> tabla.acciones(a));
        if (c.escritura() != null) {
            tabla.escritura(c.escritura());
        }
        if (c.esServidor()) {
            tabla.origen(OrigenServidor.de(c.origenServidor()));
            paginador = new Paginador();
        } else {
            tabla.origen(OrigenLocal.de(c.origenLocal()));
            for (Function<T, String> f : c.busqueda()) {
                tabla.busquedaPor(f);
            }
            c.filtrosLocalesEfectivos().forEach(tabla::filtroLocal);
        }
        if (c.id() != null) {
            tabla.id(c.id());
        }
        if (c.alSeleccionarFila() != null) {
            tabla.alSeleccionarFila(c.alSeleccionarFila());
        }
        tabla.alCargar(this::alCargarDatos);

        Node nodoTabla = tabla.nodo();
        VBox.setVgrow(nodoTabla, Priority.ALWAYS);
        raiz.getChildren().add(nodoTabla);
        if (paginador != null) {
            raiz.getChildren().add(paginador);
        }
        tabla.conectar(filtros, paginador);
        cancelarAlOcultar(tabla::cancelar);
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

    // ===== Atajos =====

    @Override
    protected void buscar() {
        if (filtros != null) {
            filtros.enfocarBusqueda();
        }
    }

    @Override
    protected void refrescar() {
        if (tabla != null) {
            tabla.recargar();
        }
    }

    @Override
    protected void paginaAnterior() {
        if (paginador != null) {
            paginador.irAnterior();
        }
    }

    @Override
    protected void paginaSiguiente() {
        if (paginador != null) {
            paginador.irSiguiente();
        }
    }

    // ===== Para subclases =====

    /**
     * ¿El rol de la sesión puede escribir en esta pantalla? Para formularios
     * que se abren como "Ver" ({@code ModalFormulario.soloLectura(!puedeEscribir())}).
     */
    protected final boolean puedeEscribir() {
        return config().permiteEscribir();
    }

    /** Recarga y resalta la fila con ese id (tras guardar en un modal). */
    protected final void recargarYResaltar(Object id) {
        tabla.recargarYResaltarId(id);
    }

    protected final TablaDatos<T> tabla() {
        return tabla;
    }

    protected final BarraFiltros filtros() {
        return filtros;
    }

    protected final EncabezadoPagina encabezado() {
        return encabezado;
    }

    /** {@code null} si el origen es local. */
    protected final Paginador paginador() {
        return paginador;
    }

    /** {@code null} si no se configuraron KPIs. */
    protected final FilaKpis<T> kpis() {
        return kpis;
    }
}
