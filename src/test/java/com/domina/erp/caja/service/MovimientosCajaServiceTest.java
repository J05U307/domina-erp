package com.domina.erp.caja.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.MovimientoCajaRequest;
import com.domina.erp.caja.dto.MovimientoUnificadoFiltro;
import com.domina.erp.caja.dto.MovimientoUnificadoResponse;
import com.domina.erp.caja.dto.OrigenMovimientoCaja;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.dto.TipoMovimientoVista;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.repository.RolRepository;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.session.SesionUsuario;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Lista unificada: 1 ingreso, 1 egreso, una venta en efectivo y una mixta (efectivo + Yape),
 * más una venta EN_PROCESO que debe quedar fuera. Las fechas se fijan para comprobar el orden.
 */
@SpringBootTest
@Transactional
class MovimientosCajaServiceTest {

    @Autowired private CajaService cajaService;
    @Autowired private MovimientosCajaService movimientos;
    @Autowired private CajaLocal cajaLocal;
    @Autowired private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private SesionUsuario sesionUsuario;
    @Autowired private UsuarioService usuarioService;
    @Autowired private RolRepository rolRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager em;

    private static final ZoneId ZONA = ZoneId.systemDefault();
    private final OffsetDateTime base = LocalDate.now().atTime(8, 0).atZone(ZONA).toOffsetDateTime();

    private Long idSesion;
    private Long ventaEfectivo;
    private Long ventaMixta;

    @BeforeEach
    void preparar() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        cajaLocal.guardar(null);
        Long principal = jdbc.queryForObject("select id_caja from caja where nombre = 'Caja principal'", Long.class);
        cajaService.usarCaja(principal);
        idSesion = cajaService.abrir(new AperturaCajaRequest(m("100"))).id();

