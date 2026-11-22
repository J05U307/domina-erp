package com.domina.erp.ui.modulos.reportes;

import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.reportes.dto.ReporteComprasResponse;
import com.domina.erp.reportes.dto.ReporteComprasResponse.Compra;
import com.domina.erp.reportes.dto.ReporteComprasResponse.Dia;
import com.domina.erp.reportes.dto.ReporteComprasResponse.InsumoComprado;
import com.domina.erp.reportes.dto.ReporteComprasResponse.Proveedor;
import com.domina.erp.ui.infra.exportacion.DocumentoReporte;
import com.domina.erp.ui.infra.exportacion.TablaReporte;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaReporteComprasTest {

    private static ReporteComprasResponse reporte(boolean vacio) {
        LocalDate d1 = LocalDate.of(2026, 11, 1);
        List<Dia> dias = List.of(new Dia(d1, new BigDecimal("100.00"), 1), new Dia(d1.plusDays(1), BigDecimal.ZERO, 0),
                new Dia(d1.plusDays(2), new BigDecimal("300.00"), 2));
        return new ReporteComprasResponse(d1, d1.plusDays(2),
                new ReporteComprasResponse.Kpis(vacio ? BigDecimal.ZERO : new BigDecimal("400.00"), vacio ? 0 : 3,
                        vacio ? 0 : 2),
                dias,
                vacio ? List.of() : List.of(new Proveedor(1L, "Andino", new BigDecimal("300.00"), 2),
                        new Proveedor(2L, "Valle", new BigDecimal("100.00"), 1)),
                vacio ? List.of() : List.of(new InsumoComprado(1L, "Café", new BigDecimal("10"), "kg", new BigDecimal("380.00"))),
                vacio ? List.of() : List.of(new Compra(5L, d1, "Andino", TipoComprobante.FACTURA, "F001-1",
                        new BigDecimal("100.00"))));
    }

    @Test
    void serieDelGraficoConservaElOrdenYTodosLosDias() {
        var serie = LogicaReporteCompras.serieDias(reporte(false).porDia());
        assertThat(serie.keySet()).containsExactly("dom 1", "lun 2", "mar 3");
        assertThat(serie.get("lun 2")).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void hayComprasYMaximo() {
        assertThat(LogicaReporteCompras.hayCompras(reporte(false))).isTrue();
        assertThat(LogicaReporteCompras.hayCompras(reporte(true))).isFalse();
        assertThat(LogicaReporteCompras.maximo(reporte(false).porProveedor())).isEqualByComparingTo("300.00");
        assertThat(LogicaReporteCompras.maximo(List.of())).isEqualByComparingTo("0");
    }

    @Test
    void textoDelComprobante() {
        LocalDate f = LocalDate.of(2026, 11, 1);
        assertThat(LogicaReporteCompras.comprobante(new Compra(1L, f, "X", TipoComprobante.BOLETA, "B1-9", BigDecimal.ONE)))
                .isEqualTo("Boleta B1-9");
        assertThat(LogicaReporteCompras.comprobante(new Compra(1L, f, "X", null, " ", BigDecimal.ONE)))
                .isEqualTo("Sin comprobante");
        assertThat(LogicaReporteCompras.comprobante(new Compra(1L, f, "X", TipoComprobante.FACTURA, null, BigDecimal.ONE)))
                .isEqualTo("Factura");
    }

    @Test
    void documentoCompleto() {
        DocumentoReporte d = LogicaReporteCompras.documento(reporte(false), "Ana", LocalDateTime.now());
        assertThat(d.nombreArchivo()).isEqualTo("reporte-compras-20261101-20261103");
        assertThat(d.secciones()).hasSize(5);
        TablaReporte dias = (TablaReporte) d.secciones().get(1);
        assertThat(dias.filas()).hasSize(3);
        assertThat(dias.totales().get(1)).isEqualTo(3L);
        assertThat(dias.totales().get(2)).isEqualTo(new BigDecimal("400.00"));
        TablaReporte prov = (TablaReporte) d.secciones().get(2);
        assertThat((BigDecimal) prov.filas().get(0).get(3)).isEqualByComparingTo("75.00");
        TablaReporte lista = (TablaReporte) d.secciones().get(4);
        assertThat(lista.filas().get(0).get(2)).isEqualTo("Factura F001-1");
    }

    @Test
    void documentoSinComprasSoloTrajeKpisYDias() {
        DocumentoReporte d = LogicaReporteCompras.documento(reporte(true), null, LocalDateTime.now());
        assertThat(d.secciones()).hasSize(2);
    }
}
