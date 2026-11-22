package com.domina.erp.terceros.controller;

import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.terceros.dto.ProveedorFiltro;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.dto.ProveedorResponse;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;
import com.domina.erp.terceros.service.ProveedorService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    public Page<ProveedorResponse> listar(ProveedorFiltro filtro, Pageable pageable) {
        return proveedorService.listar(filtro, pageable);
    }

    public List<ProveedorResumenResponse> buscarActivos(String texto, int limite) {
        return proveedorService.buscarActivos(texto, limite);
    }

    public ProveedorResponse obtener(Long id) {
        return proveedorService.obtener(id);
    }

    public ProveedorResponse crear(ProveedorRequest request) {
        return proveedorService.crear(request);
    }

    public ProveedorResponse actualizar(Long id, ProveedorRequest request) {
        return proveedorService.actualizar(id, request);
    }

    public ProveedorResponse cambiarEstado(Long id, EstadoRequest request) {
        return proveedorService.cambiarEstado(id, request);
    }
}
