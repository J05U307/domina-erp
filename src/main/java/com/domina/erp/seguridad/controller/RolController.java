package com.domina.erp.seguridad.controller;

import com.domina.erp.seguridad.dto.RolRequest;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.service.RolService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RolController {

    private final RolService rolService;

    public RolController(RolService rolService) {
        this.rolService = rolService;
    }

    public List<RolResponse> listar() {
        return rolService.listar();
    }

    public RolResponse obtener(Long id) {
        return rolService.obtener(id);
    }

    public RolResponse actualizar(Long id, RolRequest request) {
        return rolService.actualizar(id, request);
    }

    public long usuariosActivos(Long id) {
        return rolService.usuariosActivos(id);
    }
}
