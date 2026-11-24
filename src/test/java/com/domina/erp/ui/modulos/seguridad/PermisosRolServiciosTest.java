package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.caja.service.CajaService;
import com.domina.erp.catalogo.service.CategoriaService;
import com.domina.erp.catalogo.service.ProductoService;
import com.domina.erp.compras.service.CompraService;
import com.domina.erp.configuracion.service.MedioPagoService;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.inventario.service.InventarioService;
import com.domina.erp.inventario.service.UnidadMedidaService;
import com.domina.erp.reportes.service.ReporteService;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.seguridad.service.RolService;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.service.ClienteService;
import com.domina.erp.terceros.service.ProveedorService;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ventas.service.VentaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Contrasta {@link PermisosRol} (y {@link PaginaMenu#visiblePara}) con los {@code requerirRol} REALES de
 * los Services: por cada página con una operación de lectura representativa, el rol debe poder
 * entrar al Service si y solo si la página es visible para él. Los argumentos nulos hacen que
 * el Service falle después de autorizar; solo se mira si lanzó {@link NoAutorizadoException}.
 */
@SpringBootTest
class PermisosRolServiciosTest {

    @Autowired SesionUsuario sesion;
    @Autowired ReporteService reportes;
    @Autowired CompraService compras;
    @Autowired ProveedorService proveedores;
    @Autowired ClienteService clientes;
    @Autowired InsumoService insumos;
    @Autowired InventarioService inventario;
    @Autowired VentaService ventas;
    @Autowired CajaService caja;
    @Autowired UsuarioService usuarios;
    @Autowired RolService roles;
    @Autowired CategoriaService categorias;
    @Autowired UnidadMedidaService unidades;
    @Autowired ProductoService productos;
    @Autowired MedioPagoService mediosPago;

    @AfterEach
    void cerrar() {
        sesion.cerrar();
    }

    @Test
    void laPaginaEsVisibleSiYSoloSiElServiceAutorizaAlRol() {
        Map<PaginaMenu, Runnable> sondas = new LinkedHashMap<>();
        sondas.put(PaginaMenu.REPORTE_VENTAS, () -> reportes.reporteVentas(null));
        sondas.put(PaginaMenu.REPORTE_INVENTARIO, () -> reportes.reporteInventario(null, false));
        sondas.put(PaginaMenu.REPORTE_COMPRAS, () -> reportes.reporteCompras(null));
        sondas.put(PaginaMenu.COMPRAS, () -> compras.listar(null, null));
        sondas.put(PaginaMenu.PROVEEDORES, () -> proveedores.listar(null, null));
        sondas.put(PaginaMenu.CLIENTES, () -> clientes.listar(null, null));
        sondas.put(PaginaMenu.INSUMOS, () -> insumos.listar(null, null));
        sondas.put(PaginaMenu.MOVIMIENTOS, () -> inventario.listarMovimientos(1L, null, null));
        sondas.put(PaginaMenu.HISTORIAL_VENTAS, () -> ventas.listar(null, null));
        sondas.put(PaginaMenu.CAJA_APERTURA, () -> caja.estado());
        sondas.put(PaginaMenu.USUARIOS, () -> usuarios.listar(null, null));
        sondas.put(PaginaMenu.ROLES, () -> roles.listar());
        sondas.put(PaginaMenu.CATEGORIAS, () -> categorias.listar());
        sondas.put(PaginaMenu.UNIDADES, () -> unidades.listar());
        sondas.put(PaginaMenu.PRODUCTOS, () -> productos.listar(null, null));
        sondas.put(PaginaMenu.MEDIOS_PAGO, () -> mediosPago.listar());

        for (String rol : List.of(Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN)) {
            sesion.iniciar(new UsuarioSesionResponse(99L, "prueba", "Prueba", "Rol", rol));
            List<PaginaMenu> visibles = PermisosRol.permisos(rol).stream().map(PermisosRol.Permiso::pagina).toList();
            for (Map.Entry<PaginaMenu, Runnable> e : sondas.entrySet()) {
                assertEquals(visibles.contains(e.getKey()), autorizado(e.getValue()),
                        rol + " en " + e.getKey());
            }
        }
    }

    private static boolean autorizado(Runnable operacion) {
        try {
            operacion.run();
        } catch (NoAutorizadoException ex) {
            return false;
        } catch (RuntimeException ex) {
            // Autorizado: falló después, por los argumentos de la sonda.
        }
        return true;
    }
}
