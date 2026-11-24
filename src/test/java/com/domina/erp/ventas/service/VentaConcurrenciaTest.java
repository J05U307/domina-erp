package com.domina.erp.ventas.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.service.CajaLocal;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sin {@code @Transactional}: cada venta hace su propio commit, como dos cobros reales a la vez.
 * Usa una caja y un catálogo propios y los borra al terminar.
 */
@SpringBootTest
class VentaConcurrenciaTest {

    @Autowired private VentaService ventaService;
    @Autowired private EscenarioVenta e;
    @Autowired private CajaService cajaService;
    @Autowired private CajaLocal cajaLocal;
    @Autowired private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private SesionUsuario sesionUsuario;
    @Autowired private JdbcTemplate jdbc;

    private Long idCaja;

    @BeforeEach
    void preparar() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
        e.crear("1000", "2000", "1");   // queda UNA sola agua
        idCaja = cajaService.crearCaja(new CajaRequest("VC Caja " + System.nanoTime())).id();
        cajaService.usarCaja(idCaja);
        cajaService.abrir(new AperturaCajaRequest(new BigDecimal("50")));
    }

    @AfterEach
    void limpiar() {
        e.borrar();
        jdbc.update("delete from sesion_caja where id_caja = ?", idCaja);
        jdbc.update("delete from caja where id_caja = ?", idCaja);
        cajaLocal.guardar(null);
        sesionUsuario.cerrar();
    }

    @Test
    void dosVentasALaVezPorElUltimoStockSoloUnaGana() throws Exception {
        RegistrarVentaRequest req = new RegistrarVentaRequest(null,
                List.of(new LineaVentaRequest(e.agua600, 1)),
                List.of(new PagoRequest(e.medio("Efectivo"), new BigDecimal("3"), null, null)));

        ExecutorService hilos = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        List<String> codigos = new ArrayList<>();
        try {
            List<Future<String>> futuros = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futuros.add(hilos.submit(() -> {
                    salida.await();
                    try {
                        ventaService.registrar(req);
                        return null;
                    } catch (NegocioException ex) {
                        return ex.getCodigo();
                    }
                }));
            }
            salida.countDown();
            for (Future<String> f : futuros) {
                codigos.add(f.get(30, TimeUnit.SECONDS));
            }
        } finally {
            hilos.shutdownNow();
        }

        assertTrue(codigos.contains(null), codigos.toString());
        assertTrue(codigos.contains(VentaService.STOCK_INSUFICIENTE), codigos.toString());
        assertEquals(0, BigDecimal.ZERO.compareTo(e.stockDe(e.agua)));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from venta v join sesion_caja s on s.id_sesion_caja = v.id_sesion_caja where s.id_caja = ?",
                Integer.class, idCaja));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from movimiento_inventario where id_insumo = ? and tipo_movimiento = 'SALIDA_VENTA'",
                Integer.class, e.agua));
    }
}
