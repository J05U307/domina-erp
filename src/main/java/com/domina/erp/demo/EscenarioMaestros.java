package com.domina.erp.demo;

import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.service.CategoriaService;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.demo.DatosCafeteria.CategoriaDemo;
import com.domina.erp.demo.DatosCafeteria.ClienteDemo;
import com.domina.erp.demo.DatosCafeteria.InsumoDemo;
import com.domina.erp.demo.DatosCafeteria.ProveedorDemo;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.terceros.service.ClienteService;
import com.domina.erp.terceros.service.ProveedorService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Datos maestros: unidades y medios de pago (los de la V1), categorías, insumos con stock mínimo,
 * proveedores (RUC con dígito verificador), clientes (DNI y RUC) y las cajas "Caja principal" (V1)
 * y "Barra". Lo que ya existe (mismo nombre o documento) se reutiliza.
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class EscenarioMaestros {

    private static final List<String> UNIDADES_V1 = List.of("gramo", "kilogramo", "mililitro", "litro", "unidad");

    private final CategoriaService categoriaService;
    private final InsumoService insumoService;
    private final ProveedorService proveedorService;
    private final ClienteService clienteService;
    private final CajaService cajaService;
    private final ConsultasDemo consultas;
    private final Actuar actuar;

    EscenarioMaestros(CategoriaService categoriaService, InsumoService insumoService,
                      ProveedorService proveedorService, ClienteService clienteService, CajaService cajaService,
                      ConsultasDemo consultas, Actuar actuar) {
        this.categoriaService = categoriaService;
        this.insumoService = insumoService;
        this.proveedorService = proveedorService;
        this.clienteService = clienteService;
        this.cajaService = cajaService;
        this.consultas = consultas;
        this.actuar = actuar;
    }

    void cargar(ContextoDemo ctx) {
        actuar.como(ctx.admin, () -> {
            unidadesYMedios(ctx);
            categorias(ctx);
            insumos(ctx);
            proveedores(ctx);
            clientes(ctx);
            cajas(ctx);
            return null;
        });
    }

    private void unidadesYMedios(ContextoDemo ctx) {
        for (String nombre : UNIDADES_V1) {
            ctx.unidades.put(nombre, consultas.id("UnidadMedida", "nombre", nombre).orElseThrow(
                    () -> new IllegalStateException("Falta la unidad de medida de la V1: " + nombre)));
        }
        ctx.efectivo = medio("Efectivo", TipoMedioPago.EFECTIVO);
        ctx.yape = medio("Yape", TipoMedioPago.DIGITAL);
        ctx.plin = medio("Plin", TipoMedioPago.DIGITAL);
        ctx.tarjeta = medio("Tarjeta", TipoMedioPago.TARJETA);
    }

    private Long medio(String nombre, TipoMedioPago tipo) {
        return consultas.idMedioPago(nombre, tipo).orElseThrow(
                () -> new IllegalStateException("No hay un medio de pago activo \"" + nombre + "\" (" + tipo + ")"));
    }

    private void categorias(ContextoDemo ctx) {
        for (CategoriaDemo c : DatosCafeteria.CATEGORIAS) {
            Long id = consultas.id("CategoriaProducto", "nombre", c.nombre()).orElseGet(() -> {
                ctx.sumar("Categorías", 1);
                return categoriaService.crear(new CategoriaRequest(c.nombre(), c.descripcion())).id();
            });
            ctx.categorias.put(c.nombre(), id);
        }
    }

    private void insumos(ContextoDemo ctx) {
        for (InsumoDemo i : DatosCafeteria.INSUMOS) {
            Long id = consultas.id("Insumo", "nombre", i.nombre()).orElseGet(() -> {
                ctx.sumar("Insumos", 1);
                return insumoService.crear(new InsumoCreateRequest(ctx.unidades.get(i.unidadBase()), i.nombre(),
                        null, i.minimo())).id();
            });
            ctx.insumos.put(i.clave(), id);
        }
    }

    private void proveedores(ContextoDemo ctx) {
        for (ProveedorDemo p : DatosCafeteria.PROVEEDORES) {
            Long id = consultas.id("Proveedor", "numeroDocumento", p.ruc()).orElseGet(() -> {
                ctx.sumar("Proveedores", 1);
                return proveedorService.crear(new ProveedorRequest(TipoDocumento.RUC, p.ruc(), p.razonSocial(),
                        p.telefono(), p.correo())).id();
            });
            ctx.proveedores.put(p.clave(), id);
        }
    }

    private void clientes(ContextoDemo ctx) {
        for (ClienteDemo c : DatosCafeteria.CLIENTES) {
            Long id = consultas.id("Cliente", "numeroDocumento", c.documento()).orElseGet(() -> {
                ctx.sumar("Clientes", 1);
                return clienteService.crear(new ClienteCreateRequest(c.tipo(), c.tipoDocumento(), c.documento(),
                        c.nombres(), c.apellidos(), c.razonSocial(), c.telefono(), c.correo())).id();
            });
            ctx.clientes.add(id);
        }
    }

    private void cajas(ContextoDemo ctx) {
        ctx.cajaPrincipal = caja(ctx, DatosCafeteria.CAJA_PRINCIPAL);
        ctx.cajaBarra = caja(ctx, DatosCafeteria.CAJA_BARRA);
    }

    private Long caja(ContextoDemo ctx, String nombre) {
        return consultas.id("Caja", "nombre", nombre).orElseGet(() -> {
            ctx.sumar("Cajas", 1);
            return cajaService.crearCaja(new CajaRequest(nombre)).id();
        });
    }
}
