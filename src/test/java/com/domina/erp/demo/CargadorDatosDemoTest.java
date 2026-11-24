package com.domina.erp.demo;

import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.service.CajaLocal;
import com.domina.erp.reportes.dto.FiltroReporte;
import com.domina.erp.reportes.dto.InicioAdminResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse;
import com.domina.erp.reportes.dto.ReporteVentasResponse;
import com.domina.erp.reportes.service.ReporteService;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.soporte.UsuariosDePrueba;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El cargador sobre una H2 en memoria propia (no ensucia la BD que comparten los demás tests).
 * Usa menos días que el comando real para que la prueba sea rápida; la lógica es la misma.
 */
@SpringBootTest(properties = {
        "datos-demo=true",
        "domina.demo.ejecutar-al-iniciar=false",
        "domina.demo.dias-ventas=6",
        "domina.demo.dias-compras=12",
        "domina.caja.nodo-preferencias=domina-erp-test/caja-demo",
        "spring.datasource.url=jdbc:h2:mem:domina_demo_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;"
                + "DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1"})
class CargadorDatosDemoTest {

    @Autowired private CargadorDatosDemo cargador;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private AuthService authService;
    @Autowired private ReporteService reporteService;
    @Autowired private SesionUsuario sesionUsuario;
    @Autowired private CajaLocal cajaLocal;
    @Autowired private JdbcTemplate jdbc;

    @AfterEach
    void cerrarSesion() {
        sesionUsuario.cerrar();
    }

