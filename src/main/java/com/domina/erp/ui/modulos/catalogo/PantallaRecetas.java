package com.domina.erp.ui.modulos.catalogo;

import com.domina.erp.catalogo.controller.ProductoController;
import com.domina.erp.catalogo.controller.RecetaController;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.overlays.Drawer;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Recetas de las variantes PREPARADAS (doc 12 · 09-4 tarea 3.8; HU CAT-09,
 * CAT-10). Acceso directo a lo mismo que la pestaña "Receta" de Productos:
 * "Editar receta" abre un drawer con {@link EditorReceta}.
 *
 * <p>"Solo sin receta" se activa sola en la primera carga si hay alguna
 * variante sin receta; si tras guardar ya no queda ninguna, se apaga sola.
 * <b>Desvío:</b> el filtro por categoría del doc 06 no se incluye porque
 * {@code VarianteResponse} no trae la categoría. Solo ADMINISTRADOR.</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.RECETAS)
public class PantallaRecetas extends PantallaLista<VarianteResponse> {

    private static final String SIN_RECETA = "sinReceta";

    private final ProductoController productos;
    private final RecetaController recetas;
    private final InsumoController insumos;
    private boolean filtroInicialAplicado;
    private boolean trasGuardar;

    public PantallaRecetas(ProductoController productos, RecetaController recetas, InsumoController insumos) {
        this.productos = productos;
        this.recetas = recetas;
        this.insumos = insumos;
    }

    @Override
    protected void configurar(ConfigLista<VarianteResponse> c) {
        c.pagina(PaginaMenu.RECETAS).icono(Iconos.RECETA)
         .subtitulo("Insumos y cantidades de cada variante preparada; sin receta no se puede vender.")
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(productos::listarVariantesPreparadas)
         .busquedaPor(VarianteResponse::productoNombre, VarianteResponse::nombre)
         .placeholderBusqueda("Buscar producto o variante…")
         .filtros(b -> b.check(SIN_RECETA, "Solo sin receta"))
         .filtroLocal(SIN_RECETA, (v, activo) -> !Boolean.TRUE.equals(activo) || !v.vendible())
         .columnas(t -> t
             .texto("Producto", VarianteResponse::productoNombre)
             .texto("Variante", VarianteResponse::nombre).principal()
             .moneda("Precio", VarianteResponse::precio).prioridad(2)
             .booleano("Vendible", VarianteResponse::vendible, "Vendible", Tono.EXITO, "Sin receta", Tono.ADVERTENCIA))
         .accionPrincipal(AccionFila.<VarianteResponse>nueva("Editar receta", Iconos.RECETA)
             .requiereEscritura().ejecutar(this::abrirReceta))
         .alCargar(this::alCargar)
         .vacio("Aún no hay variantes preparadas",
                "Crea productos de tipo Preparado y sus variantes en Productos y variantes.")
         .sustantivo("variante", "variantes").id(VarianteResponse::id);
    }

    @Override
    protected javafx.scene.Node construir() {
        javafx.scene.Node raiz = super.construir();
        // La tabla mide sus filas (la mínima de TablaDatos deja hueco con pocas variantes).
        ((javafx.scene.layout.Region) tabla().nodo()).setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        return raiz;
    }

    private void alCargar(List<VarianteResponse> datos) {
        boolean haySin = LogicaCatalogo.haySinReceta(datos);
        if (!filtroInicialAplicado) {
            filtroInicialAplicado = true;
            if (haySin) {
                filtros().aplicar(SIN_RECETA, Boolean.TRUE);
            }
        } else if (trasGuardar && !haySin && filtros().valores().activo(SIN_RECETA)) {
            filtros().aplicar(SIN_RECETA, Boolean.FALSE);
        }
        trasGuardar = false;
    }

    private void abrirReceta(VarianteResponse v) {
        EditorReceta editor = new EditorReceta(recetas, insumos).sinAccionesPropias();
        Boton cerrar = Boton.fantasma("Cancelar");
        Drawer drawer = Drawer.nuevo("Receta · " + LogicaCatalogo.nombreCompleto(v))
                .subtitulo("Precio " + Formato.moneda(v.precio()) + (v.vendible() ? " · Vendible" : " · Sin receta"))
                .contenido(editor.nodo())
                .pie(cerrar, editor.botonGuardar())
                .focoInicial(editor::enfocar);
        // Cerrar con cambios: Guardar (y cerrar) / Descartar / Seguir editando.
        drawer.antesDeCerrar(editor::confirmarSalida).alCerrar(editor::cancelar);
        cerrar.alPulsar(() -> editor.confirmarSalida(drawer::cerrar));
        editor.alGuardar(r -> {
            trasGuardar = true;
            recargarYResaltar(v.id());
            drawer.cerrar();
        });
        drawer.abrir();
        editor.cargar(v);
    }
}
