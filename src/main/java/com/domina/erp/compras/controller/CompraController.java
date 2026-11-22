package com.domina.erp.compras.controller;

import com.domina.erp.compras.dto.CompraFiltro;
import com.domina.erp.compras.dto.CompraRequest;
import com.domina.erp.compras.dto.CompraResponse;
import com.domina.erp.compras.dto.CompraResumenResponse;
import com.domina.erp.compras.service.CompraService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

/** CU-12. Delgado: delega en {@link CompraService} (roles y reglas allí). */
@Component
public class CompraController {

    private final CompraService compraService;

    public CompraController(CompraService compraService) {
        this.compraService = compraService;
    }

    public Page<CompraResumenResponse> listar(CompraFiltro filtro, Pageable pageable) {
        return compraService.listar(filtro, pageable);
    }

    public CompraResponse obtener(Long id) {
        return compraService.obtener(id);
    }

    public CompraResponse crear(CompraRequest request) {
        return compraService.crear(request);
    }

    public CompraResponse actualizar(Long id, CompraRequest request) {
        return compraService.actualizar(id, request);
    }

    public void eliminar(Long id) {
        compraService.eliminar(id);
    }

    public CompraResponse confirmar(Long id) {
        return compraService.confirmar(id);
    }

    public CompraResponse asignarComprobante(Long id, String ref, String nombre) {
        return compraService.asignarComprobante(id, ref, nombre);
    }

    public CompraResponse quitarComprobante(Long id) {
        return compraService.quitarComprobante(id);
    }

    public long contarBorradores() {
        return compraService.contarBorradores();
    }
}
