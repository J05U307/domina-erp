package com.domina.erp.ui.modulos.compras;

import com.domina.erp.compras.dto.CompraRequest;
import com.domina.erp.compras.dto.CompraResponse;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.dto.UnidadMedidaResumenResponse;
import com.domina.erp.inventario.entity.Magnitud;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaDocumentoCompraTest {

    private static final UnidadMedidaResumenResponse KG = new UnidadMedidaResumenResponse(1L, "Kilogramo", "kg");
    private static final UnidadMedidaResumenResponse L = new UnidadMedidaResumenResponse(4L, "Litro", "L");
    private static final UnidadMedidaResumenResponse UND = new UnidadMedidaResumenResponse(6L, "Unidad", "und");

    private static final List<UnidadMedidaResponse> CATALOGO = List.of(
            new UnidadMedidaResponse(1L, "Kilogramo", "kg", Magnitud.MASA, new BigDecimal("1000"), Estado.ACTIVO),
            new UnidadMedidaResponse(2L, "Gramo", "g", Magnitud.MASA, BigDecimal.ONE, Estado.ACTIVO),
            new UnidadMedidaResponse(3L, "Libra", "lb", Magnitud.MASA, new BigDecimal("453.6"), Estado.INACTIVO),
            new UnidadMedidaResponse(4L, "Litro", "L", Magnitud.VOLUMEN, new BigDecimal("1000"), Estado.ACTIVO),
            new UnidadMedidaResponse(5L, "Mililitro", "ml", Magnitud.VOLUMEN, BigDecimal.ONE, Estado.ACTIVO),
            new UnidadMedidaResponse(6L, "Unidad", "und", Magnitud.UNIDAD, BigDecimal.ONE, Estado.ACTIVO));

    private static LineaCompra linea(long id, String nombre, UnidadMedidaResumenResponse u, String cant, String costo) {
        return new LineaCompra(id, nombre, u, u, new BigDecimal(cant), costo == null ? null : new BigDecimal(costo), null);
    }

    @Test
    void unidadesCompatiblesSoloActivasDeLaMismaMagnitudConLaBasePrimero() {
        assertThat(LogicaDocumentoCompra.unidadesCompatibles(CATALOGO, KG))
                .extracting(UnidadMedidaResumenResponse::simbolo).containsExactly("kg", "g");
        assertThat(LogicaDocumentoCompra.unidadesCompatibles(CATALOGO, L))
                .extracting(UnidadMedidaResumenResponse::simbolo).containsExactly("L", "ml");
        assertThat(LogicaDocumentoCompra.unidadesCompatibles(CATALOGO, UND))
                .extracting(UnidadMedidaResumenResponse::simbolo).containsExactly("und");
    }

    @Test
    void sinCatalogoSoloLaBase() {
        assertThat(LogicaDocumentoCompra.unidadesCompatibles(null, KG)).containsExactly(KG);
        assertThat(LogicaDocumentoCompra.unidadesCompatibles(List.of(), KG)).containsExactly(KG);
        assertThat(LogicaDocumentoCompra.unidadesCompatibles(CATALOGO, null)).isEmpty();
    }

    @Test
    void subtotalYTotalProvisionales() {
        assertThat(LogicaDocumentoCompra.subtotalProvisional(new BigDecimal("2.5"), new BigDecimal("3.333")))
                .isEqualByComparingTo("8.33");
        assertThat(LogicaDocumentoCompra.subtotalProvisional(null, BigDecimal.ONE)).isEqualByComparingTo("0");
        List<LineaCompra> ls = List.of(linea(1, "Café", KG, "2", "62"), linea(2, "Leche", L, "12", "4.5"),
                linea(3, "Vasos", UND, "200", null));
        assertThat(LogicaDocumentoCompra.totalProvisional(ls)).isEqualByComparingTo("178.00");
    }

    @Test
    void totalDelBackendSiEstaGuardadaSinCambiosOConfirmada() {
        List<LineaCompra> ls = List.of(linea(1, "Café", KG, "2", "62"));
        CompraResponse guardada = new CompraResponse(5L, LocalDateTime.now(), null, "ana", null, null,
                new BigDecimal("130.00"), EstadoCompra.EN_PROCESO, true, null, null, List.of());
        assertThat(LogicaDocumentoCompra.totalAMostrar(guardada, true, false, ls)).isEqualByComparingTo("130.00");
        assertThat(LogicaDocumentoCompra.totalAMostrar(guardada, true, true, ls)).isEqualByComparingTo("124.00");
        assertThat(LogicaDocumentoCompra.totalAMostrar(guardada, false, true, ls)).isEqualByComparingTo("130.00");
        assertThat(LogicaDocumentoCompra.totalAMostrar(null, true, false, ls)).isEqualByComparingTo("124.00");
    }

    @Test
    void subtotalGuardadoSeUsaHastaQueSeEditaLaLinea() {
        LineaCompra guardada = new LineaCompra(1L, "Café", KG, KG, new BigDecimal("2"), new BigDecimal("62"),
                new BigDecimal("124.01"));
        assertThat(guardada.subtotal()).isEqualByComparingTo("124.01");
        assertThat(guardada.conCantidad(new BigDecimal("3")).subtotal()).isEqualByComparingTo("186.00");
        assertThat(guardada.sinSubtotal()).isEqualTo(guardada.conCosto(new BigDecimal("62")));
    }

    @Test
    void mensajesConSingularYPlural() {
        assertThat(LogicaDocumentoCompra.mensajeConfirmacion(3))
                .isEqualTo("Se sumará el stock de 3 insumos. La compra ya no podrá editarse.");
        assertThat(LogicaDocumentoCompra.mensajeConfirmacion(1)).startsWith("Se sumará el stock de 1 insumo.");
        assertThat(LogicaDocumentoCompra.mensajeConfirmada(3)).isEqualTo("Compra confirmada: 3 insumos actualizados");
        assertThat(LogicaDocumentoCompra.mensajeConfirmada(1)).isEqualTo("Compra confirmada: 1 insumo actualizado");
        assertThat(LogicaDocumentoCompra.insumosDistintos(List.of(linea(1, "A", KG, "1", "1"),
                linea(1, "A", KG, "2", "1"), linea(2, "B", L, "1", "1")))).isEqualTo(2);
    }

    @Test
    void validaciones() {
        assertThat(LogicaDocumentoCompra.validarLinea(linea(1, "A", KG, "0", "1"))).contains("mayor que cero");
        assertThat(LogicaDocumentoCompra.validarLinea(linea(1, "A", KG, "1", null))).contains("costo");
        assertThat(LogicaDocumentoCompra.validarLinea(linea(1, "A", KG, "1", "-1"))).contains("negativo");
        assertThat(LogicaDocumentoCompra.validarLinea(linea(1, "A", KG, "1", "0"))).isNull();
        LocalDate hoy = LocalDate.of(2026, 11, 22);
        assertThat(LogicaDocumentoCompra.validarFecha(hoy.plusDays(1), hoy)).isNotNull();
        assertThat(LogicaDocumentoCompra.validarFecha(hoy, hoy)).isNull();
        assertThat(LogicaDocumentoCompra.validarNumero("F001-1", null)).isNotNull();
        assertThat(LogicaDocumentoCompra.validarNumero("F001-1", TipoComprobante.FACTURA)).isNull();
        assertThat(LogicaDocumentoCompra.validarNumero(" ", null)).isNull();
    }

    @Test
    void costoInicialUsaElUltimoCostoOElPromedio() {
        InsumoResponse conUltimo = new InsumoResponse(1L, KG, "Café", null, BigDecimal.ONE, BigDecimal.ONE,
                Estado.ACTIVO, new BigDecimal("60"), new BigDecimal("62.123456"));
        InsumoResponse sinCostos = new InsumoResponse(1L, KG, "Café", null, BigDecimal.ONE, BigDecimal.ONE, Estado.ACTIVO);
        assertThat(LogicaDocumentoCompra.costoInicial(conUltimo)).isEqualByComparingTo("62.12");
        assertThat(LogicaDocumentoCompra.costoInicial(sinCostos)).isNull();
        LineaCompra nueva = LineaCompra.nueva(conUltimo);
        assertThat(nueva.unidad()).isEqualTo(KG);
        assertThat(nueva.cantidad()).isEqualByComparingTo("1");
    }

    @Test
    void requestConLineasPorUnidadDeCompra() {
        ProveedorResumenResponse p = new ProveedorResumenResponse(9L, "Andina SAC", null, null);
        LineaCompra l = linea(1, "Café", KG, "2", "62").conUnidad(new UnidadMedidaResumenResponse(2L, "Gramo", "g"));
        CompraRequest r = LogicaDocumentoCompra.request(p, LocalDate.of(2026, 11, 20), TipoComprobante.FACTURA,
                "  F001-9 ", List.of(l));
        assertThat(r.idProveedor()).isEqualTo(9L);
        assertThat(r.numeroDocumento()).isEqualTo("F001-9");
        assertThat(r.lineas()).singleElement().satisfies(x -> {
            assertThat(x.idUnidadCompra()).isEqualTo(2L);
            assertThat(x.cantidadCompra()).isEqualByComparingTo("2");
        });
        assertThat(LogicaDocumentoCompra.request(p, null, null, " ", List.of()).numeroDocumento()).isNull();
    }

    @Test
    void erroresDeLineaVanASuLinea() {
        List<LineaCompra> ls = List.of(linea(1, "Café en grano", KG, "2", "62"), linea(2, "Leche entera", L, "12", "4.5"));
        NegocioException inc = LogicaDocumentoCompra.mapearError(new ReglaNegocioException("UNIDAD_INCOMPATIBLE",
                "La unidad \"Kilogramo\" no es compatible con \"Leche entera\", que se mide en Litro"), ls);
        assertThat(inc.getDetalles()).extracting(DetalleError::campo).containsExactly("lineas[1].unidad");
        assertThat(inc.getCodigo()).isEqualTo("UNIDAD_INCOMPATIBLE");

        NegocioException inactiva = LogicaDocumentoCompra.mapearError(new ReglaNegocioException("UNIDAD_INACTIVA",
                "La unidad \"Libra\" (línea 1) no está activa"), ls);
        assertThat(inactiva.getDetalles()).extracting(DetalleError::campo).containsExactly("lineas[0].unidad");

        NegocioException insumo = LogicaDocumentoCompra.mapearError(new ReglaNegocioException("INSUMO_INACTIVO",
                "El insumo \"Café en grano\" está inactivo"), ls);
        assertThat(insumo.getDetalles()).extracting(DetalleError::campo).containsExactly("lineas[0].insumo");

        NegocioException cantidad = LogicaDocumentoCompra.mapearError(new ValidacionException(
                "La cantidad de \"Leche entera\" debe ser mayor que cero"), ls);
        assertThat(cantidad.getDetalles()).extracting(DetalleError::campo).containsExactly("lineas[1].cantidad");
    }

    @Test
    void erroresDeCabeceraVanASuCampo() {
        List<LineaCompra> ls = List.of();
        assertThat(LogicaDocumentoCompra.mapearError(new ReglaNegocioException("PROVEEDOR_INACTIVO",
                "El proveedor \"X\" está inactivo"), ls).getDetalles())
                .extracting(DetalleError::campo).containsExactly("proveedor");
        assertThat(LogicaDocumentoCompra.mapearError(new ValidacionException(
                "La fecha de la compra no puede ser futura"), ls).getDetalles())
                .extracting(DetalleError::campo).containsExactly("fecha");
        assertThat(LogicaDocumentoCompra.mapearError(new ValidacionException(
                "Indique el tipo de comprobante para el número F1"), ls).getDetalles())
                .extracting(DetalleError::campo).containsExactly("tipoDocumento");
    }

    @Test
    void erroresNoReconocidosOConDetallesNoCambian() {
        NegocioException otro = new ReglaNegocioException("COMPRA_NO_EDITABLE", "Ya está confirmada");
        assertThat(LogicaDocumentoCompra.mapearError(otro, List.of())).isSameAs(otro);
        NegocioException conDetalles = new ValidacionException(List.of(new DetalleError("lineas[0].cantidadCompra", "x")));
        assertThat(LogicaDocumentoCompra.mapearError(conDetalles, List.of())).isSameAs(conDetalles);
        NegocioException sinLinea = new ReglaNegocioException("UNIDAD_INCOMPATIBLE",
                "La unidad \"kg\" no es compatible con \"Otro\", que se mide en L");
        assertThat(LogicaDocumentoCompra.mapearError(sinLinea, List.of())).isSameAs(sinLinea);
    }

    @Test
    void titulos() {
        assertThat(LogicaDocumentoCompra.titulo(null)).isEqualTo("Nueva compra");
        assertThat(LogicaDocumentoCompra.titulo(new CompraResponse(12L, null, null, null, null, null, null,
                EstadoCompra.CONFIRMADA, false, null, null, List.of()))).isEqualTo("Compra N.º 12");
    }

    @Test
    void errorDeUnidadSugiereLasUnidadesValidas() {
        List<LineaCompra> ls = List.of(linea(1, "Leche entera", L, "12", "4.5"));
        NegocioException e = LogicaDocumentoCompra.mapearError(new ReglaNegocioException("UNIDAD_INCOMPATIBLE",
                "La unidad \"Kilogramo\" no es compatible con \"Leche entera\", que se mide en Litro"), ls,
                base -> LogicaDocumentoCompra.unidadesCompatibles(CATALOGO, base));
        assertThat(e.getDetalles()).singleElement().satisfies(d -> {
            assertThat(d.campo()).isEqualTo("lineas[0].unidad");
            assertThat(d.mensaje()).endsWith("Elige: Litro (L) o Mililitro (ml).");
        });
        assertThat(LogicaDocumentoCompra.sugerenciaUnidades(List.of(UND))).isEqualTo(". Elige: Unidad (und).");
        assertThat(LogicaDocumentoCompra.sugerenciaUnidades(List.of())).isEmpty();
    }
}
