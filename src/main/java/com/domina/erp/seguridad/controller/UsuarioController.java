package com.domina.erp.seguridad.controller;

import com.domina.erp.seguridad.dto.CambioPasswordRequest;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.dto.UsuarioFiltro;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.seguridad.dto.UsuarioUpdateRequest;
import com.domina.erp.seguridad.service.UsuarioService;
import com.domina.erp.shared.dto.EstadoRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    public Page<UsuarioResponse> listar(UsuarioFiltro filtro, Pageable pageable) {
        return usuarioService.listar(filtro, pageable);
    }

    public UsuarioResponse obtener(Long id) {
        return usuarioService.obtener(id);
    }

    public UsuarioResponse crear(UsuarioCreateRequest request) {
        return usuarioService.crear(request);
    }

    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request) {
        return usuarioService.actualizar(id, request);
    }

    public UsuarioResponse cambiarEstado(Long id, EstadoRequest request) {
        return usuarioService.cambiarEstado(id, request);
    }

    public void cambiarPassword(Long id, CambioPasswordRequest request) {
        usuarioService.cambiarPassword(id, request);
    }
}
