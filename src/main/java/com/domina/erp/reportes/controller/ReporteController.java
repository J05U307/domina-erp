package com.domina.erp.reportes.controller;

import com.domina.erp.reportes.dto.FiltroReporte;
import com.domina.erp.reportes.dto.InicioAdminResponse;
import com.domina.erp.reportes.dto.ReporteComprasResponse;
import com.domina.erp.reportes.dto.ReporteInventarioResponse;
import com.domina.erp.reportes.dto.ReporteVentasResponse;
import com.domina.erp.reportes.service.ReporteService;
import org.springframework.stereotype.Component;

/**
 * CU-17 / CU-18 (doc 7 §22). Delgado: delega en {@link ReporteService} (roles y reglas allí).
 * Ventas e Inicio: ADMINISTRADOR; inventario: ADMINISTRADOR o ALMACEN; compras: ADMINISTRADOR o COMPRAS.
 */
@Component
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    public ReporteVentasResponse reporteVentas(FiltroReporte filtro) {
        return reporteService.reporteVentas(filtro);
    }

    public ReporteInventarioResponse reporteInventario(FiltroReporte filtro, boolean soloBajoStock) {
        return reporteService.reporteInventario(filtro, soloBajoStock);
    }

    public ReporteComprasResponse reporteCompras(FiltroReporte filtro) {
        return reporteService.reporteCompras(filtro);
    }

    public InicioAdminResponse resumenInicio() {
        return reporteService.resumenInicio();
    }
}
