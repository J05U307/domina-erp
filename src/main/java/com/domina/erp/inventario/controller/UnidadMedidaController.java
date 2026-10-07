package com.domina.erp.inventario.controller;

import com.domina.erp.inventario.dto.UnidadMedidaRequest;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.service.UnidadMedidaService;
import com.domina.erp.shared.dto.EstadoRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UnidadMedidaController {

    private final UnidadMedidaService unidadMedidaService;

    public UnidadMedidaController(UnidadMedidaService unidadMedidaService) {
        this.unidadMedidaService = unidadMedidaService;
    }

    public List<UnidadMedidaResponse> listar() {
        return unidadMedidaService.listar();
    }

    public UnidadMedidaResponse obtener(Long id) {
        return unidadMedidaService.obtener(id);
    }

    public UnidadMedidaResponse crear(UnidadMedidaRequest request) {
        return unidadMedidaService.crear(request);
    }

    public UnidadMedidaResponse actualizar(Long id, UnidadMedidaRequest request) {
        return unidadMedidaService.actualizar(id, request);
    }

    public UnidadMedidaResponse cambiarEstado(Long id, EstadoRequest request) {
        return unidadMedidaService.cambiarEstado(id, request);
    }
}
