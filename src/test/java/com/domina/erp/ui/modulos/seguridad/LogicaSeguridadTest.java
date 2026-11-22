package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.dto.RolResumenResponse;
import com.domina.erp.seguridad.dto.UsuarioFiltro;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.plantillas.ConfigColeccion;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LogicaSeguridadTest {

    @Test
    void rolesBaseSeReconocenPorNombre() {
        assertTrue(PantallaRoles.esBase(new RolResponse(1L, "ADMINISTRADOR", null, Estado.ACTIVO)));
        assertTrue(PantallaRoles.esBase(new RolResponse(2L, "ALMACEN", null, Estado.ACTIVO)));
        assertFalse(PantallaRoles.esBase(new RolResponse(9L, "SUPERVISOR", null, Estado.ACTIVO)));
        assertFalse(PantallaRoles.esBase(null));
    }

    @Test
    void filtroDeUsuariosTraduceBusquedaYEstado() {
        Map<String, Object> m = new HashMap<>();
        m.put(Filtros.BUSQUEDA, "  mar ");
        m.put(ConfigColeccion.CLAVE_ESTADO, Estado.ACTIVO);
        UsuarioFiltro f = PantallaUsuarios.aFiltro(new Filtros(m));
        assertEquals("mar", f.buscar());
        assertEquals(Estado.ACTIVO, f.estado());

        UsuarioFiltro vacio = PantallaUsuarios.aFiltro(new Filtros(new HashMap<>()));
        assertNull(vacio.buscar());
        assertNull(vacio.estado());
    }

    @Test
    void rolesOfrecidosSonLosActivosMasElActualAlEditar() {
        RolResponse activo = new RolResponse(1L, "CAJERO", null, Estado.ACTIVO);
        RolResponse inactivoActual = new RolResponse(2L, "VIEJO", null, Estado.INACTIVO);
        RolResponse inactivo = new RolResponse(3L, "OTRO", null, Estado.INACTIVO);
        List<RolResponse> todos = List.of(activo, inactivoActual, inactivo);
        UsuarioResponse u = new UsuarioResponse(5L, new RolResumenResponse(2L, "VIEJO"), "A", "B", "ab", Estado.ACTIVO);

        assertEquals(List.of(activo), FormularioUsuario.rolesOfrecidos(todos, null));
        assertEquals(List.of(activo, inactivoActual), FormularioUsuario.rolesOfrecidos(todos, u));
    }

    @Test
    void nombreCompletoUneNombresYApellidos() {
        UsuarioResponse u = new UsuarioResponse(1L, null, "María", "Quispe", "mq", Estado.ACTIVO);
        assertEquals("María Quispe", PantallaUsuarios.nombreCompleto(u));
    }
}
