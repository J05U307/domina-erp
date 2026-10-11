package com.domina.erp.inventario.controller;

import com.domina.erp.inventario.dto.AjusteInventarioRequest;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.InsumoUpdateRequest;
import com.domina.erp.inventario.dto.MermaRequest;
import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.service.InsumoService;
import com.domina.erp.inventario.service.InventarioService;
import com.domina.erp.shared.dto.EstadoRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public class InsumoController {

    private final InsumoService insumoService;
    private final InventarioService inventarioService;

    public InsumoController(InsumoService insumoService, InventarioService inventarioService) {
        this.insumoService = insumoService;
        this.inventarioService = inventarioService;
    }

    public Page<InsumoResponse> listar(InsumoFiltro filtro, Pageable pageable) {
        return insumoService.listar(filtro, pageable);
    }

    public InsumoResponse obtener(Long id) {
        return insumoService.obtener(id);
    }

    public InsumoResponse crear(InsumoCreateRequest request) {
        return insumoService.crear(request);
    }

    public InsumoResponse actualizar(Long id, InsumoUpdateRequest request) {
        return insumoService.actualizar(id, request);
    }

    public InsumoResponse cambiarEstado(Long id, EstadoRequest request) {
        return insumoService.cambiarEstado(id, request);
    }

    public MovimientoInventarioResponse registrarMerma(Long idInsumo, MermaRequest request) {
        return inventarioService.registrarMerma(idInsumo, request);
    }

    public MovimientoInventarioResponse registrarAjuste(Long idInsumo, AjusteInventarioRequest request) {
        return inventarioService.registrarAjuste(idInsumo, request);
    }

    public Page<MovimientoInventarioResponse> listarMovimientos(Long idInsumo,
                                                                MovimientoFiltro filtro,
                                                                Pageable pageable) {
        return inventarioService.listarMovimientos(idInsumo, filtro, pageable);
    }
}
