package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.ui.modulos.seguridad.PermisosRol.Nivel;
import com.domina.erp.ui.modulos.seguridad.PermisosRol.Permiso;
import com.domina.erp.ui.shell.PaginaMenu;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PermisosRolTest {

    private static final List<String> ROLES = List.of(Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN);

    private static Permiso de(String rol, PaginaMenu p) {
        return PermisosRol.permisos(rol).stream().filter(x -> x.pagina() == p).findFirst().orElseThrow();
    }

    @Test
    void administradorTieneAccesoTotalYGestionaTodo() {
        assertTrue(PermisosRol.accesoTotal(Roles.ADMINISTRADOR));
        assertFalse(PermisosRol.accesoTotal(Roles.CAJERO));
        assertEquals(PaginaMenu.values().length, PermisosRol.permisos(Roles.ADMINISTRADOR).size());
        assertTrue(PermisosRol.sinAcceso(Roles.ADMINISTRADOR).isEmpty());
        assertTrue(PermisosRol.permisos(Roles.ADMINISTRADOR).stream().allMatch(p -> p.nivel() == Nivel.GESTION));
    }

    @Test
    void permisosYSinAccesoSeComplementanYCoincidenConElMenu() {
        for (String rol : ROLES) {
            List<PaginaMenu> con = PermisosRol.permisos(rol).stream().map(Permiso::pagina).toList();
            List<PaginaMenu> sin = PermisosRol.sinAcceso(rol);
            assertEquals(PaginaMenu.values().length, con.size() + sin.size(), rol);
            assertTrue(con.stream().allMatch(p -> p.visiblePara(rol)), rol);
            assertTrue(sin.stream().noneMatch(p -> p.visiblePara(rol)), rol);
            // todo permiso tiene al menos una acción descrita
            assertTrue(PermisosRol.permisos(rol).stream().allMatch(p -> !p.acciones().isEmpty()), rol);
        }
    }

    @Test
    void cadaPaginaVisibleDeUnRolNoAdminTieneReglaPropia() {
        // Una página visible sin regla caería en el texto genérico "Solo consulta": se vigila que no pase.
        for (String rol : List.of(Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN)) {
            for (Permiso p : PermisosRol.permisos(rol)) {
                assertFalse(p.acciones().equals(List.of("Solo consulta")) && p.nivel() == Nivel.GESTION, rol);
            }
        }
    }

    @Test
    void cajeroGestionaVentasCajaYClientesPeroSoloConsultaElCatalogo() {
        assertEquals(Nivel.GESTION, de(Roles.CAJERO, PaginaMenu.POS_VENTAS).nivel());
        assertEquals(Nivel.GESTION, de(Roles.CAJERO, PaginaMenu.CAJA_APERTURA).nivel());
        assertEquals(Nivel.GESTION, de(Roles.CAJERO, PaginaMenu.CAJA_MOVIMIENTOS).nivel());
        assertEquals(Nivel.GESTION, de(Roles.CAJERO, PaginaMenu.CLIENTES).nivel());
        assertEquals(Nivel.CONSULTA, de(Roles.CAJERO, PaginaMenu.HISTORIAL_VENTAS).nivel());
        assertTrue(de(Roles.CAJERO, PaginaMenu.HISTORIAL_VENTAS).acciones().get(0).contains("sus propias ventas"));
        assertEquals(Nivel.CONSULTA, de(Roles.CAJERO, PaginaMenu.PRODUCTOS).nivel());
        assertEquals(Nivel.CONSULTA, de(Roles.CAJERO, PaginaMenu.CATEGORIAS).nivel());
        assertEquals(Nivel.CONSULTA, de(Roles.CAJERO, PaginaMenu.MEDIOS_PAGO).nivel());
        assertTrue(PermisosRol.sinAcceso(Roles.CAJERO).containsAll(List.of(PaginaMenu.USUARIOS, PaginaMenu.ROLES,
                PaginaMenu.COMPRAS, PaginaMenu.REPORTE_VENTAS, PaginaMenu.RECETAS)));
    }

    @Test
    void reportesPorRolSegunLosServices() {
        // ReporteService: ventas solo ADMINISTRADOR; inventario + ALMACEN; compras + COMPRAS.
        assertEquals(List.of(PaginaMenu.REPORTE_INVENTARIO), reportes(Roles.ALMACEN));
        assertEquals(List.of(PaginaMenu.REPORTE_COMPRAS), reportes(Roles.COMPRAS));
        assertEquals(List.of(), reportes(Roles.CAJERO));
    }

    @Test
    void almacenGestionaMermasYAjustesYComprasGestionaProveedoresYCompras() {
        assertEquals(Nivel.GESTION, de(Roles.ALMACEN, PaginaMenu.MERMAS_AJUSTES).nivel());
        assertEquals(Nivel.GESTION, de(Roles.ALMACEN, PaginaMenu.MOVIMIENTOS).nivel());
        assertEquals(Nivel.CONSULTA, de(Roles.ALMACEN, PaginaMenu.INSUMOS).nivel());
        assertEquals(Nivel.GESTION, de(Roles.COMPRAS, PaginaMenu.PROVEEDORES).nivel());
        assertEquals(Nivel.GESTION, de(Roles.COMPRAS, PaginaMenu.COMPRAS).nivel());
        assertEquals(Nivel.CONSULTA, de(Roles.COMPRAS, PaginaMenu.INSUMOS).nivel());
        assertTrue(PermisosRol.sinAcceso(Roles.ALMACEN).contains(PaginaMenu.COMPRAS));
    }

    @Test
    void seguridadYConfiguracionSonSoloDelAdministrador() {
        for (String rol : List.of(Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN)) {
            assertFalse(PermisosRol.porModulo(rol).containsKey("Seguridad"), rol);
        }
        assertTrue(PermisosRol.porModulo(Roles.ADMINISTRADOR).containsKey("Seguridad"));
    }

    @Test
    void agrupaPorModuloEnElOrdenDelPanel() {
        Map<String, List<Permiso>> g = PermisosRol.porModulo(Roles.ADMINISTRADOR);
        assertEquals(PermisosRol.MODULOS, List.copyOf(g.keySet()));
        assertEquals(List.of("General", "Catálogo", "Inventario", "Compras", "Reportes"),
                List.copyOf(PermisosRol.porModulo(Roles.COMPRAS).keySet()).stream()
                        .filter(m -> Stream.of("General", "Catálogo", "Inventario", "Compras", "Reportes").anyMatch(m::equals))
                        .toList());
    }

    private static List<PaginaMenu> reportes(String rol) {
        return PermisosRol.permisos(rol).stream().map(Permiso::pagina)
                .filter(p -> p.modulo().equals("Reportes")).toList();
    }
}
