package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.overlays.Drawer;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.ConParametro;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;


/**
 * Movimientos de inventario / kardex (doc 12 · 09-4 tarea 3.9; HU INV-10).
 * Solo consulta: lista paginada en el servidor con filtros de fechas (por
 * defecto "Últimos 7 días"), tipo e insumo; clic en la fila abre un
 * {@link Drawer} con el detalle. Permisos: ADMINISTRADOR y ALMACEN.
 *
 * <p>Verificado en el backend: {@code listarMovimientos(null, ...)} lista los
 * movimientos de todos los insumos, así que el filtro de insumo es opcional.</p>
 *
 * <p>{@link ConParametro}: {@code FiltroInicial.insumo(id)} (acción "Ver
 * movimientos" de Insumos) elige ese insumo y quita el límite de fechas para
 * ver su kardex completo.</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.MOVIMIENTOS)
public class PantallaMovimientos extends PantallaLista<MovimientoInventarioResponse>
        implements ConParametro<FiltroInicial> {

    private static final Logger log = LoggerFactory.getLogger(PantallaMovimientos.class);

    private final InsumoController insumos;

    public PantallaMovimientos(InsumoController insumos) {
        this.insumos = insumos;
    }

    @Override
    protected void configurar(ConfigLista<MovimientoInventarioResponse> c) {
        ComboBuscable<InsumoResponse> comboInsumo = new ComboBuscable<InsumoResponse>()
                .texto(InsumoResponse::nombre).subtexto(i -> i.unidadBase().simbolo())
                .placeholder("Todos los insumos").permitirVacio()
                .buscarCon(q -> insumos.listar(new InsumoFiltro(q.isBlank() ? null : q, null, null),
                        PageRequest.of(0, 30, Sort.by("nombre"))).getContent());
        c.pagina(PaginaMenu.MOVIMIENTOS).icono(Iconos.KARDEX)
         .origenServidor((f, p) -> {
             InsumoResponse insumo = f.valor(LogicaMovimientos.CLAVE_INSUMO);
             return insumos.listarMovimientos(insumo == null ? null : insumo.id(),
                     LogicaMovimientos.aFiltro(f), LogicaMovimientos.conOrdenPorDefecto(p));
         })
         .sinBusqueda()
         .filtros(b -> b
             .rango(LogicaMovimientos.CLAVE_FECHAS, new RangoFechas(RangoFechas.Atajo.ULTIMOS_7_DIAS))
             .combo(LogicaMovimientos.CLAVE_TIPO, "Tipo", ComboEnum.de(TipoMovimiento.class).opcionTodos("Todos"))
             .combo(LogicaMovimientos.CLAVE_INSUMO, "Insumo", comboInsumo))
         .columnas(t -> t
             .fechaHora("Fecha y hora", MovimientoInventarioResponse::fecha).ordenServidor("fecha")
             .texto("Insumo", MovimientoInventarioResponse::insumo).principal().ordenServidor("insumo.nombre")
             .badge("Tipo", MovimientoInventarioResponse::tipo).ordenServidor("tipoMovimiento")
             .cantidadConSigno("Cantidad", MovimientoInventarioResponse::cantidad,
                 MovimientoInventarioResponse::unidad, m -> m.tipo().esEntrada()).ordenServidor("cantidad")
             .texto("Motivo", MovimientoInventarioResponse::motivo).secundaria().prioridad(2)
             .texto("Usuario", MovimientoInventarioResponse::usuario).secundaria().prioridad(3))
         .alSeleccionarFila(this::abrirDetalle)
         .vacio("Sin movimientos", "No hay movimientos con estos filtros. Prueba con otro rango de fechas.")
         .sustantivo("movimiento", "movimientos").id(MovimientoInventarioResponse::id);
    }

    @Override
    public void aplicarParametro(FiltroInicial parametro) {
        if (parametro == null || parametro.idInsumo() == null || filtros() == null) {
            return;
        }
        Long id = parametro.idInsumo();
        Tareas.ejecutar(() -> insumos.obtener(id), insumo -> {
            filtros().aplicar(LogicaMovimientos.CLAVE_FECHAS, null);
            filtros().aplicar(LogicaMovimientos.CLAVE_INSUMO, insumo);
        }, e -> log.warn("No se pudo abrir el kardex del insumo {}", id, e));
    }

    private void abrirDetalle(MovimientoInventarioResponse m) {
        Drawer d = Drawer.nuevo("Movimiento #" + m.id());
        d.subtitulo(Formato.fechaHora(m.fecha()));
        d.contenido(detalle(m));
        d.pie(Boton.secundario("Cerrar").alPulsar(d::cerrar));
        d.abrir();
    }

    private Node detalle(MovimientoInventarioResponse m) {
        GridPane g = new GridPane();
        g.setHgap(Tokens.ESPACIO_LG);
        g.setVgap(Tokens.ESPACIO_MD);
        int fila = 0;
        fila = fila(g, fila, "Insumo", texto(m.insumo()));
        fila = fila(g, fila, "Tipo", EstadoBadge.de(m.tipo()));
        fila = fila(g, fila, "Origen", texto(LogicaMovimientos.origen(m)));
        String signo = m.tipo().esEntrada() ? "+" : "−";
        fila = fila(g, fila, "Cantidad", texto(signo + Formato.cantidad(m.cantidad().abs()) + " " + m.unidad()));
        fila = fila(g, fila, "Fecha y hora", texto(Formato.fechaHora(m.fecha())));
        fila = fila(g, fila, "Registrado por", texto(m.usuario()));
        Label motivo = texto(m.motivo() == null || m.motivo().isBlank() ? "Sin motivo" : m.motivo());
        motivo.setWrapText(true);
        motivo.setMaxWidth(260);
        fila(g, fila, "Motivo", motivo);
        VBox caja = new VBox(g);
        caja.setPadding(new Insets(Tokens.ESPACIO_SM, 0, 0, 0));
        VBox.setVgrow(g, Priority.NEVER);
        return caja;
    }

    private static int fila(GridPane g, int fila, String etiqueta, Node valor) {
        Label l = new Label(etiqueta);
        l.getStyleClass().addAll("texto-etiqueta", "texto-muted");
        l.setMinWidth(110);
        g.add(l, 0, fila);
        g.add(valor, 1, fila);
        return fila + 1;
    }

    private static Label texto(String s) {
        Label l = new Label(s == null || s.isBlank() ? "—" : s);
        l.setWrapText(true);
        return l;
    }
}
