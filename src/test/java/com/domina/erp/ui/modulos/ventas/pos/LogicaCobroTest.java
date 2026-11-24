package com.domina.erp.ui.modulos.ventas.pos;

import com.domina.erp.configuracion.entity.TipoMedioPago;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogicaCobroTest {

    private static final MedioPagoPos EFECTIVO = new MedioPagoPos(1, "Efectivo", TipoMedioPago.EFECTIVO);
    private static final MedioPagoPos YAPE = new MedioPagoPos(2, "Yape", TipoMedioPago.DIGITAL);
    private static final MedioPagoPos TARJETA = new MedioPagoPos(3, "Tarjeta", TipoMedioPago.TARJETA);

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static PagoUi efectivo(String monto, String recibido) {
        return new PagoUi(EFECTIVO, d(monto), recibido == null ? null : d(recibido), null);
    }

    private static PagoUi yape(String monto) {
        return new PagoUi(YAPE, d(monto), null, "123");
    }

    @Test
    void pagadoYFaltaSumanMontos() {
        List<PagoUi> pagos = List.of(yape("20"), efectivo("10.50", null));
        assertThat(LogicaCobro.pagado(pagos)).isEqualByComparingTo("30.50");
        assertThat(LogicaCobro.falta(d("47.00"), pagos)).isEqualByComparingTo("16.50");
        assertThat(LogicaCobro.exceso(d("47.00"), pagos)).isEqualByComparingTo("0");
    }

    @Test
    void sinPagosFaltaTodo() {
        assertThat(LogicaCobro.falta(d("12.40"), List.of())).isEqualByComparingTo("12.40");
        assertThat(LogicaCobro.cuadra(d("12.40"), List.of())).isFalse();
    }

    @Test
    void excesoNoCuadraYFaltaEsCero() {
        List<PagoUi> pagos = List.of(yape("50"));
        assertThat(LogicaCobro.falta(d("47"), pagos)).isEqualByComparingTo("0");
        assertThat(LogicaCobro.exceso(d("47"), pagos)).isEqualByComparingTo("3");
        assertThat(LogicaCobro.cuadra(d("47"), pagos)).isFalse();
    }

    @Test
    void vueltoSoloDelEfectivo() {
        List<PagoUi> pagos = List.of(yape("20.00"), efectivo("27.00", "50.00"));
        assertThat(LogicaCobro.vuelto(pagos)).isEqualByComparingTo("23.00");
        assertThat(LogicaCobro.cuadra(d("47.00"), pagos)).isTrue();
        // Recibido en digital se ignora.
        assertThat(new PagoUi(YAPE, d("10"), d("20"), null).recibido()).isNull();
    }

    @Test
    void recibidoVacioEsMontoExactoSinVuelto() {
        List<PagoUi> pagos = List.of(efectivo("47", null));
        assertThat(LogicaCobro.vuelto(pagos)).isEqualByComparingTo("0");
        assertThat(LogicaCobro.cuadra(d("47.00"), pagos)).isTrue();
    }

    @Test
    void recibidoMenorAlMontoNoCuadra() {
        PagoUi p = efectivo("47", "40");
        assertThat(LogicaCobro.problema(p)).isEqualTo("El recibido no cubre el monto");
        assertThat(LogicaCobro.vuelto(p)).isEqualByComparingTo("0");
        assertThat(LogicaCobro.cuadra(d("47"), List.of(p))).isFalse();
    }

    @Test
    void montoCeroONegativoNoCuadra() {
        List<PagoUi> pagos = List.of(efectivo("47", null), new PagoUi(TARJETA, BigDecimal.ZERO, null, null));
        assertThat(LogicaCobro.problema(pagos.get(1))).isNotNull();
        assertThat(LogicaCobro.cuadra(d("47"), pagos)).isFalse();
        assertThat(LogicaCobro.problema(new PagoUi(TARJETA, null, null, null))).isNotNull();
    }

    @Test
    void cuadraComparaSinEscala() {
        assertThat(LogicaCobro.cuadra(d("8.5"), List.of(yape("8.50")))).isTrue();
        assertThat(LogicaCobro.cuadra(d("8.50"), List.of(yape("8.49")))).isFalse();
        assertThat(LogicaCobro.cuadra(BigDecimal.ZERO, List.of(yape("1")))).isFalse();
    }

    @Test
    void montoExactoCompletaLaLineaSeleccionada() {
        List<PagoUi> pagos = List.of(yape("20"), efectivo("5", null), new PagoUi(TARJETA, d("3"), null, null));
        assertThat(LogicaCobro.montoExacto(d("47"), pagos, 1)).isEqualByComparingTo("24");
        assertThat(LogicaCobro.montoExacto(d("47"), pagos, 0)).isEqualByComparingTo("39");
        // Si los demás ya superan el total, nunca negativo.
        assertThat(LogicaCobro.montoExacto(d("10"), List.of(yape("20"), efectivo("1", null)), 1))
                .isEqualByComparingTo("0");
    }

    @Test
    void montoInicialEsLoQueFalta() {
        assertThat(LogicaCobro.montoInicial(d("47"), List.of(yape("20")))).isEqualByComparingTo("27");
        assertThat(LogicaCobro.montoInicial(d("47"), List.of(yape("50")))).isEqualByComparingTo("0");
    }
}
