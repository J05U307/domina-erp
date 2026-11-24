package com.domina.erp.caja.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.dto.CierreCajaRequest;
import com.domina.erp.caja.dto.MovimientoCajaRequest;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sin {@code @Transactional} en la clase: cada llamada al Service hace su propio commit, como
 * dos PCs reales. Usa una caja propia y la borra al terminar.
 */
@SpringBootTest
class CajaConcurrenciaTest {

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
        idCaja = cajaService.crearCaja(new CajaRequest("CC Caja " + System.nanoTime())).id();
        cajaService.usarCaja(idCaja);
    }

    @AfterEach
    void limpiar() {
        jdbc.update("delete from movimiento_caja where id_sesion_caja in (select id_sesion_caja from sesion_caja where id_caja = ?)", idCaja);
        jdbc.update("delete from sesion_caja where id_caja = ?", idCaja);
        jdbc.update("delete from caja where id_caja = ?", idCaja);
        cajaLocal.guardar(null);
        sesionUsuario.cerrar();
    }

    /** Lanza las dos tareas a la vez y devuelve el código de error de cada una (null = éxito). */
    private List<String> aLaVez(Callable<?> a, Callable<?> b) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        try {
            List<Future<String>> futuros = new ArrayList<>();
            for (Callable<?> tarea : List.of(a, b)) {
                futuros.add(hilos.submit(() -> {
                    salida.await();
                    try {
                        tarea.call();
                        return null;
                    } catch (NegocioException ex) {
                        return ex.getCodigo();
                    }
                }));
            }
            salida.countDown();
            List<String> codigos = new ArrayList<>();
            for (Future<String> f : futuros) {
                codigos.add(f.get(30, TimeUnit.SECONDS));
            }
            return codigos;
        } finally {
            hilos.shutdownNow();
        }
    }

    @Test
    void dosAperturasALaVezSoloUnaGana() throws Exception {
        AperturaCajaRequest req = new AperturaCajaRequest(new BigDecimal("50"));
        List<String> codigos = aLaVez(() -> cajaService.abrir(req), () -> cajaService.abrir(req));
        assertTrue(codigos.contains(null), codigos.toString());
        assertTrue(codigos.contains(CajaService.CAJA_YA_ABIERTA), codigos.toString());
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from sesion_caja where id_caja = ? and estado = 'ABIERTA'", Integer.class, idCaja));
    }

    @Test
    void dosCierresALaVezSoloUnoGanaYElOtroVeCajaCerrada() throws Exception {
        cajaService.abrir(new AperturaCajaRequest(new BigDecimal("50")));
        CierreCajaRequest req = new CierreCajaRequest(new BigDecimal("50"), null);
        List<String> codigos = aLaVez(() -> cajaService.cerrar(req), () -> cajaService.cerrar(req));
        assertTrue(codigos.contains(null), codigos.toString());
        assertTrue(codigos.contains(CajaService.CAJA_CERRADA), codigos.toString());
    }

    @Test
    void movimientoYCierreALaVezNuncaDejanUnMovimientoFueraDelCuadre() throws Exception {
        cajaService.abrir(new AperturaCajaRequest(new BigDecimal("50")));
        List<String> codigos = aLaVez(
                () -> cajaService.registrarMovimiento(new MovimientoCajaRequest(TipoMovimientoCaja.INGRESO, new BigDecimal("10"), "Cambio")),
                () -> cajaService.cerrar(new CierreCajaRequest(new BigDecimal("60"), "Por si entra el ingreso")));
        BigDecimal esperado = jdbc.queryForObject(
                "select monto_esperado from sesion_caja where id_caja = ?", BigDecimal.class, idCaja);
        int movimientos = jdbc.queryForObject(
                "select count(*) from movimiento_caja m join sesion_caja s on s.id_sesion_caja = m.id_sesion_caja where s.id_caja = ?",
                Integer.class, idCaja);
        if (codigos.get(0) == null) {
            // El ingreso entró antes del cierre: el esperado lo incluye.
            assertEquals(1, movimientos);
            assertEquals(0, new BigDecimal("60").compareTo(esperado));
        } else {
            assertEquals(CajaService.CAJA_CERRADA, codigos.get(0));
            assertEquals(0, movimientos);
            assertEquals(0, new BigDecimal("50").compareTo(esperado));
        }
        assertEquals(null, codigos.get(1));
    }
}
