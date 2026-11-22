package com.domina.erp.caja.controller;

import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.caja.dto.CierreCajaRequest;
import com.domina.erp.caja.dto.CierreCajaResponse;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.dto.MovimientoCajaFiltro;
import com.domina.erp.caja.dto.MovimientoCajaRequest;
import com.domina.erp.caja.dto.MovimientoCajaResponse;
import com.domina.erp.caja.dto.MovimientoUnificadoFiltro;
import com.domina.erp.caja.dto.MovimientoUnificadoResponse;
import com.domina.erp.caja.dto.SesionCajaFiltro;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResumenResponse;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.caja.service.MovimientosCajaService;
import com.domina.erp.shared.dto.EstadoRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** CU-09 / CU-10. Delgado: delega en {@link CajaService} (roles y reglas allí). */
@Component
public class CajaController {

    private final CajaService cajaService;
    private final MovimientosCajaService movimientosCajaService;

    public CajaController(CajaService cajaService, MovimientosCajaService movimientosCajaService) {
        this.cajaService = cajaService;
        this.movimientosCajaService = movimientosCajaService;
    }

    public EstadoCajaResponse estado() {
        return cajaService.estado();
    }

    public Optional<SesionCajaResponse> sesionActual() {
        return cajaService.sesionActual();
    }

    public SesionCajaResponse abrir(AperturaCajaRequest request) {
        return cajaService.abrir(request);
    }

    public MovimientoCajaResponse registrarMovimiento(MovimientoCajaRequest request) {
        return cajaService.registrarMovimiento(request);
    }

    public CierreCajaResponse cerrar(CierreCajaRequest request) {
        return cajaService.cerrar(request);
    }

    public Page<MovimientoCajaResponse> listarMovimientos(MovimientoCajaFiltro filtro, Pageable pageable) {
        return cajaService.listarMovimientos(filtro, pageable);
    }

    /**
     * Ingresos/egresos manuales y pagos de ventas CONFIRMADAS en una sola lista (solo lectura).
     * Orden por fecha (DESC por defecto); ver {@link MovimientosCajaService}.
     */
    public Page<MovimientoUnificadoResponse> listarMovimientosUnificados(MovimientoUnificadoFiltro filtro,
                                                                         Pageable pageable) {
        return movimientosCajaService.listar(filtro, pageable);
    }

    public Page<SesionCajaResumenResponse> listarSesiones(SesionCajaFiltro filtro, Pageable pageable) {
        return cajaService.listarSesiones(filtro, pageable);
    }

    public List<CajaResponse> cajas() {
        return cajaService.cajas();
    }

    public CajaResponse crearCaja(CajaRequest request) {
        return cajaService.crearCaja(request);
    }

    public CajaResponse renombrarCaja(Long id, CajaRequest request) {
        return cajaService.renombrarCaja(id, request);
    }

    public CajaResponse cambiarEstadoCaja(Long id, EstadoRequest request) {
        return cajaService.cambiarEstadoCaja(id, request);
    }

    public Optional<CajaResponse> cajaDeEstaPc() {
        return cajaService.cajaDeEstaPc();
    }

    /** true si la caja la fija config/local.properties: la UI no ofrece cambiarla. */
    public boolean cajaDeEstaPcFija() {
        return cajaService.cajaDeEstaPcFija();
    }

    public CajaResponse usarCaja(Long idCaja) {
        return cajaService.usarCaja(idCaja);
    }
}
