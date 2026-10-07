package com.domina.erp.catalogo.controller;

import com.domina.erp.catalogo.dto.RecetaRequest;
import com.domina.erp.catalogo.dto.RecetaResponse;
import com.domina.erp.catalogo.service.RecetaService;
import org.springframework.stereotype.Component;

@Component
public class RecetaController {

    private final RecetaService recetaService;

    public RecetaController(RecetaService recetaService) {
        this.recetaService = recetaService;
    }

    public RecetaResponse obtenerPorVariante(Long idVariante) {
        return recetaService.obtenerPorVariante(idVariante);
    }

    public RecetaResponse guardar(Long idVariante, RecetaRequest request) {
        return recetaService.guardar(idVariante, request);
    }
}
