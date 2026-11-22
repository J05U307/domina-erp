package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.modulos.ventas.LogicaDetalleVenta.Navegacion;
import com.domina.erp.ui.modulos.ventas.LogicaDetalleVenta.ResumenPagos;
import com.domina.erp.ventas.dto.ClienteVentaResponse;
import com.domina.erp.ventas.dto.DetalleVentaResponse;
import com.domina.erp.ventas.dto.PagoResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicaDetalleVentaTest {

    private static BigDecimal m(String v) {
        return new BigDecimal(v);
    }

    private static PagoResponse efectivo(String monto, String recibido, String vuelto) {
        return new PagoResponse(1L, 1L, "Efectivo", TipoMedioPago.EFECTIVO, m(monto),
                recibido == null ? null : m(recibido), vuelto == null ? null : m(vuelto), null);
    }

    private static PagoResponse yape(String monto, String ref) {
        return new PagoResponse(2L, 2L, "Yape", TipoMedioPago.DIGITAL, m(monto), null, null, ref);
    }

    // ------------------------------------------------------------------ textos

    @Test
    void tituloConSeisDigitos() {
        assertEquals("Venta N.º 000003", LogicaDetalleVenta.titulo(3));
        assertEquals("Venta N.º 1234567", LogicaDetalleVenta.titulo(1234567));
    }

    @Test
    void fechaCompletaConDiaYHora() {
        assertEquals("Domingo 22 de noviembre de 2026 · 14:05",
                LogicaDetalleVenta.fechaCompleta(LocalDateTime.of(2026, 11, 22, 14, 5, 33)));
        assertEquals("", LogicaDetalleVenta.fechaCompleta(null));
    }

    @Test
    void sesionConHoraDeApertura() {
        assertEquals("N.º 12 · abierta el 22/11/2026 a las 08:00",
                LogicaDetalleVenta.textoSesion(12L, LocalDateTime.of(2026, 11, 22, 8, 0)));
        assertEquals("N.º 12", LogicaDetalleVenta.textoSesion(12L, null));
        assertEquals("—", LogicaDetalleVenta.textoSesion(null, null));
    }

    @Test
    void clienteOcasionalYDocumento() {
        assertEquals("Cliente ocasional", LogicaDetalleVenta.nombreCliente(null));
        assertNull(LogicaDetalleVenta.documentoCliente(null));
        ClienteVentaResponse ana = new ClienteVentaResponse(1L, " Ana Pérez ", "12345678", TipoDocumento.DNI);
        assertEquals("Ana Pérez", LogicaDetalleVenta.nombreCliente(ana));
        assertEquals("DNI 12345678", LogicaDetalleVenta.documentoCliente(ana));
        assertEquals("Doc. X-1", LogicaDetalleVenta.documentoCliente(
                new ClienteVentaResponse(2L, "Otro", "X-1", TipoDocumento.OTRO)));
        assertNull(LogicaDetalleVenta.documentoCliente(new ClienteVentaResponse(3L, "Sin doc", " ", null)));
    }

    @Test
    void resumenDeProductosEnSingularYPlural() {
        DetalleVentaResponse una = new DetalleVentaResponse(1L, 1L, "Latte", "Chico", 1, m("8"), m("8"), "Bebidas");
        DetalleVentaResponse dos = new DetalleVentaResponse(2L, 2L, "Agua", "600 ml", 2, m("3"), m("6"), "Bebidas");
        assertEquals("1 producto · 1 unidad", LogicaDetalleVenta.resumenProductos(List.of(una)));
        assertEquals("2 productos · 3 unidades", LogicaDetalleVenta.resumenProductos(List.of(una, dos)));
    }

    @Test
    void insumoDescontadoConSignoMenosYUnidad() {
        assertEquals("− 18 g", LogicaDetalleVenta.cantidadDescontada(m("18.0000"), "g"));
        assertEquals("− 0.5 kg", LogicaDetalleVenta.cantidadDescontada(m("0.5"), "kg"));
        assertEquals("—", LogicaDetalleVenta.cantidadDescontada(null, "g"));
    }

    // ------------------------------------------------------------------ pagos

    @Test
    void recibidoYVueltoSoloEnEfectivo() {
        PagoResponse ef = efectivo("6", "10", "4");
        PagoResponse y = yape("4", "OP-77");
        assertEquals("S/ 10.00", LogicaDetalleVenta.textoRecibido(ef));
        assertEquals("S/ 4.00", LogicaDetalleVenta.textoVuelto(ef));
        assertEquals("—", LogicaDetalleVenta.textoRecibido(y));
        assertEquals("—", LogicaDetalleVenta.textoVuelto(y));
        // Efectivo exacto sin recibido: recibido = monto, vuelto 0.
        PagoResponse exacto = efectivo("3", null, null);
        assertEquals("S/ 3.00", LogicaDetalleVenta.textoRecibido(exacto));
        assertEquals("S/ 0.00", LogicaDetalleVenta.textoVuelto(exacto));
    }

    @Test
    void resumenDePagoMixto() {
        ResumenPagos r = LogicaDetalleVenta.resumenPagos(m("10"),
                List.of(yape("4", "OP-77"), efectivo("6", "10", "4")), null);
        assertEquals(m("10.00"), r.total());
        assertEquals(m("10.00"), r.totalPagado());
        assertEquals(m("4.00"), r.vuelto());
        assertTrue(r.cuadra());
        assertTrue(r.hayVuelto());
        assertEquals("2 pagos · Yape + Efectivo",
                LogicaDetalleVenta.resumenMedios(List.of(yape("4", null), efectivo("6", "10", "4"))));
    }

    @Test
    void resumenSinVueltoUsaElVueltoTotalDelBackend() {
        ResumenPagos r = LogicaDetalleVenta.resumenPagos(m("3"), List.of(efectivo("3", null, null)), m("0"));
        assertFalse(r.hayVuelto());
        assertEquals(m("0.00"), r.vuelto());
        assertEquals("1 pago · Efectivo", LogicaDetalleVenta.resumenMedios(List.of(efectivo("3", null, null))));
        assertEquals("Sin pagos registrados", LogicaDetalleVenta.resumenMedios(List.of()));
    }

    // ------------------------------------------------------------- navegación

    @Test
    void navegacionAnteriorYSiguiente() {
        Navegacion n = Navegacion.de(List.of(9L, 7L, 5L), 7L);
        assertTrue(n.activa());
        assertEquals(7L, n.actual());
        assertEquals("2 de 3", n.posicion());
        assertEquals(9L, n.anterior().actual());
        assertEquals(5L, n.siguiente().actual());
        Navegacion ultima = n.siguiente();
        assertFalse(ultima.haySiguiente());
        assertSame(ultima, ultima.siguiente());
        Navegacion primera = n.anterior();
        assertFalse(primera.hayAnterior());
        assertSame(primera, primera.anterior());
        assertEquals("1 de 3", primera.posicion());
        assertEquals(5L, n.en(5L).actual());
    }

    @Test
    void sinListaOVentaFueraDeLaListaNoHayFlechas() {
        Navegacion sola = Navegacion.de(List.of(1L, 2L), 99L);
        assertFalse(sola.activa());
        assertNull(sola.actual());
        assertEquals("", sola.posicion());
        assertFalse(sola.hayAnterior());
        assertFalse(sola.haySiguiente());
        assertFalse(Navegacion.de(List.of(4L), 4L).activa());
        assertFalse(Navegacion.de(null, 4L).activa());
        assertThrows(IllegalArgumentException.class, () -> new Navegacion(List.of(1L), 3));
    }
}
