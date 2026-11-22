package com.domina.erp.ui.modulos.caja;

import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.dto.TotalMedioPago;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.complejos.AsistenteCierreCaja;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.shell.Sidebar;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Reglas y textos puros de la caja (sin JavaFX): indicador del Sidebar, tarjeta
 * de estado, aviso de caja abierta desde otro día, toast del cierre y datos del
 * asistente de cierre.
 *
 * <pre>{@code
 * LogicaCaja.textoIndicador(estado, LocalDate.now());   // "Caja abierta desde 08:00"
 * LogicaCaja.avisoOtroDia(apertura);                    // "Esta caja está abierta desde el sáb 21/11 08:00. ..."
 * }</pre>
 */
public final class LogicaCaja {

    /** Movimientos recientes que se muestran bajo la tarjeta. */
    static final int ULTIMOS_MOVIMIENTOS = 5;

    private static final String[] DIAS = {"lun", "mar", "mié", "jue", "vie", "sáb", "dom"};
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private LogicaCaja() {
    }

    // ------------------------------------------------------------ indicador del Sidebar

    /** Indicador de caja del Sidebar para este estado ({@code null} = no hay estado: se oculta). */
    public static Sidebar.IndicadorCaja indicador(EstadoCajaResponse estado, LocalDate hoy) {
        if (estado == null) {
            return null;
        }
        Sidebar.EstadoIndicador tipo = !estado.abierta() ? Sidebar.EstadoIndicador.CERRADA
                : deOtroDia(estado, hoy) ? Sidebar.EstadoIndicador.AVISO : Sidebar.EstadoIndicador.ABIERTA;
        String texto = textoIndicador(estado, hoy);
        String caja = estado.caja() == null ? null : estado.caja().nombre();
        String tooltip = caja == null ? texto : texto + " · " + caja;
        return new Sidebar.IndicadorCaja(tipo, texto, tooltip);
    }

    /**
     * "Caja abierta desde 08:00" (hoy), "Caja abierta desde ayer", "Caja abierta
     * desde el 19/11", "Caja cerrada" o "Caja sin elegir" (PC sin caja asignada).
     */
    static String textoIndicador(EstadoCajaResponse estado, LocalDate hoy) {
        if (estado == null || !estado.configurada()) {
            return "Caja sin elegir";
        }
        if (!estado.abierta()) {
            return "Caja cerrada";
        }
        LocalDateTime apertura = estado.fechaApertura();
        if (apertura == null) {
            return "Caja abierta";
        }
        LocalDate dia = apertura.toLocalDate();
        if (!dia.isBefore(hoy)) {
            return "Caja abierta desde " + HORA.format(apertura);
        }
        if (dia.equals(hoy.minusDays(1))) {
            return "Caja abierta desde ayer";
        }
        return "Caja abierta desde el " + DIA_MES.format(apertura);
    }

    /** ¿Abierta desde antes de hoy? (lo dice el backend o se deduce de la fecha). */
    static boolean deOtroDia(EstadoCajaResponse estado, LocalDate hoy) {
        if (estado == null || !estado.abierta()) {
            return false;
        }
        return estado.abiertaDesdeOtroDia()
                || (estado.fechaApertura() != null && estado.fechaApertura().toLocalDate().isBefore(hoy));
    }

    // ------------------------------------------------------------ tarjeta de estado

    /** "sáb 21/11 08:00". */
    static String fechaCorta(LocalDateTime fecha) {
        if (fecha == null) {
            return "";
        }
        return DIAS[fecha.getDayOfWeek().getValue() - 1] + " " + DIA_MES.format(fecha) + " " + HORA.format(fecha);
    }

    /** "Esta caja está abierta desde el sáb 21/11 08:00. Ciérrala para empezar un nuevo día." */
    static String avisoOtroDia(LocalDateTime apertura) {
        return "Esta caja está abierta desde el " + fechaCorta(apertura) + ". Ciérrala para empezar un nuevo día.";
    }

    /** "hoy desde las 08:00", "ayer desde las 20:15" o "desde el sáb 21/11 08:00". */
    static String desde(LocalDateTime apertura, LocalDate hoy) {
        if (apertura == null) {
            return "";
        }
        LocalDate dia = apertura.toLocalDate();
        if (dia.equals(hoy)) {
            return "hoy desde las " + HORA.format(apertura);
        }
        if (dia.equals(hoy.minusDays(1))) {
            return "ayer desde las " + HORA.format(apertura);
        }
        return "desde el " + fechaCorta(apertura);
    }

    /** "Abierta por Ana Pérez · hoy desde las 08:00". */
    static String detalleSesion(String usuario, LocalDateTime apertura, LocalDate hoy) {
        String quien = usuario == null || usuario.isBlank() ? "Abierta" : "Abierta por " + usuario.trim();
        String cuando = desde(apertura, hoy);
        return cuando.isEmpty() ? quien : quien + " · " + cuando;
    }

