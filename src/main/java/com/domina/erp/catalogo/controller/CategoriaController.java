package com.domina.erp.catalogo.controller;

import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.CategoriaResponse;
import com.domina.erp.catalogo.service.CategoriaService;
import com.domina.erp.shared.dto.EstadoRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    public List<CategoriaResponse> listar() {
        return categoriaService.listar();
    }

    public CategoriaResponse obtener(Long id) {
        return categoriaService.obtener(id);
    }

    public CategoriaResponse crear(CategoriaRequest request) {
        return categoriaService.crear(request);
    }

    public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
        return categoriaService.actualizar(id, request);
    }

    public CategoriaResponse cambiarEstado(Long id, EstadoRequest request) {
        return categoriaService.cambiarEstado(id, request);
    }
}
