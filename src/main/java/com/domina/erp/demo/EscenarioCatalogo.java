package com.domina.erp.demo;

import com.domina.erp.catalogo.dto.DetalleRecetaRequest;
import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.RecetaRequest;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.catalogo.service.ProductoService;
import com.domina.erp.catalogo.service.RecetaService;
import com.domina.erp.demo.DatosCafeteria.ProductoDemo;
import com.domina.erp.demo.DatosCafeteria.VarianteDemo;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Productos con sus variantes: PREPARADO con receta completa (cantidades en unidad base) y REVENTA
 * con su insumo. Lo que ya existe (mismo nombre) se reutiliza; a una variante preparada sin receta
 * se le crea la receta.
 */
@Component
@ConditionalOnProperty(name = ModoDemo.PROPIEDAD)
class EscenarioCatalogo {

    private final ProductoService productoService;
    private final RecetaService recetaService;
    private final ConsultasDemo consultas;
    private final Actuar actuar;

    EscenarioCatalogo(ProductoService productoService, RecetaService recetaService, ConsultasDemo consultas,
                      Actuar actuar) {
        this.productoService = productoService;
        this.recetaService = recetaService;
        this.consultas = consultas;
        this.actuar = actuar;
    }

    void cargar(ContextoDemo ctx) {
        actuar.como(ctx.admin, () -> {
            for (ProductoDemo p : DatosCafeteria.PRODUCTOS) {
                producto(ctx, p);
            }
            return null;
        });
    }

    private void producto(ContextoDemo ctx, ProductoDemo p) {
        Long idProducto = consultas.id("Producto", "nombre", p.nombre()).orElseGet(() -> {
            ctx.sumar("Productos", 1);
            return productoService.crear(new ProductoCreateRequest(ctx.categorias.get(p.categoria()), p.nombre(),
                    p.descripcion(), p.tipo())).id();
        });
        List<Long> variantes = new ArrayList<>();
        for (VarianteDemo v : p.variantes()) {
            Long idInsumo = v.insumoReventa() == null ? null : ctx.insumos.get(v.insumoReventa());
            Long idVariante = consultas.idVariante(idProducto, v.nombre()).orElseGet(() -> {
                ctx.sumar("Variantes", 1);
                return productoService.crearVariante(idProducto,
                        new VarianteCreateRequest(v.nombre(), v.precio(), idInsumo)).id();
            });
            if (p.tipo() == TipoProducto.PREPARADO && !consultas.tieneReceta(idVariante)) {
                List<DetalleRecetaRequest> insumos = v.receta().entrySet().stream()
                        .map(e -> new DetalleRecetaRequest(ctx.insumos.get(e.getKey()), e.getValue()))
                        .toList();
                recetaService.guardar(idVariante, new RecetaRequest(insumos));
                ctx.sumar("Recetas", 1);
            }
            variantes.add(idVariante);
        }
        ctx.vendibles.add(new ContextoDemo.ProductoVendible(p.nombre(), p.peso(), List.copyOf(variantes)));
    }
}
