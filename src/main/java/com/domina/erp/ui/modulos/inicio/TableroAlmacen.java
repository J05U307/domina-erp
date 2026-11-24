package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Bloque;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Inicio de ALMACEN: KPIs de insumos (activos, bajo stock, sin stock y mermas de los últimos 7
 * días), insumos por reponer, últimos movimientos del kárdex y accesos a Mermas y Movimientos.
 */
final class TableroAlmacen extends TableroRol {

    private static final Logger log = LoggerFactory.getLogger(TableroAlmacen.class);

    private final InsumoController insumos;

    private final TarjetaKpi kpiActivos;
    private final TarjetaKpi kpiBajo;
    private final TarjetaKpi kpiSin;
    private final TarjetaKpi kpiMermas;
    private final TarjetaInicio bajo;
    private final TarjetaInicio movimientos;

    record Datos(long activos, long bajo, long sin, List<InsumoResponse> primeros, long mermas,
                 List<MovimientoInventarioResponse> movimientos) {
    }

    TableroAlmacen(Contexto ctx, InsumoController insumos) {
        super(ctx, Roles.ALMACEN, null);
        this.insumos = insumos;
        kpiActivos = kpi("Insumos activos", Iconos.INSUMO, Tono.PRIMARIO).alPulsar(() -> ir(PaginaMenu.INSUMOS));
        kpiBajo = kpi("Bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA)
                .alPulsar(() -> ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock()));
        kpiSin = kpi("Sin stock", Iconos.ERROR, Tono.PELIGRO)
                .alPulsar(() -> ir(PaginaMenu.INSUMOS, FiltroInicial.bajoStock()));
        kpiMermas = kpi("Mermas (7 días)", Iconos.MERMA, Tono.INFO).alPulsar(() -> ir(PaginaMenu.MERMAS_AJUSTES));
        bajo = bloque(Bloque.BAJO_STOCK, "Insumos por reponer");
        movimientos = bloque(Bloque.MOVIMIENTOS, "Últimos movimientos");
    }

    @Override
    protected void leer(boolean primeraVez) {
        LocalDate hoy = LocalDate.now();
        ctx.registrar().accept(Tareas.ejecutar(() -> {
            long activos = insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, null), PageRequest.of(0, 1))
                    .getTotalElements();
            Page<InsumoResponse> p = insumos.listar(new InsumoFiltro(null, Estado.ACTIVO, true),
                    PageRequest.of(0, TableroCompras.MUESTRA_BAJO_STOCK, Sort.by("stockActual", "nombre")));
            long mermas = insumos.listarMovimientos(null, new MovimientoFiltro(hoy.minusDays(6), hoy, TipoMovimiento.MERMA),
                    PageRequest.of(0, 1)).getTotalElements();
            List<MovimientoInventarioResponse> m = insumos.listarMovimientos(null, new MovimientoFiltro(null, null, null),
                    PageRequest.of(0, LogicaInicio.FILAS, Sort.by(Sort.Direction.DESC, "fecha"))).getContent();
            return new Datos(activos, p.getTotalElements(), LogicaInicio.contarSinStock(p.getContent()),
                    p.getContent().stream().limit(LogicaInicio.FILAS).toList(), mermas, m);
        }, this::pintar, e -> {
            log.warn("No se pudo cargar el Inicio de almacén", Tareas.desenvolver(e));
            pintarError(List.of(kpiActivos, kpiBajo, kpiSin, kpiMermas));
        }));
    }

    void pintar(Datos d) {
        kpiActivos.setValor(d.activos());
        kpiBajo.setValor(d.bajo());
        kpiBajo.setAyuda(d.bajo() == 0 ? "Todo sobre el mínimo" : "En o bajo el mínimo");
        kpiSin.setValor(d.sin());
        kpiSin.setAyuda(d.sin() == 0 ? null : "Avisa a Compras", Tono.PELIGRO);
        kpiMermas.setValor(d.mermas());
        kpiMermas.setAyuda(d.mermas() == 0 ? "Sin pérdidas registradas" : "Registradas esta semana");
        pintarBajoStock(bajo, d.bajo(), d.primeros(), false);
        pintarMovimientos(d.movimientos());
        ctx.avisos().accept(LogicaInicio.avisosInventario(d.sin(), 0, Roles.ALMACEN));
        ctx.actualizado().run();
    }

    private void pintarMovimientos(List<MovimientoInventarioResponse> lista) {
        if (lista.isEmpty()) {
            movimientos.pie(null);
            movimientos.vacio(Iconos.KARDEX, "Sin movimientos", "Aún no hay entradas ni salidas de inventario.", null);
            return;
        }
        List<Node> filas = new ArrayList<>();
        for (MovimientoInventarioResponse m : lista) {
            boolean entrada = m.tipo().esEntrada();
            Tono tono = entrada ? Tono.EXITO : m.tipo() == TipoMovimiento.MERMA ? Tono.PELIGRO : Tono.INFO;
            Label cantidad = new Label((entrada ? "+" : "−") + Formato.cantidad(m.cantidad().abs(), m.unidad()));
            cantidad.getStyleClass().addAll("dm-inicio__fila-monto", entrada ? "texto-exito" : "texto-secundario");
            String detalle = Formato.legible(m.tipo()) + " · " + Formato.fechaHora(m.fecha())
                    + (m.usuario() == null ? "" : " · " + m.usuario());
            filas.add(PiezasInicio.fila(PiezasInicio.icono(entrada ? Iconos.ENTRADA : Iconos.SALIDA, tono),
                    m.insumo(), detalle, cantidad, null));
        }
        movimientos.filas(filas);
        movimientos.pie(null, PiezasInicio.enlace("Ver movimientos", () -> ir(PaginaMenu.MOVIMIENTOS)));
    }
}
