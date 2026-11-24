package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.controller.UnidadMedidaController;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.InsumoUpdateRequest;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.entradas.CampoCantidad;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.ConParametro;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.control.Label;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Insumos (doc 12 · 09-4 tarea 3.6; HU INV-03 a INV-07). Lista paginada en
 * el servidor con KPIs de Total (activos) y Bajo stock, filtros de búsqueda,
 * estado y "Solo bajo stock", edición en modal y acciones hacia Mermas y
 * Movimientos. Lectura: ADMINISTRADOR, COMPRAS, ALMACEN; escritura: ADMINISTRADOR.
 *
 * <p>Desvíos del plan: el KPI "Sin stock" no existe porque {@code InsumoFiltro}
 * no distingue stock = 0; se muestran solo dos KPIs. Los KPIs se calculan con
 * consultas {@code PageRequest.of(0, 1)} aparte (la plantilla solo ve la página).
 * Como {@code InsumoResponse} no trae el stock "bajo" calculado, la barra de
 * stock usa el mínimo de cada insumo.</p>
 *
 * <p>{@link ConParametro}: {@code FiltroInicial.bajoStock()} (desde Inicio)
 * activa "Solo bajo stock".</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.INSUMOS)
public class PantallaInsumos extends PantallaLista<InsumoResponse> implements ConParametro<FiltroInicial> {

    private static final Logger log = LoggerFactory.getLogger(PantallaInsumos.class);

    private final InsumoController insumos;
    private final UnidadMedidaController unidades;
    private final Navegador navegador;

    private TarjetaKpi kpiTotal;
    private TarjetaKpi kpiBajo;

    public PantallaInsumos(InsumoController insumos, UnidadMedidaController unidades, Navegador navegador) {
        this.insumos = insumos;
        this.unidades = unidades;
        this.navegador = navegador;
    }

