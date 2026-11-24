package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.dto.TotalMedioPago;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.complejos.AsistenteCierreCaja;
import com.domina.erp.ui.shell.Sidebar;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicaCajaTest {

    /** Domingo 22/11/2026. */
    private static final LocalDate HOY = LocalDate.of(2026, 11, 22);
    private static final CajaResponse CAJA = new CajaResponse(1L, "Caja 1", Estado.ACTIVO, true);

    private static EstadoCajaResponse abierta(LocalDateTime desde, boolean otroDia) {
        return new EstadoCajaResponse(true, CAJA, true, 7L, desde, "Ana Pérez", otroDia);
    }

    private static EstadoCajaResponse cerrada() {
        return new EstadoCajaResponse(true, new CajaResponse(1L, "Caja 1", Estado.ACTIVO, false), false,
                null, null, null, false);
    }

    private static EstadoCajaResponse sinConfigurar() {
        return new EstadoCajaResponse(false, null, false, null, null, null, false);
    }

    @Test
    void textoDelIndicador() {
        assertEquals("Caja abierta desde 08:00",
                LogicaCaja.textoIndicador(abierta(HOY.atTime(8, 0), false), HOY));
        assertEquals("Caja abierta desde ayer",
                LogicaCaja.textoIndicador(abierta(HOY.minusDays(1).atTime(20, 15), true), HOY));
        assertEquals("Caja abierta desde el 19/11",
                LogicaCaja.textoIndicador(abierta(LocalDateTime.of(2026, 11, 19, 9, 5), true), HOY));
        assertEquals("Caja cerrada", LogicaCaja.textoIndicador(cerrada(), HOY));
        assertEquals("Caja sin elegir", LogicaCaja.textoIndicador(sinConfigurar(), HOY));
    }

    @Test
    void indicadorDelSidebar() {
        Sidebar.IndicadorCaja hoy = LogicaCaja.indicador(abierta(HOY.atTime(8, 0), false), HOY);
        assertEquals(Sidebar.EstadoIndicador.ABIERTA, hoy.estado());
        assertEquals("Caja abierta desde 08:00 · Caja 1", hoy.tooltip());

        Sidebar.IndicadorCaja ayer = LogicaCaja.indicador(abierta(HOY.minusDays(1).atTime(8, 0), true), HOY);
        assertEquals(Sidebar.EstadoIndicador.AVISO, ayer.estado());
        // Aunque el backend no lo marque, una fecha anterior a hoy es "otro día".
        assertEquals(Sidebar.EstadoIndicador.AVISO,
                LogicaCaja.indicador(abierta(HOY.minusDays(2).atTime(8, 0), false), HOY).estado());

        assertEquals(Sidebar.EstadoIndicador.CERRADA, LogicaCaja.indicador(cerrada(), HOY).estado());
        assertEquals("Caja sin elegir", LogicaCaja.indicador(sinConfigurar(), HOY).tooltip());
        assertNull(LogicaCaja.indicador(null, HOY));
    }

    @Test
    void avisoYDetalleDeLaSesion() {
        LocalDateTime sabado = LocalDateTime.of(2026, 11, 21, 8, 0);
        assertEquals("sáb 21/11 08:00", LogicaCaja.fechaCorta(sabado));
        assertEquals("Esta caja está abierta desde el sáb 21/11 08:00. Ciérrala para empezar un nuevo día.",
                LogicaCaja.avisoOtroDia(sabado));
        assertEquals("Abierta por Ana Pérez · hoy desde las 08:00",
                LogicaCaja.detalleSesion("Ana Pérez", HOY.atTime(8, 0), HOY));
        assertEquals("Abierta por Ana · ayer desde las 08:00", LogicaCaja.detalleSesion(" Ana ", sabado, HOY));
        assertEquals("Abierta · desde el jue 19/11 07:30",
                LogicaCaja.detalleSesion(null, LocalDateTime.of(2026, 11, 19, 7, 30), HOY));
        assertTrue(LogicaCaja.deOtroDia(abierta(sabado, false), HOY));
        assertFalse(LogicaCaja.deOtroDia(abierta(HOY.atTime(0, 1), false), HOY));
        assertFalse(LogicaCaja.deOtroDia(cerrada(), HOY));
    }

    @Test
    void textosDeInicio() {
        assertEquals("Caja 1 · abierta hoy desde las 08:00",
                LogicaCaja.textoInicioAbierta("Caja 1", HOY.atTime(8, 0), HOY));
        assertEquals("Abierta ayer desde las 22:00",
                LogicaCaja.textoInicioAbierta(null, HOY.minusDays(1).atTime(22, 0), HOY));
        assertTrue(LogicaCaja.avisoInicio(abierta(HOY.minusDays(1).atTime(8, 0), true), HOY));
        assertFalse(LogicaCaja.avisoInicio(cerrada(), HOY));
    }

    @Test
    void cajasElegiblesSoloActivas() {
        CajaResponse inactiva = new CajaResponse(2L, "Vieja", Estado.INACTIVO, false);
        assertEquals(List.of(CAJA), LogicaCaja.cajasElegibles(List.of(CAJA, inactiva)));
        assertTrue(LogicaCaja.cajasElegibles(null).isEmpty());
        assertEquals("Abierta", LogicaCaja.estadoCajaSelector(CAJA));
        assertEquals("Cerrada", LogicaCaja.estadoCajaSelector(inactiva));
    }

    @Test
    void mensajesDeResultado() {
        assertEquals("Caja cerrada. Cuadró exacto.", LogicaCaja.mensajeCierre(new BigDecimal("0.00")));
        assertEquals("Caja cerrada con S/ 2.50 de sobrante", LogicaCaja.mensajeCierre(new BigDecimal("2.5")));
        assertEquals("Caja cerrada con S/ 3.00 de faltante", LogicaCaja.mensajeCierre(new BigDecimal("-3")));
        assertEquals(Tono.EXITO, LogicaCaja.tonoCierre(BigDecimal.ZERO));
        assertEquals(Tono.ADVERTENCIA, LogicaCaja.tonoCierre(new BigDecimal("-1")));
        assertEquals("Caja abierta con S/ 100.00", LogicaCaja.mensajeApertura(new BigDecimal("100")));
        assertEquals("Egreso de S/ 20.00 registrado",
                LogicaCaja.mensajeMovimiento(TipoMovimientoCaja.EGRESO, new BigDecimal("20")));
        assertEquals("Ingreso de S/ 5.00 registrado",
                LogicaCaja.mensajeMovimiento(TipoMovimientoCaja.INGRESO, new BigDecimal("5")));
        assertEquals("− S/ 20.00", LogicaCaja.montoConSigno(TipoMovimientoCaja.EGRESO, new BigDecimal("20")));
        assertEquals("+ S/ 5.00", LogicaCaja.montoConSigno(TipoMovimientoCaja.INGRESO, new BigDecimal("5")));
        assertEquals("1 cobro", LogicaCaja.detalleMedio(
                new TotalMedioPago("Yape", TipoMedioPago.DIGITAL, BigDecimal.TEN, 1)));
        assertEquals("4 cobros", LogicaCaja.detalleMedio(
                new TotalMedioPago("Yape", TipoMedioPago.DIGITAL, BigDecimal.TEN, 4)));
    }

    @Test
    void erroresDelCierre() {
        ValidacionException obs = new ValidacionException("Explique la diferencia",
                List.of(new DetalleError("observacion", "Explique la diferencia de -3.00")));
        assertEquals("Explique la diferencia de -3.00", LogicaCaja.mensajeErrorCierre(obs));
        ReglaNegocioException cerrada = new ReglaNegocioException("CAJA_CERRADA", "La caja está cerrada");
        assertEquals("La caja está cerrada", LogicaCaja.mensajeErrorCierre(cerrada));
        assertTrue(LogicaCaja.cambioDeEstado(cerrada));
        assertFalse(LogicaCaja.cambioDeEstado(obs));
        assertEquals("No se pudo cerrar la caja. Inténtalo de nuevo.",
                LogicaCaja.mensajeErrorCierre(new IllegalStateException("x")));
    }

    @Test
    void datosDelAsistenteDesdeLaSesion() {
        SesionCajaResponse s = new SesionCajaResponse(7L, CAJA, 1L, "Ana", HOY.atTime(8, 0),
                new BigDecimal("100"), new BigDecimal("250"), new BigDecimal("20"), new BigDecimal("30"),
                new BigDecimal("340"),
                List.of(new TotalMedioPago("Yape", TipoMedioPago.DIGITAL, new BigDecimal("80"), 3)),
                new BigDecimal("80"), false);
        AsistenteCierreCaja.DatosCierre d = LogicaCaja.datosCierre(s);
        assertEquals(0, new BigDecimal("340").compareTo(d.esperado()));
        assertEquals("Yape", d.otrosMedios().get(0).nombre());
        assertEquals(0, new BigDecimal("80").compareTo(d.totalOtrosMedios()));
    }

    @Test
    void columnasDeLaRejillaDeKpis() {
        assertEquals(4, PantallaCaja.RejillaIgual.columnas(900, 4, 210, 12));
        assertEquals(2, PantallaCaja.RejillaIgual.columnas(600, 4, 200, 12));
        assertEquals(1, PantallaCaja.RejillaIgual.columnas(300, 4, 200, 12));
        // Nunca 3 con 4 elementos (dejaría un hueco en la segunda fila).
        assertEquals(2, PantallaCaja.RejillaIgual.columnas(700, 4, 200, 12));
    }
}
