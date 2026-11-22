package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.MovimientoCajaRequest;
import com.domina.erp.caja.dto.MovimientoCajaResponse;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.tema.Tokens;

import java.math.BigDecimal;
import java.util.function.Consumer;

/**
 * Modal para registrar un ingreso o un egreso manual de efectivo en la sesión
 * abierta (CU-10). El tipo lo decide quien lo abre (botón "Registrar ingreso" o
 * "Registrar egreso"); el modal solo pide monto y motivo. Los errores del
 * backend ({@code EFECTIVO_INSUFICIENTE}, {@code CAJA_CERRADA}) salen en la
 * alerta del formulario.
 *
 * <pre>{@code
 * ModalMovimientoCaja.abrir(caja, TipoMovimientoCaja.EGRESO, esperado, m -> recargar());
 * }</pre>
 */
public final class ModalMovimientoCaja {

    static final int MAX_MOTIVO = 250;

    private ModalMovimientoCaja() {
    }

    /**
     * @param disponible efectivo esperado en caja (para la ayuda del egreso); {@code null} = no se muestra
     * @param alGuardar  en el hilo de UI, tras registrar (el toast ya lo pone el modal)
     */
    public static ModalFormulario<MovimientoCajaRequest, MovimientoCajaResponse> abrir(
            CajaController caja, TipoMovimientoCaja tipo, BigDecimal disponible,
            Consumer<MovimientoCajaResponse> alGuardar) {
        boolean egreso = tipo == TipoMovimientoCaja.EGRESO;
        CampoFormulario<BigDecimal> monto = CampoFormulario.moneda("monto", "Monto").obligatorio()
                .validar(v -> v.signum() > 0 ? null : "El monto debe ser mayor que cero");
        if (egreso && disponible != null) {
            monto.ayuda("En caja hay " + Formato.moneda(disponible), Tono.NEUTRO);
            monto.validar(v -> v.compareTo(disponible) > 0
                    ? "No puede ser mayor que el efectivo en caja (" + Formato.moneda(disponible) + ")" : null);
        }
        CampoFormulario<String> motivo = CampoFormulario.texto("motivo", "Motivo").obligatorio().max(MAX_MOTIVO)
                .placeholder(egreso ? "Ej.: compra de hielo, pago de delivery" : "Ej.: sencillo para vuelto");
        return ModalFormulario.<MovimientoCajaRequest, MovimientoCajaResponse>nuevo(
                        egreso ? "Registrar egreso" : "Registrar ingreso")
                .subtitulo(egreso ? "Sale efectivo de la caja" : "Entra efectivo a la caja")
                .campo(monto, motivo).columnas(1).ancho(Tokens.ANCHO_MODAL_SM)
                .construir(v -> new MovimientoCajaRequest(tipo, v.decimal("monto"), v.texto("motivo")))
                .guardar(caja::registrarMovimiento)
                .textoGuardar(egreso ? "Registrar egreso" : "Registrar ingreso")
                .exito(m -> LogicaCaja.mensajeMovimiento(m.tipo(), m.monto()))
                .alGuardar(alGuardar)
                .abrir();
    }
}
