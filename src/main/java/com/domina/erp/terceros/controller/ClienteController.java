package com.domina.erp.terceros.controller;

import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.dto.ClienteFiltro;
import com.domina.erp.terceros.dto.ClienteResponse;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.terceros.dto.ClienteUpdateRequest;
import com.domina.erp.terceros.service.ClienteService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    public Page<ClienteResponse> listar(ClienteFiltro filtro, Pageable pageable) {
        return clienteService.listar(filtro, pageable);
    }

    public List<ClienteResumenResponse> buscarActivos(String texto, int limite) {
        return clienteService.buscarActivos(texto, limite);
    }

    public ClienteResponse obtener(Long id) {
        return clienteService.obtener(id);
    }

    public ClienteResponse crear(ClienteCreateRequest request) {
        return clienteService.crear(request);
    }

    public ClienteResponse actualizar(Long id, ClienteUpdateRequest request) {
        return clienteService.actualizar(id, request);
    }

    public ClienteResponse cambiarEstado(Long id, EstadoRequest request) {
        return clienteService.cambiarEstado(id, request);
    }
}
