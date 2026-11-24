package com.domina.erp.ventas.controller;

import com.domina.erp.ventas.dto.CajeroResumen;
import com.domina.erp.ventas.dto.CotizacionResponse;
import com.domina.erp.ventas.dto.InsumoDescontadoResponse;
import com.domina.erp.ventas.dto.TicketResponse;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.ProductoVentaResponse;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.ResumenHistorialResponse;
import com.domina.erp.ventas.dto.ResumenVentasResponse;
import com.domina.erp.ventas.dto.VentaFiltro;
import com.domina.erp.ventas.dto.VentaResponse;
import com.domina.erp.ventas.dto.VentaResumenResponse;
import com.domina.erp.ventas.service.VentaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * CU-06 / CU-07. Delgado: delega en {@link VentaService} (roles y reglas allí).
 * Opción B: el POS arma el carrito en memoria y cobra con {@link #registrar}, que crea la venta
 * ya CONFIRMADA; no hay {@code crear/actualizar/confirmar} de ventas EN_PROCESO.
 */
@Component
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    public List<ProductoVentaResponse> catalogoVenta() {
        return ventaService.catalogoVenta();
    }

    public CotizacionResponse cotizar(List<LineaVentaRequest> lineas) {
        return ventaService.cotizar(lineas);
    }

    public VentaResponse registrar(RegistrarVentaRequest request) {
        return ventaService.registrar(request);
    }

    public Page<VentaResumenResponse> listar(VentaFiltro filtro, Pageable pageable) {
        return ventaService.listar(filtro, pageable);
    }

    /** Cantidad y total del filtro actual del historial (CAJERO: solo las suyas). */
    public ResumenHistorialResponse totalesHistorial(VentaFiltro filtro) {
        return ventaService.totalesHistorial(filtro);
    }

    public VentaResponse obtener(Long id) {
        return ventaService.obtener(id);
    }

    /** Insumos descontados por la venta (mismos permisos que {@link #obtener}). */
    public List<InsumoDescontadoResponse> insumosDescontados(Long idVenta) {
        return ventaService.insumosDescontados(idVenta);
    }

    public TicketResponse obtenerTicket(Long idVenta) {
        return ventaService.obtenerTicket(idVenta);
    }

    public List<CajeroResumen> cajerosConVentas() {
        return ventaService.cajerosConVentas();
    }

    public ResumenVentasResponse resumenHoy() {
        return ventaService.resumenHoy();
    }

    public Optional<ResumenVentasResponse> resumenSesionActual() {
        return ventaService.resumenSesionActual();
    }
}