        // 08:10 ingreso, 08:20 venta efectivo, 08:30 egreso, 08:40 venta mixta (efectivo + Yape)
        movimiento(TipoMovimientoCaja.INGRESO, "30", "Sencillo", base.plusMinutes(10));
        ventaEfectivo = venta("CONFIRMADA", base.plusMinutes(20), new String[]{"Efectivo", "25"});
        movimiento(TipoMovimientoCaja.EGRESO, "12", "Compra de bolsas", base.plusMinutes(30));
        ventaMixta = venta("CONFIRMADA", base.plusMinutes(40), new String[]{"Efectivo", "10"}, new String[]{"Yape", "15"});
        // Venta EN_PROCESO (no la crea el POS, pero si existiera no debe aparecer)
        venta("EN_PROCESO", base.plusMinutes(50), new String[]{"Efectivo", "99"});
        // Las fechas se cambiaron por JDBC: que JPA las relea de la BD.
        em.flush();
        em.clear();
    }

    @AfterEach
    void limpiar() {
        cajaLocal.guardar(null);
        sesionUsuario.cerrar();
    }

    // ------------------------------------------------------------------ apoyo

    private static BigDecimal m(String v) {
        return new BigDecimal(v);
    }

    private static void igual(String esperado, BigDecimal real) {
        assertEquals(0, m(esperado).compareTo(real), "esperado " + esperado + " pero fue " + real);
    }

    private void movimiento(TipoMovimientoCaja tipo, String monto, String motivo, OffsetDateTime fecha) {
        Long id = cajaService.registrarMovimiento(new MovimientoCajaRequest(tipo, m(monto), motivo)).id();
        em.flush();
        jdbc.update("update movimiento_caja set fecha = ? where id_movimiento_caja = ?", fecha, id);
    }

    private Long venta(String estado, OffsetDateTime fecha, String[]... pagos) {
        Long idUsuario = sesionUsuario.getUsuario().id();
        jdbc.update("insert into venta (id_usuario, id_sesion_caja, fecha, subtotal, total, estado) values (?, ?, ?, 0, 0, ?)",
                idUsuario, idSesion, fecha, estado);
        Long idVenta = jdbc.queryForObject("select max(id_venta) from venta", Long.class);
        for (String[] p : pagos) {
            Long medio = jdbc.queryForObject("select id_medio_pago from medio_pago where nombre = ?", Long.class, p[0]);
            jdbc.update("insert into pago (id_venta, id_medio_pago, monto, fecha) values (?, ?, ?, ?)",
                    idVenta, medio, m(p[1]), fecha);
        }
        return idVenta;
    }

    private Page<MovimientoUnificadoResponse> listar(TipoMovimientoVista tipo, Pageable p) {
        return movimientos.listar(new MovimientoUnificadoFiltro(idSesion, null, null, tipo), p);
    }

    private static List<String> descripciones(List<MovimientoUnificadoResponse> filas) {
        return filas.stream().map(MovimientoUnificadoResponse::descripcion).toList();
    }

    // ------------------------------------------------------------------ pruebas

    @Test
    void unaFilaPorPagoOrdenadasPorFechaDescYSinEnProceso() {
        Page<MovimientoUnificadoResponse> p = listar(null, PageRequest.of(0, 20));

        assertEquals(5, p.getTotalElements());
        List<MovimientoUnificadoResponse> f = p.getContent();
        assertEquals(5, f.size());
        // Los dos pagos de la venta mixta tienen la misma fecha: desempata el id (DESC).
        assertEquals(List.of(
                "Venta N.º " + ventaMixta + " · Yape",
                "Venta N.º " + ventaMixta + " · Efectivo",
                "Compra de bolsas",
                "Venta N.º " + ventaEfectivo + " · Efectivo",
                "Sencillo"), descripciones(f));

        MovimientoUnificadoResponse yape = f.get(0);
        assertEquals(OrigenMovimientoCaja.VENTA, yape.origen());
        assertEquals(TipoMovimientoVista.VENTA, yape.tipo());
        assertEquals("Yape", yape.medioPago());
        assertEquals(TipoMedioPago.DIGITAL, yape.tipoMedioPago());
        assertFalse(yape.entraACaja());
        assertEquals(ventaMixta, yape.idVenta());
        assertEquals(idSesion, yape.idSesion());
        assertEquals("Caja principal", yape.caja());
        igual("15", yape.monto());

        MovimientoUnificadoResponse efectivoMixto = f.get(1);
        assertTrue(efectivoMixto.entraACaja());
        assertEquals(TipoMedioPago.EFECTIVO, efectivoMixto.tipoMedioPago());
        igual("10", efectivoMixto.monto());

        MovimientoUnificadoResponse egreso = f.get(2);
        assertEquals(OrigenMovimientoCaja.MANUAL, egreso.origen());
        assertEquals(TipoMovimientoVista.EGRESO, egreso.tipo());
        assertTrue(egreso.entraACaja());
        assertNull(egreso.medioPago());
        assertNull(egreso.idVenta());
        igual("-12", egreso.monto());
        assertTrue(egreso.usuario() != null && !egreso.usuario().isBlank());

        igual("25", f.get(3).monto());
        assertTrue(f.get(3).entraACaja());
        assertEquals(TipoMovimientoVista.INGRESO, f.get(4).tipo());
        igual("30", f.get(4).monto());

        assertEquals(5, f.stream().map(MovimientoUnificadoResponse::clave).distinct().count());
    }

    @Test
    void ordenAscendentePorFecha() {
        List<MovimientoUnificadoResponse> f = listar(null, PageRequest.of(0, 20, Sort.by(Sort.Order.asc("fecha")))).getContent();
        assertEquals("Sencillo", f.get(0).descripcion());
        assertEquals("Venta N.º " + ventaMixta + " · Yape", f.get(4).descripcion());
    }

    @Test
    void filtroPorTipo() {
        Page<MovimientoUnificadoResponse> ventas = listar(TipoMovimientoVista.VENTA, PageRequest.of(0, 20));
        assertEquals(3, ventas.getTotalElements());
        assertTrue(ventas.getContent().stream().allMatch(r -> r.tipo() == TipoMovimientoVista.VENTA));

        Page<MovimientoUnificadoResponse> ingresos = listar(TipoMovimientoVista.INGRESO, PageRequest.of(0, 20));
        assertEquals(List.of("Sencillo"), descripciones(ingresos.getContent()));
        assertEquals(1, ingresos.getTotalElements());

        Page<MovimientoUnificadoResponse> egresos = listar(TipoMovimientoVista.EGRESO, PageRequest.of(0, 20));
        assertEquals(List.of("Compra de bolsas"), descripciones(egresos.getContent()));
    }

    @Test
    void paginacionDeDosEnDosNoPierdeNiRepite() {
        List<String> todas = descripciones(listar(null, PageRequest.of(0, 20)).getContent());
        List<String> recorridas = new ArrayList<>();
        for (int pagina = 0; pagina < 3; pagina++) {
            Page<MovimientoUnificadoResponse> p = listar(null, PageRequest.of(pagina, 2));
            assertEquals(5, p.getTotalElements());
            assertEquals(3, p.getTotalPages());
            assertEquals(pagina < 2 ? 2 : 1, p.getNumberOfElements());
            recorridas.addAll(descripciones(p.getContent()));
        }
        assertEquals(todas, recorridas);
        assertTrue(listar(null, PageRequest.of(3, 2)).getContent().isEmpty());
    }

    @Test
    void filtroPorFechasYSesion() {
        LocalDate ayer = LocalDate.now().minusDays(1);
        assertEquals(0, movimientos.listar(new MovimientoUnificadoFiltro(idSesion, ayer, ayer, null),
                PageRequest.of(0, 20)).getTotalElements());
        assertEquals(5, movimientos.listar(new MovimientoUnificadoFiltro(idSesion, LocalDate.now(), LocalDate.now(), null),
                PageRequest.of(0, 20)).getTotalElements());
        assertEquals(0, movimientos.listar(new MovimientoUnificadoFiltro(-1L, null, null, null),
                PageRequest.of(0, 20)).getTotalElements());
    }

    @Test
    void elEsperadoNoCambiaNiSeCuentaDosVeces() {
        // 100 inicial + 25 + 10 efectivo de ventas + 30 ingreso − 12 egreso = 153 (Yape va aparte)
        SesionCajaResponse antes = cajaService.sesionActual().orElseThrow();
        igual("153", antes.montoEsperado());
        igual("35", antes.totalVentasEfectivo());
        igual("15", antes.totalOtrosMedios());

        listar(null, PageRequest.of(0, 20));
        listar(TipoMovimientoVista.VENTA, PageRequest.of(1, 2));

        SesionCajaResponse despues = cajaService.sesionActual().orElseThrow();
        igual("153", despues.montoEsperado());
        igual("30", despues.totalIngresos());
        igual("12", despues.totalEgresos());
        // La lista no escribe en movimiento_caja: siguen solo los 2 manuales.
        assertEquals(2, jdbc.queryForObject(
                "select count(*) from movimiento_caja where id_sesion_caja = ?", Integer.class, idSesion));

        // Suma de lo que "entra a caja" en la lista + inicial = esperado.
        BigDecimal enCaja = listar(null, Pageable.unpaged()).getContent().stream()
                .filter(MovimientoUnificadoResponse::entraACaja)
                .map(MovimientoUnificadoResponse::monto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        igual("153", enCaja.add(m("100")));
    }

    @Test
    void mezclaPuraCortaSinPerderFilas() {
        List<Integer> a = List.of(9, 7, 4, 1);
        List<Integer> b = List.of(8, 7, 3);
        Comparator<Integer> desc = Comparator.reverseOrder();
        assertEquals(List.of(9, 8), MovimientosCajaService.mezclar(a, b, desc, 0, 2));
        assertEquals(List.of(7, 7), MovimientosCajaService.mezclar(a, b, desc, 2, 2));
        assertEquals(List.of(4, 3), MovimientosCajaService.mezclar(a, b, desc, 4, 2));
        assertEquals(List.of(1), MovimientosCajaService.mezclar(a, b, desc, 6, 2));
        assertTrue(MovimientosCajaService.mezclar(a, b, desc, 8, 2).isEmpty());
    }

    @Test
    void almacenNoTieneAcceso() {
        Long idRol = rolRepository.findByNombre("ALMACEN").orElseThrow().getId();
        usuarioService.crear(new UsuarioCreateRequest(idRol, "Test", "Almacén", "almunif", "clave123"));
        sesionUsuario.cerrar();
        authService.iniciarSesion(new LoginRequest("almunif", "clave123"));
        assertThrows(NoAutorizadoException.class, () -> listar(null, PageRequest.of(0, 20)));
    }
}
