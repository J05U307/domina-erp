package com.domina.erp.instalacion.controller;

import com.domina.erp.instalacion.dto.AdministradorInicialRequest;
import com.domina.erp.instalacion.service.InstalacionService;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import org.springframework.stereotype.Component;

/** Fachada para la UI del primer arranque. No requiere sesión. */
@Component
public class InstalacionController {

    private final InstalacionService instalacionService;

    public InstalacionController(InstalacionService instalacionService) {
        this.instalacionService = instalacionService;
    }

    public boolean requiereConfiguracionInicial() {
        return instalacionService.requiereConfiguracionInicial();
    }

    public UsuarioResponse crearAdministradorInicial(AdministradorInicialRequest request) {
        return instalacionService.crearAdministradorInicial(request);
    }
}
