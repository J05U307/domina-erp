package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ventas.dto.CajeroResumen;
import com.domina.erp.ventas.dto.VentaFiltro;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LogicaHistorialVentasTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 22);

    private static Filtros filtros(String busqueda) {
        Map<String, Object> m = new HashMap<>();
        m.put(LogicaHistorialVentas.CLAVE_FECHAS, RangoFechas.Rango.de(RangoFechas.Atajo.HOY, HOY));
        m.put(LogicaHistorialVentas.CLAVE_CLIENTE, new ClienteResumenResponse(7L, null, "Luis", null, null));
        m.put(LogicaHistorialVentas.CLAVE_MEDIO, new MedioPagoResponse(3L, "Yape", TipoMedioPago.DIGITAL, Estado.ACTIVO));
        m.put(LogicaHistorialVentas.CLAVE_CAJA, new CajaResponse(2L, "Caja 2", Estado.ACTIVO, true));
        m.put(LogicaHistorialVentas.CLAVE_CAJERO, new CajeroResumen(9L, "Ana"));
        if (busqueda != null) {
            m.put(Filtros.BUSQUEDA, busqueda);
        }
        return new Filtros(m);
    }

    @Test
    void filtroDelAdministradorIncluyeAlCajero() {
        VentaFiltro f = LogicaHistorialVentas.aFiltro(filtros("000128"), true);
        assertEquals(HOY, f.desde());
        assertEquals(HOY, f.hasta());
        assertEquals(7L, f.idCliente());
        assertEquals(9L, f.idUsuario());
        assertEquals(2L, f.idCaja());
        assertEquals(3L, f.idMedioPago());
        assertEquals(128L, f.numero());
        assertNull(f.estado());
        assertNull(f.idSesionCaja());
    }

    @Test
    void filtroDelCajeroNoEnviaCajero() {
        VentaFiltro f = LogicaHistorialVentas.aFiltro(filtros(null), false);
        assertNull(f.idUsuario());
        assertNull(f.numero());
        assertEquals(7L, f.idCliente());
    }

    @Test
    void filtrosVaciosNoFiltranNada() {
        VentaFiltro f = LogicaHistorialVentas.aFiltro(Filtros.VACIO, true);
        assertEquals(new VentaFiltro(null, null, null, null, null, null, null, null, null), f);
    }

    @Test
    void numeroBuscado() {
        assertNull(LogicaHistorialVentas.numeroBuscado(null));
        assertNull(LogicaHistorialVentas.numeroBuscado("  "));
        assertEquals(128L, LogicaHistorialVentas.numeroBuscado("128"));
        assertEquals(128L, LogicaHistorialVentas.numeroBuscado("000128"));
        assertEquals(128L, LogicaHistorialVentas.numeroBuscado("N.º 128"));
        assertEquals(128L, LogicaHistorialVentas.numeroBuscado("#128"));
        assertEquals(LogicaHistorialVentas.SIN_COINCIDENCIA, LogicaHistorialVentas.numeroBuscado("Luis"));
        assertEquals(LogicaHistorialVentas.SIN_COINCIDENCIA,
                LogicaHistorialVentas.numeroBuscado("1234567890123456789012"));
    }

    @Test
    void textosDeLasCeldas() {
        assertEquals("000128", LogicaHistorialVentas.textoNumero(128L));
        assertEquals("1234567", LogicaHistorialVentas.textoNumero(1234567L));
        assertEquals("—", LogicaHistorialVentas.textoNumero(null));
        assertEquals("Cliente ocasional", LogicaHistorialVentas.textoCliente(null));
        assertEquals("Cliente ocasional", LogicaHistorialVentas.textoCliente(" "));
        assertEquals("Luis Ramos", LogicaHistorialVentas.textoCliente(" Luis Ramos "));
        assertTrue(LogicaHistorialVentas.esOcasional(null));
        assertFalse(LogicaHistorialVentas.esOcasional("Luis"));
        assertEquals("Yape + Efectivo", LogicaHistorialVentas.textoMedios("Yape + Efectivo"));
        assertEquals("—", LogicaHistorialVentas.textoMedios(""));
    }

    @Test
    void columnasSegunElRol() {
        assertEquals(List.of("N.º", "Fecha y hora", "Cliente", "Cajero", "Caja", "Medios de pago", "Total"),
                LogicaHistorialVentas.columnas(true));
        assertEquals(List.of("N.º", "Fecha y hora", "Cliente", "Caja", "Medios de pago", "Total"),
                LogicaHistorialVentas.columnas(false));
        assertTrue(LogicaHistorialVentas.muestraCajero(true));
        assertFalse(LogicaHistorialVentas.muestraCajero(false));
        assertNotEquals(LogicaHistorialVentas.subtitulo(true), LogicaHistorialVentas.subtitulo(false));
        assertFalse(LogicaHistorialVentas.textoVacio(false).isBlank());
    }

    @Test
    void ordenPorDefectoLoMasReciente() {
        Pageable p = LogicaHistorialVentas.conOrdenPorDefecto(PageRequest.of(1, 20));
        assertEquals(Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")), p.getSort());
        assertEquals(1, p.getPageNumber());
        Pageable elegido = PageRequest.of(0, 20, Sort.by("total"));
        assertSame(elegido, LogicaHistorialVentas.conOrdenPorDefecto(elegido));
    }

    @Test
    void textoTotalesConCantidadYMonto() {
        assertEquals("12 ventas · S/ 540.20", LogicaHistorialVentas.textoTotales(
                new com.domina.erp.ventas.dto.ResumenHistorialResponse(12, new java.math.BigDecimal("540.20"))));
        assertEquals("1 venta · S/ 8.50", LogicaHistorialVentas.textoTotales(
                new com.domina.erp.ventas.dto.ResumenHistorialResponse(1, new java.math.BigDecimal("8.50"))));
    }
}
