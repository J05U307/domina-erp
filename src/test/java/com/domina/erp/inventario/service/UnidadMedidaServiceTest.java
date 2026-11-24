package com.domina.erp.inventario.service;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.inventario.dto.UnidadMedidaRequest;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.entity.Magnitud;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class UnidadMedidaServiceTest {

    @Autowired
    private UnidadMedidaService unidadMedidaService;

    @Autowired
    private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;

    @Autowired
    private SesionUsuario sesionUsuario;

    @BeforeEach
    void iniciarSesionAdministrador() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();
    }

    @Test
    void creaUnidadDeMedida() {
        UnidadMedidaResponse creada = unidadMedidaService.crear(
                new UnidadMedidaRequest("onza", "oz", Magnitud.MASA, new BigDecimal("28.349523")));

        assertEquals("onza", creada.nombre());
        assertEquals(Magnitud.MASA, creada.magnitud());
        assertEquals(Estado.ACTIVO, creada.estado());
    }

    @Test
    void rechazaNombreDuplicado() {
        unidadMedidaService.crear(
                new UnidadMedidaRequest("onza", "oz", Magnitud.MASA, new BigDecimal("28.349523")));

        assertThrows(ConflictoException.class, () -> unidadMedidaService.crear(
                new UnidadMedidaRequest("onza", "oz", Magnitud.MASA, new BigDecimal("1"))));
    }

    @Test
    void rechazaFactorBaseMenorOIgualACero() {
        assertThrows(ValidacionException.class, () -> unidadMedidaService.crear(
                new UnidadMedidaRequest("onza", "oz", Magnitud.MASA, BigDecimal.ZERO)));
    }

    @Test
    void cambiaEstadoDeUnidad() {
        UnidadMedidaResponse creada = unidadMedidaService.crear(
                new UnidadMedidaRequest("onza", "oz", Magnitud.MASA, new BigDecimal("28.349523")));

        UnidadMedidaResponse respuesta = unidadMedidaService.cambiarEstado(
                creada.id(), new EstadoRequest(Estado.INACTIVO));

        assertEquals(Estado.INACTIVO, respuesta.estado());
    }
}