    @Override
    protected void configurar(ConfigLista<InsumoResponse> c) {
        c.pagina(PaginaMenu.INSUMOS).icono(Iconos.INSUMO)
         .escritura(Roles.ADMINISTRADOR)
         .origenServidor((f, p) -> insumos.listar(LogicaInsumos.aFiltro(f), LogicaInsumos.conOrdenPorDefecto(p)))
         .placeholderBusqueda("Buscar insumo…")
         .filtroEstado(InsumoResponse::estado)
         .filtros(b -> b.check(LogicaInsumos.CLAVE_BAJO_STOCK, "Solo bajo stock"))
         .kpis(k -> {
             kpiTotal = k.agregar(new TarjetaKpi("Insumos activos", Iconos.INSUMO, Tono.PRIMARIO));
             kpiBajo = k.agregar(new TarjetaKpi("Bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA))
                        .alPulsar(() -> filtros().aplicar(LogicaInsumos.CLAVE_BAJO_STOCK, true));
         })
         .alCargar(datos -> actualizarKpis())
         .columnas(t -> t
             .dobleLinea("Insumo", InsumoResponse::nombre, InsumoResponse::descripcion).principal()
                 .ordenServidor("nombre")
             .texto("Unidad", i -> i.unidadBase().simbolo()).secundaria().prioridad(3)
             .stock("Stock", InsumoResponse::stockActual, InsumoResponse::stockMinimo,
                 i -> i.unidadBase().simbolo(), i -> i.estado() == Estado.ACTIVO)
                 .ordenServidor("stockActual")
             .cantidad("Mínimo", InsumoResponse::stockMinimo, i -> i.unidadBase().simbolo()).prioridad(2)
                 .ordenServidor("stockMinimo")
             .estado("Estado", InsumoResponse::estado))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .accionContextual(navegador.accionIr("Merma / ajuste", Iconos.MERMA, PaginaMenu.MERMAS_AJUSTES,
                 (InsumoResponse i) -> i.id()))
         .acciones(
             navegador.accionIr("Ver movimientos", Iconos.KARDEX, PaginaMenu.MOVIMIENTOS,
                 (InsumoResponse i) -> FiltroInicial.insumo(i.id())),
             AccionFila.cambiarEstadoPorId(InsumoResponse::estado, InsumoResponse::id, insumos::cambiarEstado)
                 .nombrando(InsumoResponse::nombre))
         .nuevo("Nuevo insumo", () -> abrirFormulario(null))
         .vacio("Aún no hay insumos", "Registra el primero para controlar su stock.")
         .sustantivo("insumo", "insumos").id(InsumoResponse::id);
    }

    @Override
    public void aplicarParametro(FiltroInicial parametro) {
        if (parametro != null && parametro.soloBajoStock() && filtros() != null) {
            filtros().aplicar(LogicaInsumos.CLAVE_BAJO_STOCK, true);
        }
    }

    /** Total activos y bajo stock, sin importar los filtros de la barra. */
    private void actualizarKpis() {
        if (kpiTotal == null) {
            return;
        }
        Tareas.ejecutar(() -> new long[] {
            insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, null), PageRequest.of(0, 1)).getTotalElements(),
            insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, true), PageRequest.of(0, 1)).getTotalElements()
        }, r -> {
            kpiTotal.setValor(r[0]);
            kpiBajo.setValor(r[1]);
        }, e -> log.warn("No se pudieron calcular los KPIs de insumos", e));
    }

    /** Carga las unidades en segundo plano y abre el formulario (crear si {@code x == null}). */
    private void abrirFormulario(InsumoResponse x) {
        Tareas.ejecutar(unidades::listar, todas -> abrirFormulario(x, todas));
    }

    private void abrirFormulario(InsumoResponse x, List<UnidadMedidaResponse> todas) {
        boolean escribe = puedeEscribir();
        List<UnidadMedidaResponse> opciones = new ArrayList<>(
                todas.stream().filter(u -> u.estado() == Estado.ACTIVO).toList());
        if (x != null) {
            todas.stream().filter(u -> u.id().equals(x.unidadBase().id()))
                 .filter(u -> !opciones.contains(u)).findFirst().ifPresent(opciones::add);
        }
        ComboBuscable<UnidadMedidaResponse> combo = new ComboBuscable<UnidadMedidaResponse>()
                .texto(UnidadMedidaResponse::nombre).subtexto(UnidadMedidaResponse::simbolo)
                .placeholder("Elige la unidad base").items(opciones);
        CampoFormulario<UnidadMedidaResponse> campoUnidad = CampoFormulario.combo("unidad", "Unidad base", combo)
                .obligatorio();
        CampoFormulario<BigDecimal> campoMinimo = CampoFormulario.cantidad("stockMinimo", "Stock mínimo")
                .obligatorio().validar(LogicaInsumos::validarMinimo);
        CampoCantidad cantidad = (CampoCantidad) campoMinimo.entrada();
        combo.valorProperty().addListener((o, a, u) -> cantidad.setUnidad(u == null ? null : u.simbolo()));
        if (x != null) {
            opciones.stream().filter(u -> u.id().equals(x.unidadBase().id())).findFirst()
                    .ifPresent(campoUnidad::setValor);
            campoMinimo.setValor(x.stockMinimo());
        } else {
            campoMinimo.setValor(BigDecimal.ZERO);
        }

        ModalFormulario<Object, InsumoResponse> modal = ModalFormulario.<Object, InsumoResponse>nuevo(
                x == null ? "Nuevo insumo" : escribe ? "Editar insumo" : "Insumo")
            .campo(campoUnidad,
                   CampoFormulario.texto("nombre", "Nombre").obligatorio().max(120).valor(x, InsumoResponse::nombre),
                   CampoFormulario.area("descripcion", "Descripción").max(250).valor(x, InsumoResponse::descripcion),
                   campoMinimo)
            .alias("idUnidadBase", "unidad")
            .construir(v -> {
                Long idUnidad = v.<UnidadMedidaResponse>idDe("unidad", UnidadMedidaResponse::id);
                if (x == null) {
                    return new InsumoCreateRequest(idUnidad, v.texto("nombre"), v.textoONulo("descripcion"),
                            v.decimal("stockMinimo"));
                }
                return new InsumoUpdateRequest(idUnidad, v.texto("nombre"), v.textoONulo("descripcion"),
                        v.decimal("stockMinimo"));
            })
            .guardar(req -> x == null ? insumos.crear((InsumoCreateRequest) req)
                                      : insumos.actualizar(x.id(), (InsumoUpdateRequest) req))
            .guardarYCrearOtro(x == null, "Guardar y crear otro")
            .soloLectura(!escribe)
            .exito(r -> "Insumo guardado: " + r.nombre())
            .alGuardar(r -> recargarYResaltar(r.id()));
        if (x != null) {
            Label info = new Label(LogicaInsumos.textoStockActual(x));
            info.getStyleClass().addAll("texto-pequeno", "texto-muted");
            info.setWrapText(true);
            modal.nodoExtra(info);
        }
        modal.abrir();
    }
}
