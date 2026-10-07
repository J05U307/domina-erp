package com.domina.erp.catalogo.service;

import com.domina.erp.catalogo.dto.DetalleRecetaRequest;
import com.domina.erp.catalogo.dto.DetalleRecetaResponse;
import com.domina.erp.catalogo.dto.RecetaRequest;
import com.domina.erp.catalogo.dto.RecetaResponse;
import com.domina.erp.catalogo.entity.DetalleReceta;
import com.domina.erp.catalogo.entity.Receta;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.catalogo.entity.VarianteProducto;
import com.domina.erp.catalogo.repository.RecetaRepository;
import com.domina.erp.catalogo.repository.VarianteProductoRepository;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RecetaService {

    private final RecetaRepository recetaRepository;
    private final VarianteProductoRepository varianteRepository;
    private final InsumoRepository insumoRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public RecetaService(RecetaRepository recetaRepository,
                         VarianteProductoRepository varianteRepository,
                         InsumoRepository insumoRepository,
                         Validador validador,
                         SesionUsuario sesionUsuario) {
        this.recetaRepository = recetaRepository;
        this.varianteRepository = varianteRepository;
        this.insumoRepository = insumoRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public RecetaResponse obtenerPorVariante(Long idVariante) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        Receta receta = recetaRepository.findByVarianteId(idVariante)
                .orElseThrow(() -> new NoEncontradoException("Receta para la variante", idVariante));
        return toResponse(receta);
    }

    @Transactional
    public RecetaResponse guardar(Long idVariante, RecetaRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        VarianteProducto variante = varianteRepository.findById(idVariante)
                .orElseThrow(() -> new NoEncontradoException("Variante", idVariante));
        if (variante.getProducto().getTipoProducto() != TipoProducto.PREPARADO) {
            throw new ReglaNegocioException("La receta solo aplica a productos preparados");
        }

        List<DetalleReceta> detalles = construirDetalles(request);

        Receta receta = recetaRepository.findByVarianteId(idVariante).orElse(null);
        if (receta == null) {
            receta = new Receta();
            receta.setVariante(variante);
            receta.setEstado(Estado.ACTIVO);
        } else {
            receta.limpiarDetalles();
            recetaRepository.flush();
        }
        detalles.forEach(receta::agregarDetalle);

        return toResponse(recetaRepository.save(receta));
    }

    private List<DetalleReceta> construirDetalles(RecetaRequest request) {
        Set<Long> insumosVistos = new HashSet<>();
        List<DetalleReceta> detalles = new ArrayList<>();
        for (DetalleRecetaRequest item : request.insumos()) {
            if (!insumosVistos.add(item.idInsumo())) {
                throw new ValidacionException("No se puede repetir un insumo en la receta");
            }
            Insumo insumo = insumoRepository.findById(item.idInsumo())
                    .orElseThrow(() -> new NoEncontradoException("Insumo", item.idInsumo()));
            if (insumo.getEstado() != Estado.ACTIVO) {
                throw new ReglaNegocioException("El insumo \"" + insumo.getNombre() + "\" no está activo");
            }
            DetalleReceta detalle = new DetalleReceta();
            detalle.setInsumo(insumo);
            detalle.setCantidad(item.cantidad());
            detalles.add(detalle);
        }
        return detalles;
    }

    private RecetaResponse toResponse(Receta receta) {
        List<DetalleRecetaResponse> insumos = receta.getDetalles().stream()
                .map(detalle -> new DetalleRecetaResponse(
                        detalle.getInsumo().getId(),
                        detalle.getInsumo().getNombre(),
                        detalle.getCantidad(),
                        detalle.getInsumo().getUnidadBase().getSimbolo()))
                .toList();
        return new RecetaResponse(receta.getId(), receta.getVariante().getId(), receta.getEstado(), insumos);
    }
}
