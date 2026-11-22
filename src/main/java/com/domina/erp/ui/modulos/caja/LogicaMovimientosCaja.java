package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.dto.MovimientoCajaFiltro;
import com.domina.erp.caja.dto.SesionCajaFiltro;
import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.infra.Formato;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;

/** Lógica pura de las pantallas de movimientos y sesiones de caja (sin JavaFX). */
final class LogicaMovimientosCaja {

    static final String CLAVE_FECHAS = "fechas";
    static final String CLAVE_TIPO = "tipo";
    static final String CLAVE_ESTADO = "estado";
    static final String MENOS = "−";

    private LogicaMovimientosCaja() {
    }

    static MovimientoCajaFiltro aFiltroMovimientos(Filtros f) {
        TipoMovimientoCaja tipo = f.valor(CLAVE_TIPO);
        return new MovimientoCajaFiltro(null, f.desde(CLAVE_FECHAS), f.hasta(CLAVE_FECHAS), tipo);
    }

    static SesionCajaFiltro aFiltroSesiones(Filtros f) {
        EstadoSesionCaja estado = f.valor(CLAVE_ESTADO);
        return new SesionCajaFiltro(null, f.desde(CLAVE_FECHAS), f.hasta(CLAVE_FECHAS), estado);
    }

    /** Sin orden elegido, lo más reciente primero. */
    static Pageable conOrden(Pageable p, String propiedad) {
        return p.getSort().isSorted() ? p
                : PageRequest.of(p.getPageNumber(), p.getPageSize(),
                        Sort.by(Sort.Order.desc(propiedad), Sort.Order.desc("id")));
    }

    /** "+S/ 20.00" para ingresos y "−S/ 20.00" para egresos (el monto se muestra en absoluto). */
    static String montoConSigno(TipoMovimientoCaja tipo, BigDecimal monto) {
        if (monto == null) {
            return "";
        }
        return (tipo == TipoMovimientoCaja.EGRESO ? MENOS : "+") + Formato.moneda(monto.abs());
    }

    static Tono tonoMonto(TipoMovimientoCaja tipo) {
        return tipo == TipoMovimientoCaja.EGRESO ? Tono.PELIGRO : Tono.EXITO;
    }

    /** Verde si cuadra, ámbar si sobra, rojo si falta; neutro si aún no hay diferencia (sesión abierta). */
    static Tono tonoDiferencia(BigDecimal diferencia) {
        if (diferencia == null) {
            return Tono.NEUTRO;
        }
        int c = diferencia.signum();
        return c == 0 ? Tono.EXITO : c > 0 ? Tono.ADVERTENCIA : Tono.PELIGRO;
    }

    /** "Cuadra", "Sobra S/ 5.00", "Falta S/ 5.00" o "—" si no hay diferencia. */
    static String textoDiferencia(BigDecimal diferencia) {
        if (diferencia == null) {
            return "—";
        }
        int c = diferencia.signum();
        if (c == 0) {
            return "Cuadra";
        }
        return (c > 0 ? "Sobra " : "Falta ") + Formato.moneda(diferencia.abs());
    }

    /** Monto o "—" cuando aún no existe (esperado/contado de una sesión abierta). */
    static String montoOGuion(BigDecimal monto) {
        return monto == null ? "—" : Formato.moneda(monto);
    }
}
