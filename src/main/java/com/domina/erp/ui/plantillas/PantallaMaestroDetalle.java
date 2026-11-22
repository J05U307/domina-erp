package com.domina.erp.ui.plantillas;

import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.complejos.VistaMaestroDetalle;
import javafx.scene.Node;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/**
 * Encabezado + {@link VistaMaestroDetalle} (lista con buscador a la izquierda
 * y detalle a la derecha). La subclase configura la vista y, si quiere, el
 * encabezado (p. ej. {@link #botonNuevo}); la plantilla hace la primera carga,
 * cancela al ocultar, recarga con {@code F5} (conservando la selección) y
 * enfoca el buscador con {@code Ctrl+F}.
 *
 * <pre>{@code
 * public class PantallaProductos extends PantallaMaestroDetalle<ProductoResponse> {
 *     public PaginaMenu pagina() { return PaginaMenu.PRODUCTOS; }
 *     protected void configurar(VistaMaestroDetalle<ProductoResponse> v, EncabezadoPagina e) {
 *         v.celda(this::celda).id(ProductoResponse::id)
 *          .busquedaPor(ProductoResponse::nombre)
 *          .origenLocal(ctrl::listar)
 *          .detalle(p -> new FichaProducto(p).nodo());
 *         botonNuevo(e, "Nuevo producto", () -> abrir(null), Roles.ADMINISTRADOR);
 *     }
 * }
 * }</pre>
 */
public abstract class PantallaMaestroDetalle<M> extends PantallaBase {

    private EncabezadoPagina encabezado;
    private VistaMaestroDetalle<M> maestro;

    /** Configura la vista (celda, origen, detalle…) y el encabezado. No llamar a {@code recargar}. */
    protected abstract void configurar(VistaMaestroDetalle<M> vista, EncabezadoPagina encabezado);

    /** Subtítulo del encabezado ({@code null} = sin subtítulo). */
    protected String subtitulo() {
        return null;
    }

    /** Ícono junto al título ({@code null} = sin ícono). */
    protected Ikon icono() {
        return null;
    }

    @Override
    protected Node construir() {
        encabezado = Piezas.encabezado(titulo(), subtitulo(), icono());
        maestro = new VistaMaestroDetalle<>();
        configurar(maestro, encabezado);
        Node nodo = maestro.nodo();
        nodo.getStyleClass().add("dm-pagina__maestro-detalle");
        VBox.setVgrow(nodo, Priority.ALWAYS);
        VBox raiz = Piezas.raiz(encabezado, nodo);
        maestro.recargar();
        cancelarAlOcultar(maestro::cancelar);
        return raiz;
    }

    @Override
    protected void buscar() {
        if (maestro != null) {
            maestro.campoBusqueda().enfocar();
        }
    }

    @Override
    protected void refrescar() {
        if (maestro != null) {
            maestro.recargar();
        }
    }

    protected final VistaMaestroDetalle<M> maestro() {
        return maestro;
    }

    protected final EncabezadoPagina encabezado() {
        return encabezado;
    }
}
