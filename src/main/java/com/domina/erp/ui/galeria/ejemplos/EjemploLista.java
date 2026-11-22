package com.domina.erp.ui.galeria.ejemplos;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.tema.Iconos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** {@code PantallaLista} al estilo de {@code PantallaCategorias} (doc 05 §7), con datos en memoria. */
public class EjemploLista extends PantallaLista<EjemploLista.Categoria> {

    public record Categoria(Long id, String nombre, String descripcion, Estado estado) { }

    private final List<Categoria> datos = new ArrayList<>(List.of(
            new Categoria(1L, "Bebidas calientes", "Café, té y chocolate", Estado.ACTIVO),
            new Categoria(2L, "Bebidas frías", "Frappés y cold brew", Estado.ACTIVO),
            new Categoria(3L, "Postres", "Tortas y galletas", Estado.ACTIVO),
            new Categoria(4L, "Sándwiches", null, Estado.INACTIVO)));
    private long siguienteId = 5;

    @Override
    protected void configurar(ConfigLista<Categoria> c) {
        c.pagina(PaginaMenu.CATEGORIAS).icono(Iconos.CATEGORIA)
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(this::listar)
         .busquedaPor(Categoria::nombre, Categoria::descripcion)
         .filtroEstado(Categoria::estado)
         .kpis(k -> {
             k.contar("Categorías", Iconos.CATEGORIA, Tono.PRIMARIO, x -> true);
             k.contar("Inactivas", Iconos.DESACTIVAR, Tono.ADVERTENCIA, x -> x.estado() == Estado.INACTIVO)
              .alPulsar(() -> filtros().aplicar("estado", Estado.INACTIVO));
         })
         .columnas(t -> t
             .texto("Nombre", Categoria::nombre).principal()
             .texto("Descripción", Categoria::descripcion).secundaria().prioridad(2)
             .estado("Estado", Categoria::estado))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .acciones(AccionFila.cambiarEstado(Categoria::estado, this::cambiarEstado).nombrando(Categoria::nombre))
         .nuevo("Nueva categoría", () -> abrirFormulario(null))
         .vacio("Aún no hay categorías", "Crea la primera para organizar tus productos.")
         .sustantivo("categoría", "categorías").id(Categoria::id);
    }

    private void abrirFormulario(Categoria x) {
        ModalFormulario.<Categoria, Categoria>nuevo(x == null ? "Nueva categoría" : "Editar categoría")
            .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().max(60).valor(x, Categoria::nombre),
                   CampoFormulario.area("descripcion", "Descripción").valor(x, Categoria::descripcion))
            .construir(v -> new Categoria(x == null ? null : x.id(), v.texto("nombre"),
                    v.textoONulo("descripcion"), x == null ? Estado.ACTIVO : x.estado()))
            .guardar(this::guardar)
            .guardarYCrearOtro(x == null)
            .alGuardar(r -> { Toasts.exito("Categoría guardada"); recargarYResaltar(r.id()); })
            .abrir();
    }

    private synchronized List<Categoria> listar() {   // hace de Controller (corre en segundo plano)
        return datos.stream().sorted(Comparator.comparing(Categoria::id)).toList();
    }

    private synchronized Categoria guardar(Categoria c) {
        Categoria r = c.id() != null ? c : new Categoria(siguienteId++, c.nombre(), c.descripcion(), c.estado());
        datos.removeIf(d -> d.id().equals(r.id()));
        datos.add(r);
        return r;
    }

    private Categoria cambiarEstado(Categoria c, Estado e) {
        return guardar(new Categoria(c.id(), c.nombre(), c.descripcion(), e));
    }
}
