package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.catalogo.dto.CategoriaResumenResponse;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.modulos.ventas.pos.ErrorCobro;
import com.domina.erp.ui.modulos.ventas.pos.LineaCarrito;
import com.domina.erp.ui.modulos.ventas.pos.MedioPagoPos;
import com.domina.erp.ui.modulos.ventas.pos.PagoUi;
import com.domina.erp.ui.modulos.ventas.pos.ProductoPos;
import com.domina.erp.ui.modulos.ventas.pos.VariantePos;
import com.domina.erp.ventas.dto.CotizacionResponse;
import com.domina.erp.ventas.dto.FaltanteStock;
import com.domina.erp.ventas.dto.LineaCotizadaResponse;
import com.domina.erp.ventas.dto.LineaNoDisponibleResponse;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.ProductoVentaResponse;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.VarianteVentaResponse;
import com.domina.erp.ventas.service.StockInsuficienteException;
import com.domina.erp.ventas.service.VentaService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaPosTest {

    private static final VariantePos LATTE_G = new VariantePos(22, "Latte", "Grande", new BigDecimal("9.00"));
    private static final VariantePos AGUA = new VariantePos(71, "Agua", "", new BigDecimal("3.00"));
    private static final MedioPagoPos EFECTIVO = new MedioPagoPos(1, "Efectivo", TipoMedioPago.EFECTIVO);
    private static final MedioPagoPos YAPE = new MedioPagoPos(2, "Yape", TipoMedioPago.DIGITAL);

    @Test
    void catalogoAProductosConCategoriaYSinProductosVacios() {
        List<ProductoVentaResponse> catalogo = List.of(
                new ProductoVentaResponse(2L, "Latte", new CategoriaResumenResponse(5L, "Calientes"),
                        TipoProducto.PREPARADO, List.of(new VarianteVentaResponse(21L, "Mediano", new BigDecimal("8")),
                                new VarianteVentaResponse(22L, "Grande", new BigDecimal("9")))),
                new ProductoVentaResponse(3L, "Sin variantes", null, TipoProducto.PREPARADO, List.of()),
                new ProductoVentaResponse(7L, "Agua", null, TipoProducto.REVENTA,
                        List.of(new VarianteVentaResponse(71L, null, new BigDecimal("3")))));
        List<ProductoPos> r = LogicaPos.productos(catalogo);
        assertThat(r).extracting(ProductoPos::nombre).containsExactly("Latte", "Agua");
        assertThat(r.get(0).categoria()).isEqualTo("Calientes");
        assertThat(r.get(0).variantes()).extracting(VariantePos::nombreCompleto)
                .containsExactly("Latte Mediano", "Latte Grande");
        assertThat(r.get(1).categoria()).isEqualTo("Otros");
        assertThat(r.get(1).variantes().get(0).nombreCompleto()).isEqualTo("Agua");
        assertThat(LogicaPos.productos(null)).isEmpty();
    }

    @Test
    void soloMediosActivos() {
        List<MedioPagoPos> m = LogicaPos.mediosActivos(List.of(
                new MedioPagoResponse(1L, "Efectivo", TipoMedioPago.EFECTIVO, Estado.ACTIVO),
                new MedioPagoResponse(2L, "Plin", TipoMedioPago.DIGITAL, Estado.INACTIVO),
                new MedioPagoResponse(3L, "Yape", TipoMedioPago.DIGITAL, Estado.ACTIVO)));
        assertThat(m).extracting(MedioPagoPos::nombre).containsExactly("Efectivo", "Yape");
    }

    @Test
    void registroConClienteLineasEnterasYRecibidoSoloEnEfectivo() {
        ClienteResumenResponse c = new ClienteResumenResponse(9L, TipoCliente.PERSONA, "Ana Díaz",
                TipoDocumento.DNI, "12345678");
        List<LineaCarrito> carrito = List.of(new LineaCarrito(LATTE_G, 2), new LineaCarrito(AGUA, 1));
        List<PagoUi> pagos = List.of(
                new PagoUi(YAPE, new BigDecimal("10.00"), new BigDecimal("99"), "0045"),
                new PagoUi(EFECTIVO, new BigDecimal("11.00"), new BigDecimal("20.00"), null));
        RegistrarVentaRequest r = LogicaPos.registro(c, carrito, pagos);
        assertThat(r.idCliente()).isEqualTo(9L);
        assertThat(r.detalles()).extracting(d -> d.idVariante()).containsExactly(22L, 71L);
        assertThat(r.detalles().get(0).cantidad()).isEqualByComparingTo("2");
        assertThat(r.pagos()).containsExactly(
                new PagoRequest(2L, new BigDecimal("10.00"), null, "0045"),
                new PagoRequest(1L, new BigDecimal("11.00"), new BigDecimal("20.00"), null));
        assertThat(LogicaPos.registro(null, carrito, pagos).idCliente()).isNull();
    }

    @Test
    void cotizacionDaPreciosVigentesYAvisosDeNoDisponibles() {
        CotizacionResponse c = new CotizacionResponse(
                List.of(new LineaCotizadaResponse(22L, "Latte", "Grande", 2, new BigDecimal("10.00"),
                        new BigDecimal("20.00"))),
                new BigDecimal("20.00"),
                List.of(new LineaNoDisponibleResponse(71L, "Agua", "La variante está inactiva"),
                        new LineaNoDisponibleResponse(99L, null, null)));
        List<LineaCarrito> carrito = List.of(new LineaCarrito(LATTE_G, 2), new LineaCarrito(AGUA, 1));
        assertThat(LogicaPos.preciosVigentes(c)).containsEntry(22L, new BigDecimal("10.00")).hasSize(1);
        assertThat(LogicaPos.noDisponibles(c)).containsExactlyInAnyOrder(71L, 99L);
        assertThat(LogicaPos.avisosNoDisponibles(c, carrito)).containsExactly(
                "Se quitó Agua del carrito: la variante está inactiva",
                "Se quitó un producto del carrito: ya no está a la venta");
    }

    @Test
    void errorDeStockConFaltantes() {
        StockInsuficienteException ex = new StockInsuficienteException(List.of(
                new FaltanteStock(4L, "Leche entera", new BigDecimal("0.6"), new BigDecimal("0.25"), "L")));
        ErrorCobro e = LogicaPos.errorCobro(new CompletionException(ex));
        assertThat(e.tipo()).isEqualTo(ErrorCobro.Tipo.STOCK_INSUFICIENTE);
        assertThat(e.faltantes()).containsExactly(
                new ErrorCobro.Faltante("Leche entera", new BigDecimal("0.6"), new BigDecimal("0.25"), "L"));
    }

    @Test
    void errorDeCajaYOtros() {
        ErrorCobro cerrada = LogicaPos.errorCobro(new ReglaNegocioException(CajaService.CAJA_CERRADA, "x"));
        assertThat(cerrada.tipo()).isEqualTo(ErrorCobro.Tipo.CAJA_CERRADA);
        assertThat(LogicaPos.esErrorDeCaja(cerrada)).isTrue();
        ErrorCobro sinCaja = LogicaPos.errorCobro(new ReglaNegocioException(CajaService.CAJA_NO_CONFIGURADA, "x"));
        assertThat(sinCaja.tipo()).isEqualTo(ErrorCobro.Tipo.CAJA_CERRADA);
        assertThat(sinCaja.mensaje()).contains("caja asignada");

        ErrorCobro inactivo = LogicaPos.errorCobro(new ReglaNegocioException("CLIENTE_INACTIVO", "El cliente está inactivo"));
        assertThat(inactivo.tipo()).isEqualTo(ErrorCobro.Tipo.OTRO);
        assertThat(inactivo.mensaje()).isEqualTo("El cliente está inactivo");
        assertThat(LogicaPos.esErrorDeCaja(inactivo)).isFalse();

        ErrorCobro cuadre = LogicaPos.errorCobro(new ReglaNegocioException(VentaService.PAGOS_NO_CUADRAN,
                "Los pagos no cuadran con el total"));
        assertThat(cuadre.mensaje()).startsWith("Los pagos no cuadran").contains("pulsa Cobrar otra vez");

        ErrorCobro raro = LogicaPos.errorCobro(new IllegalStateException("boom"));
        assertThat(raro.tipo()).isEqualTo(ErrorCobro.Tipo.OTRO);
        assertThat(raro.mensaje()).doesNotContain("boom");
    }

    @Test
    void motivoYBannerDeCaja() {
        CajaResponse caja = new CajaResponse(1L, "Caja 1", Estado.ACTIVO, false);
        EstadoCajaResponse abierta = new EstadoCajaResponse(true, caja, true, 5L, null, "ana", false);
        EstadoCajaResponse cerrada = new EstadoCajaResponse(true, caja, false, null, null, null, false);
        EstadoCajaResponse sinCaja = new EstadoCajaResponse(false, null, false, null, null, null, false);
        assertThat(LogicaPos.motivoCaja(abierta)).isNull();
        assertThat(LogicaPos.motivoCaja(null)).isNull();
        assertThat(LogicaPos.motivoCaja(cerrada)).isEqualTo("Abre la caja para vender");
        assertThat(LogicaPos.motivoCaja(sinCaja)).isEqualTo("Elige la caja de esta PC para vender");
        assertThat(LogicaPos.textoBannerCaja(cerrada)).startsWith("Abre la caja para vender").contains("Caja 1");
        assertThat(LogicaPos.textoBannerCaja(sinCaja)).startsWith("Abre la caja para vender");
        assertThat(LogicaPos.textoBannerCaja(abierta)).isNull();
    }

    @Test
    void textos() {
        assertThat(LogicaPos.textoCantidadVentas(0)).isEqualTo("Sin ventas aún");
        assertThat(LogicaPos.textoCantidadVentas(1)).isEqualTo("1 venta");
        assertThat(LogicaPos.textoCantidadVentas(12)).isEqualTo("12 ventas");
        assertThat(LogicaPos.resumenCarrito(List.of(new LineaCarrito(LATTE_G, 2), new LineaCarrito(AGUA, 1))))
                .isEqualTo("3 ítems · S/ 21.00");
        assertThat(LogicaPos.resumenCarrito(List.of(new LineaCarrito(AGUA, 1)))).isEqualTo("1 ítem · S/ 3.00");
    }
}
