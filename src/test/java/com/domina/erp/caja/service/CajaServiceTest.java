package com.domina.erp.caja.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.caja.dto.CierreCajaRequest;
import com.domina.erp.caja.dto.CierreCajaResponse;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.dto.MovimientoCajaFiltro;
import com.domina.erp.caja.dto.MovimientoCajaRequest;
import com.domina.erp.caja.dto.SesionCajaFiltro;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.dto.TotalMedioPago;
import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.SesionCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.caja.repository.CajaRepository;
import com.domina.erp.caja.repository.SesionCajaRepository;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class CajaServiceTest {

    @Autowired private CajaService cajaService;
    @Autowired private CajaLocal cajaLocal;
    @Autowired private CajaRepository cajaRepository;
    @Autowired private SesionCajaRepository sesionCajaRepository;
    @Autowired private UsuarioService usuarioService;
    @Autowired private RolRepository rolRepository;
    @Autowired private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private SesionUsuario sesionUsuario;
    @Autowired private JdbcTemplate jdbc;

    private Long principal;

    @BeforeEach
    void preparar() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        cajaLocal.guardar(null);
        principal = jdbc.queryForObject("select id_caja from caja where nombre = 'Caja principal'", Long.class);
        cajaService.usarCaja(principal);
    }

    @AfterEach
    void limpiar() {
        cajaLocal.guardar(null);
        sesionUsuario.cerrar();
    }

    // ------------------------------------------------------------------ apoyo

    private static BigDecimal m(String valor) {
        return new BigDecimal(valor);
    }

    private static void igual(String esperado, BigDecimal real) {
        assertEquals(0, m(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    private static void codigo(String codigo, Executable accion) {
        NegocioException ex = assertThrows(NegocioException.class, accion);
        assertEquals(codigo, ex.getCodigo(), ex.getMessage());
    }

    private Long iniciarCon(String rol, String username) {
        Long idRol = rolRepository.findByNombre(rol).orElseThrow().getId();
        Long id = usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", rol, username, "clave123")).id();
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest(username, "clave123"));
        return id;
    }

    private Long abrir(String monto) {
        return cajaService.abrir(new AperturaCajaRequest(m(monto))).id();
    }

    private void movimiento(TipoMovimientoCaja tipo, String monto) {
        cajaService.registrarMovimiento(new MovimientoCajaRequest(tipo, m(monto), "Prueba " + tipo));
    }

    private Long medio(String nombre) {
        return jdbc.queryForObject("select id_medio_pago from medio_pago where nombre = ?", Long.class, nombre);
    }

    /** Simula una venta (aún no hay backend de ventas) con sus pagos: {medio, monto, recibido}. */
    private void venta(Long idSesion, String estado, Object[]... pagos) {
        Long idUsuario = sesionUsuario.getUsuario().id();
        jdbc.update("insert into venta (id_usuario, id_sesion_caja, subtotal, total, estado) values (?, ?, 0, 0, ?)",
                idUsuario, idSesion, estado);
        Long idVenta = jdbc.queryForObject("select max(id_venta) from venta", Long.class);
        for (Object[] pago : pagos) {
            BigDecimal monto = m((String) pago[1]);
            BigDecimal recibido = pago.length > 2 ? m((String) pago[2]) : null;
            BigDecimal vuelto = recibido == null ? null : recibido.subtract(monto);
            jdbc.update("insert into pago (id_venta, id_medio_pago, monto, monto_recibido, vuelto) values (?, ?, ?, ?, ?)",
                    idVenta, medio((String) pago[0]), monto, recibido, vuelto);
        }
    }

    private static Object[] pago(String medio, String monto, String... recibido) {
        return recibido.length == 0 ? new Object[]{medio, monto} : new Object[]{medio, monto, recibido[0]};
    }

    // ------------------------------------------------------------------ caja de esta PC

    @Test
    void sinCajaConfiguradaNoSePuedeAbrir() {
        cajaLocal.guardar(null);
        EstadoCajaResponse estado = cajaService.estado();
        assertFalse(estado.configurada());
        assertNull(estado.caja());
        assertTrue(cajaService.cajaDeEstaPc().isEmpty());
        assertTrue(cajaService.sesionActual().isEmpty());
        codigo(CajaService.CAJA_NO_CONFIGURADA, () -> abrir("10"));
    }

    @Test
    void usarCajaLaRecuerdaEnEstaPc() {
        CajaResponse caja = cajaService.cajaDeEstaPc().orElseThrow();
        assertEquals(principal, caja.id());
        EstadoCajaResponse estado = cajaService.estado();
        assertTrue(estado.configurada());
        assertFalse(estado.abierta());
        assertEquals(principal, cajaLocal.idCaja().orElseThrow());
    }

    // ------------------------------------------------------------------ fórmula del esperado

    @Test
    void esperadoSumaInicialEfectivoEIngresosYRestaEgresos() {
        Long idSesion = abrir("100");
        movimiento(TipoMovimientoCaja.INGRESO, "50.255");   // → 50.26 (HALF_UP)
        movimiento(TipoMovimientoCaja.EGRESO, "20");
        // Venta confirmada: 30 en efectivo (recibió 50, vuelto 20) + 15 por Yape.
        venta(idSesion, "CONFIRMADA", pago("Efectivo", "30", "50"), pago("Yape", "15"));
        venta(idSesion, "CONFIRMADA", pago("Tarjeta", "12.50"), pago("Yape", "5"));
        // Venta en proceso: no cobró nada todavía.
        venta(idSesion, "EN_PROCESO", pago("Efectivo", "999"));

        SesionCajaResponse s = cajaService.sesionActual().orElseThrow();
        igual("100.00", s.montoInicial());
        igual("30.00", s.totalVentasEfectivo());
        igual("50.26", s.totalIngresos());
        igual("20.00", s.totalEgresos());
        igual("160.26", s.montoEsperado());
        assertEquals(2, s.montoEsperado().scale());
        assertFalse(s.abiertaDesdeOtroDia());

        // Otros medios: aparte y sin sumar al esperado.
        assertEquals(2, s.otrosMedios().size());
        TotalMedioPago tarjeta = s.otrosMedios().get(0);
        assertEquals("Tarjeta", tarjeta.medio());
        assertEquals(TipoMedioPago.TARJETA, tarjeta.tipo());
        igual("12.50", tarjeta.total());
        TotalMedioPago yape = s.otrosMedios().get(1);
        assertEquals("Yape", yape.medio());
        igual("20.00", yape.total());
        assertEquals(2, yape.cantidad());
        igual("32.50", s.totalOtrosMedios());

        CierreCajaResponse cierre = cajaService.cerrar(new CierreCajaRequest(m("160.26"), null));
        igual("160.26", cierre.montoEsperado());
        igual("0", cierre.diferencia());
        igual("32.50", cierre.totalOtrosMedios());
        assertEquals(2, cierre.otrosMedios().size());
    }

    @Test
    void sinVentasNiMovimientosElEsperadoEsElInicial() {
        abrir("80");
        SesionCajaResponse s = cajaService.sesionActual().orElseThrow();
        igual("0", s.totalVentasEfectivo());
        igual("80.00", s.montoEsperado());
        assertTrue(s.otrosMedios().isEmpty());
        igual("0", s.totalOtrosMedios());
    }

    @Test
    void soloOtrosMediosNoCambianElEsperado() {
        Long idSesion = abrir("50");
        venta(idSesion, "CONFIRMADA", pago("Plin", "40"), pago("Tarjeta", "60"));
        SesionCajaResponse s = cajaService.sesionActual().orElseThrow();
        igual("50.00", s.montoEsperado());
        igual("100.00", s.totalOtrosMedios());
    }

    // ------------------------------------------------------------------ una sesión abierta por caja

    @Test
    void noSeAbreDosVecesLaMismaCaja() {
        abrir("0");
        codigo(CajaService.CAJA_YA_ABIERTA, () -> abrir("10"));
        EstadoCajaResponse estado = cajaService.estado();
        assertTrue(estado.abierta());
        assertTrue(estado.caja().abierta());
    }

    @Test
    void laBdImpideUnaSegundaSesionAbiertaEnLaMismaCaja() {
        abrir("0");
        Long idUsuario = sesionUsuario.getUsuario().id();
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                "insert into sesion_caja (id_caja, id_usuario_apertura, monto_inicial, estado) values (?, ?, 0, 'ABIERTA')",
                principal, idUsuario));
    }

    @Test
    void dosCajasDistintasPuedenEstarAbiertasALaVez() {
        Long segunda = cajaService.crearCaja(new CajaRequest("TEST Caja 2")).id();
        Long s1 = abrir("100");
        cajaService.usarCaja(segunda);
        Long s2 = abrir("50");
        assertTrue(s1 < s2);
        assertEquals(segunda, cajaService.estado().caja().id());
        assertTrue(cajaService.cajas().stream()
                .filter(c -> c.id().equals(principal) || c.id().equals(segunda))
                .allMatch(CajaResponse::abierta));
        // El movimiento va a la sesión de la caja de esta PC.
        movimiento(TipoMovimientoCaja.INGRESO, "5");
        igual("55.00", cajaService.sesionActual().orElseThrow().montoEsperado());
        cajaService.usarCaja(principal);
        igual("100.00", cajaService.sesionActual().orElseThrow().montoEsperado());
    }

    @Test
    void montoInicialNegativoEsValidacion() {
        codigo(ValidacionException.CODIGO, () -> abrir("-1"));
        codigo(ValidacionException.CODIGO, () -> cajaService.abrir(new AperturaCajaRequest(null)));
    }

    // ------------------------------------------------------------------ movimientos

    @Test
    void movimientoExigeMontoPositivoYMotivo() {
        abrir("10");
        codigo(ValidacionException.CODIGO, () -> cajaService.registrarMovimiento(
                new MovimientoCajaRequest(TipoMovimientoCaja.INGRESO, m("0"), "x")));
        codigo(ValidacionException.CODIGO, () -> cajaService.registrarMovimiento(
                new MovimientoCajaRequest(TipoMovimientoCaja.INGRESO, m("0.004"), "x")));
        codigo(ValidacionException.CODIGO, () -> cajaService.registrarMovimiento(
                new MovimientoCajaRequest(TipoMovimientoCaja.INGRESO, m("5"), "  ")));
        codigo(ValidacionException.CODIGO, () -> cajaService.registrarMovimiento(
                new MovimientoCajaRequest(null, m("5"), "x")));
    }

    @Test
    void egresoNoPuedeSuperarElEfectivoEsperado() {
        abrir("10");
        codigo(CajaService.EFECTIVO_INSUFICIENTE, () -> movimiento(TipoMovimientoCaja.EGRESO, "10.01"));
        movimiento(TipoMovimientoCaja.EGRESO, "10");
        igual("0.00", cajaService.sesionActual().orElseThrow().montoEsperado());
    }

    @Test
    void movimientoOCierreSinSesionAbiertaEsCajaCerrada() {
        codigo(CajaService.CAJA_CERRADA, () -> movimiento(TipoMovimientoCaja.INGRESO, "5"));
        abrir("10");
        cajaService.cerrar(new CierreCajaRequest(m("10"), null));
        codigo(CajaService.CAJA_CERRADA, () -> movimiento(TipoMovimientoCaja.INGRESO, "5"));
        codigo(CajaService.CAJA_CERRADA, () -> cajaService.cerrar(new CierreCajaRequest(m("10"), null)));
        assertFalse(cajaService.estado().abierta());
        assertTrue(cajaService.sesionActual().isEmpty());
    }

    @Test
    void listaMovimientosPorSesionYTipo() {
        Long idSesion = abrir("100");
        movimiento(TipoMovimientoCaja.INGRESO, "5");
        movimiento(TipoMovimientoCaja.EGRESO, "3");
        movimiento(TipoMovimientoCaja.INGRESO, "7");
        var todos = cajaService.listarMovimientos(new MovimientoCajaFiltro(idSesion, null, null, null), PageRequest.of(0, 10));
        assertEquals(3, todos.getTotalElements());
        igual("7.00", todos.getContent().get(0).monto());   // más reciente primero
        assertEquals("Caja principal", todos.getContent().get(0).caja());
        var ingresos = cajaService.listarMovimientos(new MovimientoCajaFiltro(idSesion, null, null, TipoMovimientoCaja.INGRESO),
                PageRequest.of(0, 10));
        assertEquals(2, ingresos.getTotalElements());
        var hoy = java.time.LocalDate.now();
        assertEquals(3, cajaService.listarMovimientos(new MovimientoCajaFiltro(idSesion, hoy, hoy, null),
                PageRequest.of(0, 10)).getTotalElements());
        assertEquals(0, cajaService.listarMovimientos(new MovimientoCajaFiltro(idSesion, hoy.plusDays(1), null, null),
                PageRequest.of(0, 10)).getTotalElements());
    }

    // ------------------------------------------------------------------ cierre

    @Test
    void cierreConDiferenciaExigeObservacion() {
        abrir("100");
        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> cajaService.cerrar(new CierreCajaRequest(m("95"), "  ")));
        assertEquals("observacion", ex.getDetalles().get(0).campo());
        assertTrue(cajaService.estado().abierta());

        CierreCajaResponse cierre = cajaService.cerrar(new CierreCajaRequest(m("95"), "Faltó un billete"));
        igual("100.00", cierre.montoEsperado());
        igual("95.00", cierre.montoContado());
        igual("-5.00", cierre.diferencia());
        assertEquals("Faltó un billete", cierre.observacion());
        SesionCaja s = sesionCajaRepository.findById(cierre.idSesion()).orElseThrow();
        assertEquals(EstadoSesionCaja.CERRADA, s.getEstado());
        assertEquals("Faltó un billete", s.getObservacionCierre());
        igual("-5.00", s.getDiferencia());
    }

    @Test
    void sobranteTambienExigeObservacionYCuadreExactoNo() {
        abrir("100");
        codigo(ValidacionException.CODIGO, () -> cajaService.cerrar(new CierreCajaRequest(m("100.01"), null)));
        CierreCajaResponse cierre = cajaService.cerrar(new CierreCajaRequest(m("100.004"), null));
        igual("0", cierre.diferencia());
        assertNull(cierre.observacion());
    }

    @Test
    void puedeCerrarOtroUsuarioYQuedaRegistrado() {
        Long idAdmin = sesionUsuario.getUsuario().id();
        Long idSesion = abrir("100");
        Long idCajero = iniciarCon("CAJERO", "test.cajero.cierre");
        CierreCajaResponse cierre = cajaService.cerrar(new CierreCajaRequest(m("100"), null));
        assertEquals("Test CAJERO", cierre.usuarioCierre());
        SesionCaja s = sesionCajaRepository.findById(idSesion).orElseThrow();
        assertEquals(idAdmin, s.getUsuarioApertura().getId());
        assertEquals(idCajero, s.getUsuarioCierre().getId());
        assertEquals(idCajero, jdbc.queryForObject(
                "select id_usuario_cierre from sesion_caja where id_sesion_caja = ?", Long.class, idSesion));

        var sesiones = cajaService.listarSesiones(new SesionCajaFiltro(principal, null, null, EstadoSesionCaja.CERRADA),
                PageRequest.of(0, 10));
        assertTrue(sesiones.getContent().stream().anyMatch(r -> r.id().equals(idSesion)
                && "Test CAJERO".equals(r.usuarioCierre())));
    }

    @Test
    void sesionDeOtroDiaSeAvisaNoDejaAbrirYSeCierraNormal() {
        Long idSesion = abrir("20");
        SesionCaja s = sesionCajaRepository.findById(idSesion).orElseThrow();
        s.setFechaApertura(OffsetDateTime.now().minusDays(1));
        sesionCajaRepository.flush();

        assertTrue(cajaService.sesionActual().orElseThrow().abiertaDesdeOtroDia());
        assertTrue(cajaService.estado().abiertaDesdeOtroDia());
        codigo(CajaService.CAJA_YA_ABIERTA, () -> abrir("10"));
        CierreCajaResponse cierre = cajaService.cerrar(new CierreCajaRequest(m("20"), null));
        assertEquals(idSesion, cierre.idSesion());
        abrir("10");
        assertFalse(cajaService.sesionActual().orElseThrow().abiertaDesdeOtroDia());
    }

    // ------------------------------------------------------------------ permisos

    @Test
    void almacenYComprasNoTienenAccesoACaja() {
        iniciarCon("ALMACEN", "test.almacen.caja");
        codigo(NoAutorizadoException.SIN_PERMISO, cajaService::estado);
        codigo(NoAutorizadoException.SIN_PERMISO, () -> abrir("10"));
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        iniciarCon("COMPRAS", "test.compras.caja");
        codigo(NoAutorizadoException.SIN_PERMISO, cajaService::sesionActual);
        codigo(NoAutorizadoException.SIN_PERMISO, cajaService::cajas);
        codigo(NoAutorizadoException.SIN_PERMISO, () -> movimiento(TipoMovimientoCaja.INGRESO, "1"));
    }

    @Test
    void cajeroOperaPeroNoGestionaCajas() {
        iniciarCon("CAJERO", "test.cajero.gestion");
        abrir("10");
        movimiento(TipoMovimientoCaja.INGRESO, "1");
        assertFalse(cajaService.cajas().isEmpty());
        codigo(NoAutorizadoException.SIN_PERMISO, () -> cajaService.crearCaja(new CajaRequest("TEST X")));
        codigo(NoAutorizadoException.SIN_PERMISO, () -> cajaService.renombrarCaja(principal, new CajaRequest("TEST X")));
        codigo(NoAutorizadoException.SIN_PERMISO, () -> cajaService.cambiarEstadoCaja(principal, new EstadoRequest(Estado.INACTIVO)));
    }

    // ------------------------------------------------------------------ gestión de cajas

    @Test
    void crearRenombrarYCambiarEstadoDeCajas() {
        CajaResponse nueva = cajaService.crearCaja(new CajaRequest("  TEST Barra  "));
        assertEquals("TEST Barra", nueva.nombre());
        assertEquals(Estado.ACTIVO, nueva.estado());
        codigo(CajaService.CAJA_DUPLICADA, () -> cajaService.crearCaja(new CajaRequest("test barra")));
        codigo(CajaService.CAJA_DUPLICADA, () -> cajaService.renombrarCaja(nueva.id(), new CajaRequest("caja PRINCIPAL")));
        codigo(ValidacionException.CODIGO, () -> cajaService.crearCaja(new CajaRequest(" ")));

        assertEquals("TEST Terraza", cajaService.renombrarCaja(nueva.id(), new CajaRequest("TEST Terraza")).nombre());
        assertEquals("TEST Terraza", cajaService.renombrarCaja(nueva.id(), new CajaRequest("TEST Terraza")).nombre());

        CajaResponse inactiva = cajaService.cambiarEstadoCaja(nueva.id(), new EstadoRequest(Estado.INACTIVO));
        assertEquals(Estado.INACTIVO, inactiva.estado());
        codigo(CajaService.CAJA_INACTIVA, () -> cajaService.usarCaja(nueva.id()));
        assertEquals(Estado.ACTIVO, cajaService.cambiarEstadoCaja(nueva.id(), new EstadoRequest(Estado.ACTIVO)).estado());
        assertEquals(nueva.id(), cajaService.usarCaja(nueva.id()).id());

        List<String> nombres = cajaService.cajas().stream().map(CajaResponse::nombre).toList();
        assertTrue(nombres.contains("TEST Terraza"));
        assertTrue(nombres.contains("Caja principal"));
    }

    @Test
    void noSeDesactivaUnaCajaConSesionAbiertaNiSeAbreUnaInactiva() {
        abrir("10");
        codigo(CajaService.CAJA_CON_SESION_ABIERTA,
                () -> cajaService.cambiarEstadoCaja(principal, new EstadoRequest(Estado.INACTIVO)));
        cajaService.cerrar(new CierreCajaRequest(m("10"), null));
        cajaService.cambiarEstadoCaja(principal, new EstadoRequest(Estado.INACTIVO));
        codigo(CajaService.CAJA_INACTIVA, () -> abrir("10"));
        assertEquals(Estado.INACTIVO, cajaService.estado().caja().estado());
    }
}
