package com.domina.erp.ui.infra.exportacion;

import com.domina.erp.ui.galeria.SeccionExportacion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExportadorCsvTest {

    private static DocumentoReporte doc() {
        TablaReporte t = new TablaReporte("Ventas", List.of(ColumnaReporte.texto("Producto"),
                ColumnaReporte.fecha("Fecha"), ColumnaReporte.numero("Cant."), ColumnaReporte.moneda("Total")),
                List.of(List.of("Café; \"doble\"", LocalDate.of(2026, 11, 3), 2, new BigDecimal("1234.5")),
                        List.of("Piña colada ñandú", LocalDate.of(2026, 11, 4), new BigDecimal("1.50"), new BigDecimal("7"))),
                java.util.Arrays.asList("Total", null, null, new BigDecimal("1241.50")));
        return new DocumentoReporte("r", "Reporte de ventas", "01/11/2026 al 30/11/2026",
                List.of(new FiltroReporte("Caja", "Caja 1")), LocalDateTime.of(2026, 11, 30, 9, 5), "admin",
                List.of(new KpisReporte("Resumen", List.of(new KpiReporte("Total", new BigDecimal("1241.5"), TipoColumna.MONEDA))), t));
    }

    @Test
    void empiezaConBomYUsaUtf8() throws Exception {
        Path f = Files.createTempFile("rep", ".csv");
        ExportadorCsv.generar(doc(), f);
        byte[] b = Files.readAllBytes(f);
        assertEquals((byte) 0xEF, b[0]);
        assertEquals((byte) 0xBB, b[1]);
        assertEquals((byte) 0xBF, b[2]);
        String s = new String(b, 3, b.length - 3, StandardCharsets.UTF_8);
        assertTrue(s.contains("Piña colada ñandú"));
        Files.delete(f);
    }

    @Test
    void formatoDeCeldasYEscape() {
        String s = ExportadorCsv.generar(doc());
        assertTrue(s.contains("Producto;Fecha;Cant.;Total\r\n"));
        assertTrue(s.contains("\"Café; \"\"doble\"\"\";03/11/2026;2;1234.50\r\n"));
        assertTrue(s.contains("Piña colada ñandú;04/11/2026;1.5;7.00\r\n"));
        assertTrue(s.contains("Total;;;1241.50\r\n"));
        assertTrue(s.contains("Total;1241.50\r\n"));
        assertFalse(s.contains("S/"));
        assertTrue(s.contains("\r\n\r\nVentas\r\n"), "secciones separadas por línea en blanco");
    }

    @Test
    void escaparSoloCuandoHaceFalta() {
        assertEquals("abc", ExportadorCsv.escapar("abc"));
        assertEquals("\"a;b\"", ExportadorCsv.escapar("a;b"));
        assertEquals("\"a\"\"b\"", ExportadorCsv.escapar("a\"b"));
        assertEquals("\"a\nb\"", ExportadorCsv.escapar("a\nb"));
        assertEquals("", ExportadorCsv.escapar(null));
    }

    @Test
    void ejemploDeLaGaleriaGeneraTodasLasFilas() {
        String s = ExportadorCsv.generar(SeccionExportacion.ejemplo(30));
        assertEquals(30, s.lines().filter(l -> l.matches("\\d\\d/11/2026;.*")).count());
    }
}
