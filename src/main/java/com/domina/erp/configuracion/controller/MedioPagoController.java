package com.domina.erp.configuracion.controller;

import com.domina.erp.configuracion.dto.MedioPagoRequest;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.configuracion.service.MedioPagoService;
import com.domina.erp.shared.dto.EstadoRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MedioPagoController {

    private final MedioPagoService medioPagoService;

    public MedioPagoController(MedioPagoService medioPagoService) {
        this.medioPagoService = medioPagoService;
    }

    public List<MedioPagoResponse> listar() {
        return medioPagoService.listar();
    }

    public MedioPagoResponse obtener(Long id) {
        return medioPagoService.obtener(id);
    }

    public MedioPagoResponse crear(MedioPagoRequest request) {
        return medioPagoService.crear(request);
    }

    public MedioPagoResponse actualizar(Long id, MedioPagoRequest request) {
        return medioPagoService.actualizar(id, request);
    }

    public MedioPagoResponse cambiarEstado(Long id, EstadoRequest request) {
        return medioPagoService.cambiarEstado(id, request);
    }
}