    /** Solo las cajas activas, para elegir la de esta PC. */
    static List<CajaResponse> cajasElegibles(List<CajaResponse> cajas) {
        if (cajas == null) {
            return List.of();
        }
        return cajas.stream().filter(c -> c.estado() == Estado.ACTIVO).toList();
    }

    /** Texto del badge de una caja en el selector. */
    static String estadoCajaSelector(CajaResponse caja) {
        return caja.abierta() ? "Abierta" : "Cerrada";
    }

    /** "1 cobro" / "4 cobros". */
    static String detalleMedio(TotalMedioPago medio) {
        long n = medio.cantidad();
        return n == 1 ? "1 cobro" : n + " cobros";
    }

    /** Datos del asistente de cierre a partir de la sesión abierta. */
    static AsistenteCierreCaja.DatosCierre datosCierre(SesionCajaResponse s) {
        List<AsistenteCierreCaja.MedioPago> otros = s.otrosMedios() == null ? List.of()
                : s.otrosMedios().stream()
                        .map(m -> new AsistenteCierreCaja.MedioPago(m.medio(), m.total()))
                        .toList();
        return new AsistenteCierreCaja.DatosCierre(s.montoInicial(), s.totalVentasEfectivo(), s.totalIngresos(),
                s.totalEgresos(), otros);
    }

    /** "+ S/ 20.00" (ingreso) o "− S/ 20.00" (egreso). */
    static String montoConSigno(TipoMovimientoCaja tipo, BigDecimal monto) {
        String m = Formato.moneda(monto == null ? BigDecimal.ZERO : monto);
        return (tipo == TipoMovimientoCaja.EGRESO ? "− " : "+ ") + m;
    }

    // ------------------------------------------------------------ resultados

    /** Toast tras cerrar: "Caja cerrada. Cuadró exacto." / "Caja cerrada con S/ 2.00 de sobrante". */
    static String mensajeCierre(BigDecimal diferencia) {
        int signo = diferencia == null ? 0 : diferencia.signum();
        if (signo == 0) {
            return "Caja cerrada. Cuadró exacto.";
        }
        return "Caja cerrada con " + Formato.moneda(diferencia.abs()) + (signo > 0 ? " de sobrante" : " de faltante");
    }

    /** Éxito si cuadra; advertencia si sobra o falta. */
    static Tono tonoCierre(BigDecimal diferencia) {
        return diferencia == null || diferencia.signum() == 0 ? Tono.EXITO : Tono.ADVERTENCIA;
    }

    /** Toast tras abrir: "Caja abierta con S/ 100.00". */
    static String mensajeApertura(BigDecimal montoInicial) {
        return "Caja abierta con " + Formato.moneda(montoInicial == null ? BigDecimal.ZERO : montoInicial);
    }

    /** Toast tras un movimiento: "Egreso de S/ 20.00 registrado". */
    static String mensajeMovimiento(TipoMovimientoCaja tipo, BigDecimal monto) {
        return (tipo == TipoMovimientoCaja.EGRESO ? "Egreso" : "Ingreso") + " de "
                + Formato.moneda(monto == null ? BigDecimal.ZERO : monto) + " registrado";
    }

    /**
     * Mensaje para el paso de confirmación del asistente: el del detalle
     * {@code observacion} (VALIDACION) si viene; si no, el de la excepción.
     */
    static String mensajeErrorCierre(Throwable error) {
        if (error instanceof NegocioException n) {
            for (DetalleError d : n.getDetalles()) {
                if ("observacion".equals(d.campo()) && d.mensaje() != null && !d.mensaje().isBlank()) {
                    return d.mensaje();
                }
            }
            if (n.getMessage() != null && !n.getMessage().isBlank()) {
                return n.getMessage();
            }
        }
        return "No se pudo cerrar la caja. Inténtalo de nuevo.";
    }

    /** ¿El error indica que la caja ya no está abierta (otra PC la cerró)? Hay que refrescar. */
    static boolean cambioDeEstado(Throwable error) {
        return error instanceof NegocioException n
                && ("CAJA_CERRADA".equals(n.getCodigo()) || "CAJA_YA_ABIERTA".equals(n.getCodigo())
                    || "CAJA_NO_CONFIGURADA".equals(n.getCodigo()));
    }

    // ------------------------------------------------------------ Inicio

    /** Línea bajo el esperado en la tarjeta de Inicio: "Caja 1 · abierta hoy desde las 08:00". */
    public static String textoInicioAbierta(String caja, LocalDateTime apertura, LocalDate hoy) {
        String cuando = desde(apertura, hoy);
        String base = caja == null || caja.isBlank() ? "Abierta" : caja.trim() + " · abierta";
        return cuando.isEmpty() ? base : base + " " + cuando;
    }

    /** ¿Mostrar el aviso de "abierta desde otro día" en Inicio? */
    public static boolean avisoInicio(EstadoCajaResponse estado, LocalDate hoy) {
        return deOtroDia(estado, hoy);
    }
}
