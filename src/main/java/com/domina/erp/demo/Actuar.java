package com.domina.erp.demo;

import com.domina.erp.caja.service.CajaLocal;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.session.SesionUsuario;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Ejecuta una operación como un usuario (sesión interna con {@link SesionUsuario}) y, si hace falta,
 * en una caja concreta ({@link CajaLocal#usarTemporalmente}: solo en memoria, la caja elegida en
 * esta PC no cambia). Al terminar restaura la sesión y la caja anteriores.
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class Actuar {

    private final SesionUsuario sesion;
    private final CajaLocal cajaLocal;

    Actuar(SesionUsuario sesion, CajaLocal cajaLocal) {
        this.sesion = sesion;
        this.cajaLocal = cajaLocal;
    }

    <T> T como(UsuarioSesionResponse usuario, Supplier<T> accion) {
        UsuarioSesionResponse anterior = sesion.getUsuario();
        sesion.iniciar(usuario);
        try {
            return accion.get();
        } finally {
            if (anterior == null) {
                sesion.cerrar();
            } else {
                sesion.iniciar(anterior);
            }
        }
    }

    <T> T enCaja(UsuarioSesionResponse usuario, Long idCaja, Supplier<T> accion) {
        try (CajaLocal.Restaurar ignorado = cajaLocal.usarTemporalmente(idCaja)) {
            return como(usuario, accion);
        }
    }
}
