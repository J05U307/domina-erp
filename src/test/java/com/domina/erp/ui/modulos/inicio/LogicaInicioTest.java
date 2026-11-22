package com.domina.erp.ui.modulos.inicio;

import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.shell.PaginaMenu;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LogicaInicioTest {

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
    void saludoCompletoConYSinNombres() {
        assertEquals("Buenos días, Ana", LogicaInicio.saludoCompleto(LocalTime.of(8, 0), " Ana "));
        assertEquals("Buenos días", LogicaInicio.saludoCompleto(LocalTime.of(8, 0), null));
    }

    @Test
    void accesosSoloConPaginasVisiblesYMaximoCuatro() {
        for (String rol : List.of(Roles.ADMINISTRADOR, Roles.ALMACEN, Roles.COMPRAS, Roles.CAJERO)) {
            List<PaginaMenu> accesos = LogicaInicio.accesosRapidos(rol);
            assertFalse(accesos.isEmpty(), rol);
            assertTrue(accesos.size() <= LogicaInicio.MAX_ACCESOS, rol);
            accesos.forEach(p -> assertTrue(p.visiblePara(rol), rol + " " + p));
        }
        assertEquals(List.of(PaginaMenu.POS_VENTAS, PaginaMenu.HISTORIAL_VENTAS, PaginaMenu.PRODUCTOS,
                PaginaMenu.CATEGORIAS), LogicaInicio.accesosRapidos(Roles.CAJERO));
        assertEquals(List.of(PaginaMenu.POS_VENTAS, PaginaMenu.HISTORIAL_VENTAS),
                LogicaInicio.accesosRapidos(Roles.ADMINISTRADOR).subList(0, 2));
        assertTrue(LogicaInicio.accesosRapidos("DESCONOCIDO").isEmpty());
    }

    @Test
    void visibilidadPorRol() {
        assertTrue(LogicaInicio.verKpisInsumos(Roles.ADMINISTRADOR));
        assertTrue(LogicaInicio.verKpisInsumos(Roles.ALMACEN));
        assertFalse(LogicaInicio.verKpisInsumos(Roles.COMPRAS));
        assertFalse(LogicaInicio.verKpisInsumos(Roles.CAJERO));
        assertTrue(LogicaInicio.verBajoStock(Roles.COMPRAS));
        assertFalse(LogicaInicio.verBajoStock(Roles.CAJERO));
        assertTrue(LogicaInicio.verMovimientos(Roles.ALMACEN));
        assertFalse(LogicaInicio.verMovimientos(Roles.COMPRAS));
        assertTrue(LogicaInicio.verCaja(Roles.CAJERO));
        assertTrue(LogicaInicio.verCaja(Roles.ADMINISTRADOR));
        assertFalse(LogicaInicio.verCaja(Roles.ALMACEN));
        assertFalse(LogicaInicio.verCaja(Roles.COMPRAS));
    }

    @Test
    void cuentaInsumosSinStock() {
        List<InsumoResponse> lista = List.of(insumo("0"), insumo("-1"), insumo("2"));
        assertEquals(2, LogicaInicio.contarSinStock(lista));
    }

    private static InsumoResponse insumo(String stock) {
        return new InsumoResponse(1L, null, "X", null, new BigDecimal(stock), new BigDecimal("5"), Estado.ACTIVO);
    }

    @Test
    void comprasEnBorradorSoloParaAdministradorYCompras() {
        assertTrue(LogicaInicio.verComprasBorrador(Roles.ADMINISTRADOR));
        assertTrue(LogicaInicio.verComprasBorrador(Roles.COMPRAS));
        assertFalse(LogicaInicio.verComprasBorrador(Roles.ALMACEN));
        assertFalse(LogicaInicio.verComprasBorrador(Roles.CAJERO));
        assertTrue(LogicaInicio.puedeRegistrarCompra(Roles.COMPRAS));
        assertFalse(LogicaInicio.puedeRegistrarCompra(Roles.ALMACEN));
    }

    @Test
    void ventasDeHoySoloParaQuienVende() {
        assertTrue(LogicaInicio.verVentasHoy(Roles.CAJERO));
        assertTrue(LogicaInicio.verVentasHoy(Roles.ADMINISTRADOR));
        assertFalse(LogicaInicio.verVentasHoy(Roles.ALMACEN));
        assertFalse(LogicaInicio.verVentasHoy(Roles.COMPRAS));
        assertEquals("Mis ventas de hoy", LogicaInicio.tituloVentasHoy(Roles.CAJERO));
        assertEquals("Ventas de hoy", LogicaInicio.tituloVentasHoy(Roles.ADMINISTRADOR));
    }
}
