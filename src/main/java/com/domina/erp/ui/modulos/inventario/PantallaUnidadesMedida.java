package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.controller.UnidadMedidaController;
import com.domina.erp.inventario.dto.UnidadMedidaRequest;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.entity.Magnitud;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.plantillas.ConfigTarjetas;
import com.domina.erp.ui.plantillas.PantallaTarjetas;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.binding.Bindings;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Unidades de medida (doc 12 · 09-4 tarea 3.3; HU INV-01, INV-02). Tarjetas
 * agrupadas por magnitud con el símbolo en grande y la equivalencia con la
 * unidad base. Lectura: ADMINISTRADOR, CAJERO, COMPRAS, ALMACEN; escritura: ADMINISTRADOR.
 * El backend admite símbolos de hasta 15 caracteres (el plan decía 10).
 */
@Component
@Lazy
@Pantalla(PaginaMenu.UNIDADES)
public class PantallaUnidadesMedida extends PantallaTarjetas<UnidadMedidaResponse> {

    private static final List<Magnitud> ORDEN = List.of(Magnitud.MASA, Magnitud.VOLUMEN, Magnitud.UNIDAD);

    private final UnidadMedidaController unidades;
    /** Símbolo base por magnitud; se actualiza en cada carga, antes de dibujar las tarjetas. */
    private volatile Map<Magnitud, String> bases = new EnumMap<>(Magnitud.class);

    public PantallaUnidadesMedida(UnidadMedidaController unidades) {
        this.unidades = unidades;
    }

    @Override
    protected void configurar(ConfigTarjetas<UnidadMedidaResponse> c) {
        c.pagina(PaginaMenu.UNIDADES).icono(Iconos.UNIDAD)
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(this::cargar)
         .busquedaPor(UnidadMedidaResponse::nombre, UnidadMedidaResponse::simbolo)
         .filtroEstado(UnidadMedidaResponse::estado)
         .tarjeta(this::tarjeta)
         .inactivaSi(u -> u.estado() == Estado.INACTIVO)
         .agruparPor(u -> Estados.texto(u.magnitud()))
         .ordenGrupos(Comparator.comparingInt(g -> ORDEN.indexOf(
                 ORDEN.stream().filter(m -> Estados.texto(m).equals(g)).findFirst().orElse(Magnitud.UNIDAD))))
         .ordenarPor(Comparator.comparing(UnidadMedidaResponse::factorBase)
                 .thenComparing(UnidadMedidaResponse::nombre, String.CASE_INSENSITIVE_ORDER))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .acciones(AccionFila.cambiarEstadoPorId(UnidadMedidaResponse::estado, UnidadMedidaResponse::id,
                 unidades::cambiarEstado).nombrando(UnidadMedidaResponse::nombre))
         .nuevo("Nueva unidad", () -> abrirFormulario(null))
         .vacio("Aún no hay unidades de medida", "Crea la primera para medir tus insumos.")
         .sustantivo("unidad", "unidades").id(UnidadMedidaResponse::id);
    }

    private List<UnidadMedidaResponse> cargar() {
        List<UnidadMedidaResponse> lista = unidades.listar();
        bases = LogicaUnidades.simbolosBase(lista);
        return lista;
    }

    private Node tarjeta(UnidadMedidaResponse u) {
        Label simbolo = new Label(u.simbolo());
        simbolo.getStyleClass().add("dm-tarjeta-unidad__simbolo");
        Label nombre = new Label(u.nombre());
        nombre.getStyleClass().add("dm-tarjeta-por-defecto__titulo");
        Label equivalencia = new Label(
                LogicaUnidades.equivalencia(u.simbolo(), u.factorBase(), bases.get(u.magnitud())));
        equivalencia.getStyleClass().add("dm-tarjeta-por-defecto__subtitulo");
        return new VBox(Tokens.ESPACIO_XS, simbolo, nombre, equivalencia, EstadoBadge.de(u.estado()));
    }

    /** Crear ({@code x == null}), editar o ver (rol de solo lectura). */
    private void abrirFormulario(UnidadMedidaResponse x) {
        boolean escribe = puedeEscribir();
        String titulo = x == null ? "Nueva unidad" : escribe ? "Editar unidad" : "Unidad de medida";
        CampoFormulario<String> simbolo = CampoFormulario.texto("simbolo", "Símbolo").obligatorio().max(15)
                .placeholder("kg").valor(x, UnidadMedidaResponse::simbolo);
        CampoFormulario<Magnitud> magnitud = CampoFormulario.segmentado("magnitud", "Magnitud", Magnitud.class)
                .obligatorio().valor(x == null ? Magnitud.MASA : x.magnitud());
        CampoFormulario<BigDecimal> factor = CampoFormulario.numero("factorBase", "Factor base").obligatorio()
                .ayuda("¿Cuántas unidades base equivale 1 de esta unidad?")
                .validar(f -> f != null && f.signum() <= 0 ? "El factor base debe ser mayor que cero" : null)
                .valor(x, UnidadMedidaResponse::factorBase);

        Label previa = new Label();
        previa.getStyleClass().add("dm-tarjeta-por-defecto__subtitulo");
        previa.setWrapText(true);
        previa.textProperty().bind(Bindings.createStringBinding(
                () -> LogicaUnidades.vistaPrevia(simbolo.getValor(), factor.getValor(),
                        bases.get(magnitud.getValor())),
                simbolo.entrada().valorProperty(), factor.entrada().valorProperty(),
                magnitud.entrada().valorProperty()));

        ModalFormulario.<UnidadMedidaRequest, UnidadMedidaResponse>nuevo(titulo)
            .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().max(50).valor(x, UnidadMedidaResponse::nombre),
                   simbolo, magnitud, factor)
            .nodoExtra(previa)
            .construir(v -> new UnidadMedidaRequest(v.texto("nombre"), v.texto("simbolo"),
                    v.enumeracion("magnitud"), v.decimal("factorBase")))
            .guardar(req -> x == null ? unidades.crear(req) : unidades.actualizar(x.id(), req))
            .guardarYCrearOtro(x == null, "Guardar y crear otra")
            .soloLectura(!escribe)
            .exito(r -> "Unidad guardada: " + r.nombre())
            .alGuardar(r -> recargarYResaltar(r.id()))
            .abrir();
    }
}
