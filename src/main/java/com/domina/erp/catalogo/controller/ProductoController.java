package com.domina.erp.catalogo.controller;

import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.ProductoFiltro;
import com.domina.erp.catalogo.dto.ProductoResponse;
import com.domina.erp.catalogo.dto.ProductoUpdateRequest;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.dto.VarianteUpdateRequest;
import com.domina.erp.catalogo.service.ProductoService;
import com.domina.erp.shared.dto.EstadoRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    public Page<ProductoResponse> listar(ProductoFiltro filtro, Pageable pageable) {
        return productoService.listar(filtro, pageable);
    }

    public ProductoResponse obtener(Long id) {
        return productoService.obtener(id);
    }

    public ProductoResponse crear(ProductoCreateRequest request) {
        return productoService.crear(request);
    }

    public ProductoResponse actualizar(Long id, ProductoUpdateRequest request) {
        return productoService.actualizar(id, request);
    }

    public ProductoResponse cambiarEstado(Long id, EstadoRequest request) {
        return productoService.cambiarEstado(id, request);
    }

    public List<VarianteResponse> listarVariantes(Long idProducto) {
        return productoService.listarVariantes(idProducto);
    }

    public VarianteResponse obtenerVariante(Long idVariante) {
        return productoService.obtenerVariante(idVariante);
    }

    public List<VarianteResponse> listarVariantesPreparadas() {
        return productoService.listarVariantesPreparadas();
    }

    public VarianteResponse crearVariante(Long idProducto, VarianteCreateRequest request) {
        return productoService.crearVariante(idProducto, request);
    }

    public VarianteResponse actualizarVariante(Long idVariante, VarianteUpdateRequest request) {
        return productoService.actualizarVariante(idVariante, request);
    }

    public VarianteResponse cambiarEstadoVariante(Long idVariante, EstadoRequest request) {
        return productoService.cambiarEstadoVariante(idVariante, request);
    }
}