    @Test
    void cargaDatosCoherentesYNoDuplica() {
        assertThat(jdbc.queryForObject("select count(*) from usuario", Long.class)).isZero();
        assertThat(cargador.cargar(false).codigo()).isEqualTo(ResultadoDemo.Codigo.SIN_ADMINISTRADOR);

        usuariosPrueba.administrador();
        cajaLocal.guardar(null);
        ResultadoDemo resultado = cargador.cargar(false);
        assertThat(resultado.codigo()).isEqualTo(ResultadoDemo.Codigo.CARGADO);
        assertThat(resultado.resumen()).contains("josue123", "luis123", "alison123", "camila123");
        assertThat(sesionUsuario.haySesion()).isFalse();
        assertThat(cajaLocal.idCaja()).as("no cambia la caja elegida en la PC").isEmpty();

        // Conteos mínimos
        assertThat(contar("categoria_producto")).isGreaterThanOrEqualTo(6);
        assertThat(contar("insumo")).isBetween(25L, 35L);
        assertThat(contar("proveedor")).isGreaterThanOrEqualTo(5);
        assertThat(contar("cliente")).isGreaterThanOrEqualTo(15);
        assertThat(contar("producto")).isGreaterThanOrEqualTo(20);
        assertThat(contar("receta")).isGreaterThanOrEqualTo(25);
        assertThat(contar("caja")).isEqualTo(2);
        assertThat(contar("compra where estado = 'CONFIRMADA'")).isGreaterThanOrEqualTo(6);
        assertThat(contar("compra where estado = 'EN_PROCESO'")).isEqualTo(2);
        assertThat(contar("venta where estado = 'CONFIRMADA'")).isGreaterThanOrEqualTo(5L * 15);
        assertThat(contar("movimiento_inventario where tipo_movimiento in ('MERMA', 'AJUSTE_ENTRADA', 'AJUSTE_SALIDA')"))
                .isPositive();
        assertThat(contar("pago where referencia is not null")).isPositive();
        assertThat(contar("pago where vuelto > 0")).isPositive();
        assertThat(contar("venta where id_cliente is not null")).isPositive();
        assertThat(jdbc.queryForObject("select count(distinct id_usuario) from venta", Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(distinct s.id_caja) from venta v "
                + "join sesion_caja s on s.id_sesion_caja = v.id_sesion_caja", Long.class)).isEqualTo(2);

        // Fechas en el pasado y coherentes; costo unitario V4 guardado en cada salida por venta
        assertThat(contar("venta v where v.fecha < current_date - 3")).isPositive();
        assertThat(contar("movimiento_inventario m join venta v on v.id_venta = m.id_venta where m.fecha <> v.fecha"))
                .isZero();
        assertThat(contar("pago p join venta v on v.id_venta = p.id_venta where p.fecha <> v.fecha")).isZero();
        assertThat(contar("movimiento_inventario where tipo_movimiento = 'SALIDA_VENTA' and costo_unitario is null"))
                .isZero();
        assertThat(contar("venta v join sesion_caja s on s.id_sesion_caja = v.id_sesion_caja "
                + "where v.fecha < s.fecha_apertura or (s.fecha_cierre is not null and v.fecha > s.fecha_cierre)"))
                .isZero();

        // Caja: hoy solo queda abierta "Caja principal"; el resto cerradas, alguna con diferencia
        assertThat(jdbc.queryForList("select c.nombre from sesion_caja s join caja c on c.id_caja = s.id_caja "
                + "where s.estado = ?", String.class, EstadoSesionCaja.ABIERTA.name())).containsExactly("Caja principal");
        assertThat(contar("sesion_caja where diferencia <> 0 and observacion_cierre is null")).isZero();

        // Stock y costo promedio
        assertThat(contar("insumo where stock_actual < 0")).isZero();
        assertThat(contar("insumo where costo_promedio > 0")).isEqualTo(contar("insumo"));

        // Usuarios con su contraseña
        for (String u : new String[]{"josue", "luis", "alison", "camila"}) {
            UsuarioSesionResponse sesion = authService.iniciarSesion(new LoginRequest(u, u + "123"));
            assertThat(sesion.username()).isEqualTo(u);
        }

        // Reporte de ventas del periodo = suma de las ventas confirmadas
        usuariosPrueba.iniciarSesionAdministrador();
        LocalDate hoy = LocalDate.now();
        ReporteVentasResponse reporte = reporteService.reporteVentas(new FiltroReporte(hoy.minusDays(60), hoy));
        BigDecimal suma = jdbc.queryForObject("select sum(total) from venta where estado = 'CONFIRMADA'",
                BigDecimal.class);
        assertThat(reporte.kpis().total()).isEqualByComparingTo(suma);
        assertThat(reporte.kpis().cantidadVentas()).isEqualTo(contar("venta where estado = 'CONFIRMADA'"));
        assertThat(reporte.kpis().gananciaEstimada()).isFalse();
        assertThat(reporte.porCajero()).hasSize(2);

        // Alertas de bajo y sin stock
        ReporteInventarioResponse inventario = reporteService.reporteInventario(new FiltroReporte(hoy.minusDays(60), hoy), true);
        assertThat(inventario.kpis().sinStock()).isGreaterThanOrEqualTo(1);
        assertThat(inventario.kpis().bajoStock()).isBetween(2L, 4L);
        InicioAdminResponse inicio = reporteService.resumenInicio();
        assertThat(inicio).isNotNull();
        sesionUsuario.cerrar();

        // Segunda ejecución sin --forzar: aborta sin duplicar; con --forzar no repite nada
        long ventas = contar("venta");
        long productos = contar("producto");
        assertThat(cargador.cargar(false).codigo()).isEqualTo(ResultadoDemo.Codigo.YA_HAY_DATOS);
        ResultadoDemo forzado = cargador.cargar(true);
        assertThat(forzado.codigo()).isEqualTo(ResultadoDemo.Codigo.CARGADO);
        assertThat(contar("venta")).isEqualTo(ventas);
        assertThat(contar("producto")).isEqualTo(productos);
        assertThat(contar("usuario")).isEqualTo(5);
        assertThat(Optional.ofNullable(forzado.resumen())).get().asString().contains("AVISO");
    }

    private long contar(String tablaYCondicion) {
        return jdbc.queryForObject("select count(*) from " + tablaYCondicion, Long.class);
    }
}
