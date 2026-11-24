package com.domina.erp.ui.modulos.catalogo;

import com.domina.erp.catalogo.controller.CategoriaController;
import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.CategoriaResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Categorías del catálogo (doc 12 · 09-4 tarea 3.1; HU CAT-01, CAT-02).
 * Pantalla de referencia de la Fase 3: lista local, editar en modal,
 * "Ver productos" filtrado y activar/desactivar con deshacer.
 * Lectura: ADMINISTRADOR, CAJERO, COMPRAS, ALMACEN; escritura: ADMINISTRADOR.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.CATEGORIAS)
public class PantallaCategorias extends PantallaLista<CategoriaResponse> {

    private final CategoriaController categorias;
    private final Navegador navegador;

    public PantallaCategorias(CategoriaController categorias, Navegador navegador) {
        this.categorias = categorias;
        this.navegador = navegador;
    }

    @Override
    protected void configurar(ConfigLista<CategoriaResponse> c) {
        c.pagina(PaginaMenu.CATEGORIAS).icono(Iconos.CATEGORIA)
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(categorias::listar)
         .busquedaPor(CategoriaResponse::nombre, CategoriaResponse::descripcion)
         .filtroEstado(CategoriaResponse::estado)
         .columnas(t -> t
             .texto("Nombre", CategoriaResponse::nombre).principal()
             .texto("Descripción", CategoriaResponse::descripcion).secundaria().prioridad(2)
             .estado("Estado", CategoriaResponse::estado))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .accionContextual(navegador.accionIr("Ver productos", Iconos.PRODUCTO, PaginaMenu.PRODUCTOS,
                 (CategoriaResponse x) -> FiltroInicial.categoria(x.id())))
         .acciones(AccionFila.cambiarEstadoPorId(CategoriaResponse::estado, CategoriaResponse::id,
                 categorias::cambiarEstado).nombrando(CategoriaResponse::nombre))
         .nuevo("Nueva categoría", () -> abrirFormulario(null))
         .vacio("Aún no hay categorías", "Crea la primera para organizar tus productos.")
         .sustantivo("categoría", "categorías").id(CategoriaResponse::id);
    }

    /** Crear ({@code x == null}), editar o ver (rol de solo lectura). */
    private void abrirFormulario(CategoriaResponse x) {
        boolean escribe = puedeEscribir();
        String titulo = x == null ? "Nueva categoría" : escribe ? "Editar categoría" : "Categoría";
        ModalFormulario.<CategoriaRequest, CategoriaResponse>nuevo(titulo)
            .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().max(100).valor(x, CategoriaResponse::nombre),
                   CampoFormulario.area("descripcion", "Descripción").max(250).valor(x, CategoriaResponse::descripcion))
            .construir(v -> new CategoriaRequest(v.texto("nombre"), v.textoONulo("descripcion")))
            .guardar(req -> x == null ? categorias.crear(req) : categorias.actualizar(x.id(), req))
            .guardarYCrearOtro(x == null, "Guardar y crear otra")
            .soloLectura(!escribe)
            .exito(r -> "Categoría guardada: " + r.nombre())
            .alGuardar(r -> recargarYResaltar(r.id()))
            .abrir();
    }
}
