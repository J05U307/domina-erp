package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.reportes.dto.ReporteInventarioResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.EstadoStock;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.Insumo;
import com.domina.erp.reportes.dto.ReporteInventarioResponse.Movimiento;
import com.domina.erp.ui.infra.exportacion.DocumentoReporte;
import com.domina.erp.ui.infra.exportacion.KpisReporte;
import com.domina.erp.ui.infra.exportacion.TablaReporte;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaReporteInventarioTest {

    private static Insumo insumo(long id, String nombre, String stock, String valor, EstadoStock e) {
        return new Insumo(id, nombre, "kg", new BigDecimal(stock), new BigDecimal("5"), new BigDecimal("2.00"),
                new BigDecimal(valor), e);
    }

    private static ReporteInventarioResponse reporte(List<Movimiento> movs) {
        List<Insumo> ins = List.of(insumo(1, "Café", "12", "24.00", EstadoStock.OK),
                insumo(2, "Leche", "3", "6.00", EstadoStock.BAJO), insumo(3, "Azúcar", "0", "0.00", EstadoStock.SIN_STOCK));
        return new ReporteInventarioResponse(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 22),
                new ReporteInventarioResponse.Kpis(3, 1, 1, new BigDecimal("30.00")), ins, movs,
                new ReporteInventarioResponse.TotalesMovimientos(new BigDecimal("12.00"), BigDecimal.ZERO,
                        BigDecimal.ZERO, movs.size()));
    }

    private static Movimiento merma(boolean estimado) {
        return new Movimiento(LocalDateTime.of(2026, 11, 20, 16, 5), 2L, "Leche", TipoMovimiento.MERMA,
                new BigDecimal("2.5"), "l", new BigDecimal("12.00"), estimado, "Se cortó", "Ana");
    }

    @Test
    void soloBajoStockDejaBajoYSinStock() {
        var r = reporte(List.of());
        assertThat(LogicaReporteInventario.filtrar(r.insumos(), false)).hasSize(3);
        assertThat(LogicaReporteInventario.filtrar(r.insumos(), true)).extracting(Insumo::nombre)
                .containsExactly("Leche", "Azúcar");
        assertThat(LogicaReporteInventario.resumenInsumos(2, 3)).isEqualTo("2 de 3 insumos");
        assertThat(LogicaReporteInventario.resumenInsumos(1, 1)).isEqualTo("1 insumo");
    }

    @Test
    void textosDeEstadoYValor() {
        assertThat(LogicaReporteInventario.textoEstado(EstadoStock.SIN_STOCK)).isEqualTo("Sin stock");
        assertThat(LogicaReporteInventario.textoEstado(EstadoStock.OK)).isEqualTo("En orden");
        assertThat(LogicaReporteInventario.textoValor(merma(false))).isEqualTo("S/ 12.00");
        assertThat(LogicaReporteInventario.textoValor(merma(true))).isEqualTo("~ S/ 12.00");
        assertThat(LogicaReporteInventario.hayEstimados(List.of(merma(false), merma(true)))).isTrue();
        assertThat(LogicaReporteInventario.hayEstimados(List.of(merma(false)))).isFalse();
    }

    @Test
    void documentoTieneKpisInsumosTotalesYMovimientos() {
        DocumentoReporte d = LogicaReporteInventario.documento(reporte(List.of(merma(false))), false, "Ana",
                LocalDateTime.of(2026, 11, 22, 10, 0));
        assertThat(d.nombreArchivo()).isEqualTo("reporte-inventario-20261101-20261122");
        assertThat(d.subtitulo()).contains("01/11/2026 al 22/11/2026");
        assertThat(d.filtros()).isEmpty();
        assertThat(d.secciones()).hasSize(4);
        assertThat(d.secciones().get(0)).isInstanceOf(KpisReporte.class);
        TablaReporte insumos = (TablaReporte) d.secciones().get(1);
        assertThat(insumos.filas()).hasSize(3);
        assertThat(insumos.totales().get(5)).isEqualTo(new BigDecimal("30.00"));
        assertThat(insumos.filas().get(1).get(6)).isEqualTo("Bajo stock");
        TablaReporte movs = (TablaReporte) d.secciones().get(3);
        assertThat(movs.filas()).hasSize(1);
        assertThat(movs.filas().get(0).get(2)).isEqualTo("Merma");
    }

    @Test
    void documentoConFiltroYSinMovimientos() {
        DocumentoReporte d = LogicaReporteInventario.documento(reporte(List.of()), true, null, LocalDateTime.now());
        assertThat(d.filtros()).hasSize(1);
        TablaReporte insumos = (TablaReporte) d.secciones().get(1);
        assertThat(insumos.filas()).hasSize(2);
        assertThat(insumos.totales().get(5)).isEqualTo(new BigDecimal("6.00"));
        assertThat(d.secciones()).hasSize(3);   // sin tabla de movimientos
    }
}
