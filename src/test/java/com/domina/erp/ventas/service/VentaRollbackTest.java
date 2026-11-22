package com.domina.erp.ventas.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.service.CajaLocal;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.service.InventarioService;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.service.AuthService;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;

/**
 * Sin {@code @Transactional}: la venta hace su propio commit/rollback. El segundo descuento de
 * stock falla a propósito (después de descontar el primer insumo) y no debe quedar nada.
 */
@SpringBootTest
class VentaRollbackTest {

    @MockitoSpyBean private InventarioService inventarioService;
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
        e.crear("1000", "2000", "10");
        idCaja = cajaService.crearCaja(new CajaRequest("VR Caja " + System.nanoTime())).id();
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
    void siFallaAMitadDelDescuentoNoQuedaNada() {
        AtomicInteger llamadas = new AtomicInteger();
        doAnswer(inv -> {
            if (llamadas.incrementAndGet() == 2) {
                throw new IllegalStateException("Fallo simulado al descontar el segundo insumo");
            }
            return inv.callRealMethod();
        }).when(inventarioService).registrarMovimiento(any(Insumo.class), eq(TipoMovimiento.SALIDA_VENTA),
                any(BigDecimal.class), anyString(), isNull(), any(Long.class));

        RegistrarVentaRequest req = new RegistrarVentaRequest(null,
                List.of(new LineaVentaRequest(e.latteGrande, 1)),
                List.of(new PagoRequest(e.medio("Efectivo"), new BigDecimal("10"), new BigDecimal("20"), null)));
        assertThrows(IllegalStateException.class, () -> ventaService.registrar(req));

        assertEquals(2, llamadas.get());
        assertEquals(0, new BigDecimal("1000").compareTo(e.stockDe(e.cafe)));
        assertEquals(0, new BigDecimal("2000").compareTo(e.stockDe(e.leche)));
        assertEquals(0, jdbc.queryForObject(
                "select count(*) from venta v join sesion_caja s on s.id_sesion_caja = v.id_sesion_caja where s.id_caja = ?",
                Integer.class, idCaja));
        assertEquals(0, jdbc.queryForObject(
                "select count(*) from movimiento_inventario where id_insumo in (?, ?) and tipo_movimiento = 'SALIDA_VENTA'",
                Integer.class, e.cafe, e.leche));
        assertEquals(0, jdbc.queryForObject("select count(*) from pago p join venta v on v.id_venta = p.id_venta"
                + " join sesion_caja s on s.id_sesion_caja = v.id_sesion_caja where s.id_caja = ?", Integer.class, idCaja));
    }
}
