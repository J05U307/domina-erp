package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.reportes.dto.InicioAdminResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.AccionPrincipal;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Aviso;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Bloque;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.TipoAviso;
import com.domina.erp.ui.modulos.inicio.LogicaInicio.Ubicacion;
import com.domina.erp.ui.plantillas.CalculosDashboard;
import com.domina.erp.ui.shell.PaginaMenu;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LogicaInicioTest {

    private static final List<String> ROLES = List.of(Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN);

    @Test
    void saludoSegunLaHora() {
        assertEquals("Buenos días", LogicaInicio.saludo(LocalTime.of(5, 0)));
        assertEquals("Buenos días", LogicaInicio.saludo(LocalTime.of(11, 59)));
        assertEquals("Buenas tardes", LogicaInicio.saludo(LocalTime.of(12, 0)));
        assertEquals("Buenas tardes", LogicaInicio.saludo(LocalTime.of(18, 59)));
        assertEquals("Buenas noches", LogicaInicio.saludo(LocalTime.of(19, 0)));
        assertEquals("Buenas noches", LogicaInicio.saludo(LocalTime.of(2, 0)));
    }

    @Test
    void saludoCompletoUsaElPrimerNombre() {
        assertEquals("Buenos días, Ana", LogicaInicio.saludoCompleto(LocalTime.of(8, 0), " Ana María "));
        assertEquals("Buenos días", LogicaInicio.saludoCompleto(LocalTime.of(8, 0), null));
        assertEquals("Buenas noches", LogicaInicio.saludoCompleto(LocalTime.of(22, 0), "  "));
    }

    @Test
    void bloquesPorRol() {
        assertEquals(List.of(Bloque.VENTAS_SEMANA, Bloque.CAJAS_ABIERTAS, Bloque.TOP_PRODUCTOS, Bloque.BAJO_STOCK,
                Bloque.ACCESOS), bloques(Roles.ADMINISTRADOR));
        assertEquals(List.of(Bloque.MI_CAJA, Bloque.MIS_VENTAS, Bloque.ACCESOS), bloques(Roles.CAJERO));
        assertEquals(List.of(Bloque.BAJO_STOCK, Bloque.COMPRAS_RECIENTES, Bloque.ACCESOS), bloques(Roles.COMPRAS));
        assertEquals(List.of(Bloque.BAJO_STOCK, Bloque.MOVIMIENTOS, Bloque.ACCESOS), bloques(Roles.ALMACEN));
        assertEquals(List.of(Bloque.ACCESOS), bloques("DESCONOCIDO"));
    }

    /** Con 1, 2 y 3 columnas cada fila de la rejilla queda llena: ningún hueco a la derecha. */
    @Test
    void distribucionSinHuecos() {
        for (String rol : ROLES) {
            for (int cols = 1; cols <= 3; cols++) {
                final int c = cols;
                List<Integer> anchos = LogicaInicio.distribucion(rol).stream()
                        .map(u -> u.ancho().applyAsInt(c)).toList();
                Map<Integer, Integer> porFila = new HashMap<>();
                for (CalculosDashboard.Celda celda : CalculosDashboard.ubicar(anchos, cols)) {
                    porFila.merge(celda.fila(), celda.ancho(), Integer::sum);
                }
                porFila.forEach((fila, usado) -> assertEquals(c, usado, rol + " · " + c + " columnas · fila " + fila));
            }
        }
    }

    @Test
    void accesosSoloConPaginasVisibles() {
        for (String rol : ROLES) {
            List<PaginaMenu> accesos = LogicaInicio.accesosRapidos(rol);
            assertFalse(accesos.isEmpty(), rol);
            accesos.forEach(p -> assertTrue(p.visiblePara(rol), rol + " " + p));
            accesos.forEach(p -> assertFalse(LogicaInicio.descripcionAcceso(p).isBlank(), p.name()));
        }
        assertEquals(List.of(PaginaMenu.POS_VENTAS, PaginaMenu.HISTORIAL_VENTAS, PaginaMenu.CAJA_APERTURA),
                LogicaInicio.accesosRapidos(Roles.CAJERO));
        assertTrue(LogicaInicio.accesosRapidos(Roles.ADMINISTRADOR).contains(PaginaMenu.REPORTE_VENTAS));
        assertTrue(LogicaInicio.accesosRapidos(Roles.ALMACEN).containsAll(
                List.of(PaginaMenu.MERMAS_AJUSTES, PaginaMenu.MOVIMIENTOS)));
        assertTrue(LogicaInicio.accesosRapidos("DESCONOCIDO").isEmpty());
    }

    @Test
    void accionPrincipalPorRol() {
        assertEquals(AccionPrincipal.NUEVA_VENTA, LogicaInicio.accionPrincipal(Roles.ADMINISTRADOR));
        assertEquals(AccionPrincipal.NUEVA_VENTA, LogicaInicio.accionPrincipal(Roles.CAJERO));
        assertEquals(AccionPrincipal.REGISTRAR_COMPRA, LogicaInicio.accionPrincipal(Roles.COMPRAS));
        assertEquals(AccionPrincipal.MERMA_AJUSTE, LogicaInicio.accionPrincipal(Roles.ALMACEN));
        assertNull(LogicaInicio.accionPrincipal("DESCONOCIDO"));
        for (String rol : ROLES) {
            assertTrue(LogicaInicio.accionPrincipal(rol).destino.visiblePara(rol), rol);
        }
    }

    @Test
    void variacionConFlechaYTono() {
        assertEquals("↑ 12.5 % vs. ayer", LogicaInicio.textoVariacion(new BigDecimal("12.46")));
        assertEquals("↓ 3 % vs. ayer", LogicaInicio.textoVariacion(new BigDecimal("-3.0")));
        assertEquals("Igual que ayer", LogicaInicio.textoVariacion(new BigDecimal("0.01")));
        assertEquals("Ayer no hubo ventas", LogicaInicio.textoVariacion(null));
        assertEquals(Tono.EXITO, LogicaInicio.tonoVariacion(new BigDecimal("5")));
        assertEquals(Tono.PELIGRO, LogicaInicio.tonoVariacion(new BigDecimal("-0.5")));
        assertEquals(Tono.NEUTRO, LogicaInicio.tonoVariacion(BigDecimal.ZERO));
        assertEquals(Tono.NEUTRO, LogicaInicio.tonoVariacion(null));
    }

    @Test
    void kpisDeVentas() {
        assertEquals(new BigDecimal("8.33"), LogicaInicio.ticketPromedio(new BigDecimal("25"), 3));
        assertEquals(BigDecimal.ZERO, LogicaInicio.ticketPromedio(new BigDecimal("25"), 0));
        assertEquals("Margen 40 %", LogicaInicio.ayudaGanancia(new BigDecimal("40"), new BigDecimal("100"), false));
        assertEquals("Margen 40 % · estimada",
                LogicaInicio.ayudaGanancia(new BigDecimal("40"), new BigDecimal("100"), true));
        assertEquals("", LogicaInicio.ayudaGanancia(BigDecimal.ZERO, BigDecimal.ZERO, false));
        assertEquals("Aún no hay ventas hoy", LogicaInicio.ayudaVentas(0));
        assertEquals("1 ticket emitido", LogicaInicio.ayudaVentas(1));
        assertEquals("4 tickets emitidos", LogicaInicio.ayudaVentas(4));
    }

    @Test
    void avisosDelAdministrador() {
        InicioAdminResponse r = admin(2, List.of(
                new InicioAdminResponse.Alerta(InicioAdminResponse.TipoAlerta.CAJA_ABIERTA_OTRO_DIA,
                        "\"Caja 2\" sigue abierta desde hace 1 día"),
                new InicioAdminResponse.Alerta(InicioAdminResponse.TipoAlerta.SIN_STOCK, "3 insumos están sin stock")));
        List<Aviso> avisos = LogicaInicio.avisosAdmin(r);
        assertEquals(List.of(TipoAviso.CAJA_OTRO_DIA, TipoAviso.SIN_STOCK, TipoAviso.COMPRAS_BORRADOR),
                avisos.stream().map(Aviso::tipo).toList());
        assertEquals(Tono.ADVERTENCIA, avisos.get(0).tono());
        assertTrue(avisos.get(0).texto().startsWith("\"Caja 2\" sigue abierta"));
        assertEquals(Tono.PELIGRO, avisos.get(1).tono());
        assertTrue(avisos.get(2).texto().startsWith("Hay 2 compras en borrador"));
        assertTrue(LogicaInicio.avisosAdmin(admin(0, List.of())).isEmpty());
        assertTrue(LogicaInicio.avisosAdmin(null).isEmpty());
    }

    @Test
    void avisosDeInventarioYCajero() {
        List<Aviso> compras = LogicaInicio.avisosInventario(1, 1, Roles.COMPRAS);
        assertEquals(2, compras.size());
        assertTrue(compras.get(0).texto().startsWith("1 insumo está sin stock"));
        assertTrue(compras.get(1).texto().startsWith("Hay 1 compra en borrador"));
        // ALMACEN no ve compras: solo el aviso de sin stock.
        assertEquals(List.of(TipoAviso.SIN_STOCK),
                LogicaInicio.avisosInventario(3, 5, Roles.ALMACEN).stream().map(Aviso::tipo).toList());
        assertTrue(LogicaInicio.avisosInventario(0, 0, Roles.COMPRAS).isEmpty());

        LocalDate hoy = LocalDate.of(2026, 11, 22);
        List<Aviso> cajero = LogicaInicio.avisosCajero(true, "Caja 1", LocalDateTime.of(2026, 11, 21, 8, 5), hoy);
        assertEquals(1, cajero.size());
        assertEquals("\"Caja 1\" sigue abierta desde el sáb 21 a las 08:05. Ciérrala y vuelve a abrirla para "
                + "empezar el día.", cajero.get(0).texto());
        assertTrue(LogicaInicio.avisosCajero(false, "Caja 1", null, hoy).isEmpty());
    }

    @Test
    void textosDeFilas() {
        LocalDate hoy = LocalDate.of(2026, 11, 22);
        assertEquals(List.of("Vie 20", "Sáb 21", "Hoy"),
                LogicaInicio.etiquetasDias(List.of(hoy.minusDays(2), hoy.minusDays(1), hoy), hoy));
        assertEquals("Desde las 08:15", LogicaInicio.textoDesde(LocalDateTime.of(2026, 11, 22, 8, 15), hoy));
        assertEquals("Desde el vie 20 a las 19:00", LogicaInicio.textoDesde(LocalDateTime.of(2026, 11, 20, 19, 0), hoy));
        assertEquals("", LogicaInicio.textoDesde(null, hoy));
        assertEquals("Ver todos", LogicaInicio.textoVerTodos(5));
        assertEquals("Ver los 12", LogicaInicio.textoVerTodos(12));
        assertEquals("3 insumos están sin stock", LogicaInicio.textoSinStock(3));
        assertTrue(LogicaInicio.subtituloTop(true).contains("7 días"));
        assertTrue(LogicaInicio.subtituloTop(false).startsWith("Hoy"));
        assertEquals(0.5, LogicaInicio.proporcion(new BigDecimal("5"), new BigDecimal("10")), 1e-9);
        assertEquals(0, LogicaInicio.proporcion(new BigDecimal("5"), BigDecimal.ZERO), 1e-9);
        assertEquals(new BigDecimal("30.50"), LogicaInicio.totalEsperado(List.of(
                new InicioAdminResponse.CajaAbierta(1L, 1L, "A", null, "x", new BigDecimal("10.25"), false),
                new InicioAdminResponse.CajaAbierta(2L, 2L, "B", null, "y", new BigDecimal("20.25"), true))));
    }

    @Test
    void cuentaInsumosSinStock() {
        List<InsumoResponse> lista = List.of(insumo("0"), insumo("-1"), insumo("2"));
        assertEquals(2, LogicaInicio.contarSinStock(lista));
    }

    @Test
    void registrarCompraSoloQuienPuedeAbrirCompras() {
        assertTrue(LogicaInicio.puedeRegistrarCompra(Roles.COMPRAS));
        assertTrue(LogicaInicio.puedeRegistrarCompra(Roles.ADMINISTRADOR));
        assertFalse(LogicaInicio.puedeRegistrarCompra(Roles.ALMACEN));
        assertFalse(LogicaInicio.puedeRegistrarCompra(Roles.CAJERO));
    }

    private static List<Bloque> bloques(String rol) {
        return LogicaInicio.distribucion(rol).stream().map(Ubicacion::bloque).toList();
    }

    private static InsumoResponse insumo(String stock) {
        return new InsumoResponse(1L, null, "X", null, new BigDecimal(stock), new BigDecimal("5"), Estado.ACTIVO);
    }

    private static InicioAdminResponse admin(long borradores, List<InicioAdminResponse.Alerta> alertas) {
        return new InicioAdminResponse(new InicioAdminResponse.Hoy(BigDecimal.ZERO, 0, BigDecimal.ZERO, BigDecimal.ZERO,
                false), BigDecimal.ZERO, null, List.of(), List.of(), false, 0, List.of(), borradores, List.of(), alertas);
    }
}
