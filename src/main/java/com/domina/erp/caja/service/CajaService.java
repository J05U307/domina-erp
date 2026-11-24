package com.domina.erp.caja.service;

import com.domina.erp.caja.dto.AperturaCajaRequest;
import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.caja.dto.CierreCajaRequest;
import com.domina.erp.caja.dto.CierreCajaResponse;
import com.domina.erp.caja.dto.EstadoCajaResponse;
import com.domina.erp.caja.dto.MovimientoCajaFiltro;
import com.domina.erp.caja.dto.MovimientoCajaRequest;
import com.domina.erp.caja.dto.MovimientoCajaResponse;
import com.domina.erp.caja.dto.SesionCajaFiltro;
import com.domina.erp.caja.dto.SesionCajaResponse;
import com.domina.erp.caja.dto.SesionCajaResumenResponse;
import com.domina.erp.caja.dto.TotalMedioPago;
import com.domina.erp.caja.entity.Caja;
import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.MovimientoCaja;
import com.domina.erp.caja.entity.SesionCaja;
import com.domina.erp.caja.entity.TipoMovimientoCaja;
import com.domina.erp.caja.repository.CajaEspecificaciones;
import com.domina.erp.caja.repository.CajaRepository;
import com.domina.erp.caja.repository.MovimientoCajaRepository;
import com.domina.erp.caja.repository.SesionCajaRepository;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import com.domina.erp.ventas.entity.EstadoVenta;
import com.domina.erp.ventas.repository.PagoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * CU-09 / CU-10. Caja: ADMINISTRADOR y CAJERO (doc 7 §27.2); gestión de cajas solo ADMINISTRADOR.
 *
 * <p>Reglas:
 * <ul>
 *   <li>Cada PC usa una caja ({@link CajaLocal}); abrir, movimientos y cierre actúan sobre la
 *       sesión de ESA caja. Sin caja elegida → {@code CAJA_NO_CONFIGURADA}.</li>
 *   <li>Una sola sesión ABIERTA por caja (RN-20): {@code CAJA_YA_ABIERTA}, también si la BD lo
 *       impide (índice único) por una carrera entre dos PCs. Cajas distintas pueden estar
 *       abiertas a la vez. Caja inactiva → {@code CAJA_INACTIVA}.</li>
 *   <li>Monto esperado = monto inicial + Σ pagos EFECTIVO ({@code pago.monto}) de ventas
 *       CONFIRMADAS de la sesión + Σ INGRESOS − Σ EGRESOS. Yape/Plin/tarjeta/otros van aparte
 *       en "otros medios" y no suman. Los pagos de ventas nunca se duplican como movimientos.</li>
 *   <li>Movimiento: monto &gt; 0, motivo obligatorio; un egreso no puede dejar el efectivo
 *       esperado en negativo ({@code EFECTIVO_INSUFICIENTE}).</li>
 *   <li>Cierre (RN-21/22): diferencia = contado − esperado; si ≠ 0 la observación es
 *       obligatoria ({@code VALIDACION}, campo {@code observacion}). Puede cerrar un usuario
 *       distinto al que abrió (queda en {@code id_usuario_cierre}). Una sesión de otro día se
 *       cierra normalmente.</li>
 *   <li>Concurrencia: movimientos y cierre bloquean la fila de la sesión
 *       ({@code PESSIMISTIC_WRITE}); sobre sesión ya cerrada → {@code CAJA_CERRADA}. Abrir y
 *       activar/desactivar bloquean la fila de la caja.</li>
 *   <li>No se desactiva una caja con sesión abierta ({@code CAJA_CON_SESION_ABIERTA}); nombre
 *       único sin distinguir mayúsculas ({@code CAJA_DUPLICADA}).</li>
 *   <li>Montos en escala 2, HALF_UP.</li>
 * </ul>
 */
@Service
public class CajaService {

    public static final String CAJA_YA_ABIERTA = "CAJA_YA_ABIERTA";
    public static final String CAJA_CERRADA = "CAJA_CERRADA";
    public static final String CAJA_NO_CONFIGURADA = "CAJA_NO_CONFIGURADA";
    public static final String CAJA_INACTIVA = "CAJA_INACTIVA";
    public static final String CAJA_CON_SESION_ABIERTA = "CAJA_CON_SESION_ABIERTA";
    public static final String CAJA_DUPLICADA = "CAJA_DUPLICADA";
    public static final String EFECTIVO_INSUFICIENTE = "EFECTIVO_INSUFICIENTE";

    private static final int ESCALA_MONTO = 2;
    private static final RoundingMode REDONDEO = RoundingMode.HALF_UP;
    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(ESCALA_MONTO);

    private static final Logger log = LoggerFactory.getLogger(CajaService.class);

    private final CajaRepository cajaRepository;
    private final SesionCajaRepository sesionCajaRepository;
    private final MovimientoCajaRepository movimientoCajaRepository;
    private final PagoRepository pagoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CajaLocal cajaLocal;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public CajaService(CajaRepository cajaRepository,
                       SesionCajaRepository sesionCajaRepository,
                       MovimientoCajaRepository movimientoCajaRepository,
                       PagoRepository pagoRepository,
                       UsuarioRepository usuarioRepository,
                       CajaLocal cajaLocal,
                       Validador validador,
                       SesionUsuario sesionUsuario) {
        this.cajaRepository = cajaRepository;
        this.sesionCajaRepository = sesionCajaRepository;
        this.movimientoCajaRepository = movimientoCajaRepository;
        this.pagoRepository = pagoRepository;
        this.usuarioRepository = usuarioRepository;
        this.cajaLocal = cajaLocal;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    // ------------------------------------------------------------------ caja de esta PC

    @Transactional(readOnly = true)
    public Optional<CajaResponse> cajaDeEstaPc() {
        requerirAcceso();
        return cajaConfigurada().map(this::toCaja);
    }

    /** true si la caja de esta PC la fija {@code config/local.properties} (no se elige en la UI). */
    public boolean cajaDeEstaPcFija() {
        requerirAcceso();
        return cajaLocal.esFija();
    }

    /** Fija la caja que usa esta PC (preferencias locales del usuario, no la BD compartida). */
    @Transactional(readOnly = true)
    public CajaResponse usarCaja(Long idCaja) {
        requerirAcceso();
        if (idCaja == null) {
            throw new ValidacionException("Seleccione una caja",
                    List.of(new DetalleError("idCaja", "Seleccione una caja")));
        }
        Caja caja = buscarCaja(idCaja);
        exigirActiva(caja);
        cajaLocal.guardar(caja.getId());
        log.info("Esta PC usará la caja id={} ({})", caja.getId(), caja.getNombre());
        return toCaja(caja);
    }

    // ------------------------------------------------------------------ consultas de sesión

    @Transactional(readOnly = true)
    public EstadoCajaResponse estado() {
        requerirAcceso();
        Optional<Caja> caja = cajaConfigurada();
        if (caja.isEmpty()) {
            return new EstadoCajaResponse(false, null, false, null, null, null, false);
        }
        Optional<SesionCaja> sesion = sesionCajaRepository.buscarPorCajaYEstado(caja.get().getId(), EstadoSesionCaja.ABIERTA);
        CajaResponse cajaResponse = new CajaResponse(caja.get().getId(), caja.get().getNombre(),
                caja.get().getEstado(), sesion.isPresent());
        return sesion
                .map(s -> new EstadoCajaResponse(true, cajaResponse, true, s.getId(), local(s.getFechaApertura()),
                        nombreUsuario(s.getUsuarioApertura()), deOtroDia(s)))
                .orElseGet(() -> new EstadoCajaResponse(true, cajaResponse, false, null, null, null, false));
    }

    /** Sesión ABIERTA de la caja de esta PC con su cuadre en vivo; vacío si está cerrada o sin configurar. */
    @Transactional(readOnly = true)
    public Optional<SesionCajaResponse> sesionActual() {
        requerirAcceso();
        return cajaConfigurada()
                .flatMap(c -> sesionCajaRepository.buscarPorCajaYEstado(c.getId(), EstadoSesionCaja.ABIERTA))
                .map(s -> toSesion(s, cuadre(s)));
    }

    // ------------------------------------------------------------------ abrir

    @Transactional
    public SesionCajaResponse abrir(AperturaCajaRequest request) {
        requerirAcceso();
        validador.validar(request);
        BigDecimal montoInicial = monto(request.montoInicial());

        Long idCaja = idCajaObligatorio();
        Caja caja = cajaRepository.buscarParaActualizar(idCaja)
                .orElseThrow(() -> new NoEncontradoException("Caja", idCaja));
        exigirActiva(caja);
        if (sesionCajaRepository.existsByCajaIdAndEstado(caja.getId(), EstadoSesionCaja.ABIERTA)) {
            throw yaAbierta(caja);
        }

        SesionCaja sesion = new SesionCaja();
        sesion.setCaja(caja);
        sesion.setUsuarioApertura(usuarioActual());
        sesion.setFechaApertura(OffsetDateTime.now());
        sesion.setMontoInicial(montoInicial);
        sesion.setEstado(EstadoSesionCaja.ABIERTA);
        try {
            sesion = sesionCajaRepository.saveAndFlush(sesion);
        } catch (DataIntegrityViolationException ex) {
            // Segunda barrera: el índice único de la BD (otra PC abrió la misma caja a la vez).
            log.warn("La BD impidió abrir otra sesión en la caja id={}", caja.getId());
            throw yaAbierta(caja);
        }
        log.info("Caja id={} abierta: sesión id={} monto inicial={}", caja.getId(), sesion.getId(), montoInicial);
        return toSesion(sesion, cuadre(sesion));
    }

    // ------------------------------------------------------------------ movimientos

    @Transactional
    public MovimientoCajaResponse registrarMovimiento(MovimientoCajaRequest request) {
        requerirAcceso();
        validador.validar(request);
        BigDecimal monto = monto(request.monto());
        if (monto.signum() <= 0) {
            throw new ValidacionException("El monto debe ser mayor que cero",
                    List.of(new DetalleError("monto", "El monto debe ser mayor que cero")));
        }
        String motivo = request.motivo().trim();

        SesionCaja sesion = sesionAbiertaBloqueada();
        if (request.tipo() == TipoMovimientoCaja.EGRESO) {
            BigDecimal disponible = cuadre(sesion).esperado();
            if (monto.compareTo(disponible) > 0) {
                throw new ReglaNegocioException(EFECTIVO_INSUFICIENTE,
                        "El egreso (" + monto + ") supera el efectivo esperado en caja (" + disponible + ")");
            }
        }

        MovimientoCaja movimiento = new MovimientoCaja();
        movimiento.setSesionCaja(sesion);
        movimiento.setUsuario(usuarioActual());
        movimiento.setTipo(request.tipo());
        movimiento.setMonto(monto);
        movimiento.setMotivo(motivo);
        movimiento.setFecha(OffsetDateTime.now());
        movimiento = movimientoCajaRepository.save(movimiento);
        log.info("Caja: {} de {} en sesión id={}", request.tipo(), monto, sesion.getId());
        return toMovimiento(movimiento);
    }

    @Transactional(readOnly = true)
    public Page<MovimientoCajaResponse> listarMovimientos(MovimientoCajaFiltro filtro, Pageable pageable) {
        requerirAcceso();
        Long idSesion = filtro == null ? null : filtro.idSesion();
        OffsetDateTime desde = filtro == null ? null : inicioDelDia(filtro.desde());
        OffsetDateTime hasta = filtro == null ? null : inicioDelDiaSiguiente(filtro.hasta());
        TipoMovimientoCaja tipo = filtro == null ? null : filtro.tipo();
        return movimientoCajaRepository.findAll(
                        CajaEspecificaciones.movimientos(idSesion, desde, hasta, tipo), ordenado(pageable, "fecha"))
                .map(this::toMovimiento);
    }

    // ------------------------------------------------------------------ cerrar

    @Transactional
    public CierreCajaResponse cerrar(CierreCajaRequest request) {
        requerirAcceso();
        validador.validar(request);
        BigDecimal contado = monto(request.montoContado());
        String observacion = limpiar(request.observacion());

        SesionCaja sesion = sesionAbiertaBloqueada();
        Cuadre cuadre = cuadre(sesion);
        BigDecimal diferencia = contado.subtract(cuadre.esperado()).setScale(ESCALA_MONTO, REDONDEO);
        if (diferencia.signum() != 0 && observacion == null) {
            String mensaje = "Explique la diferencia de " + diferencia + " entre lo contado y lo esperado";
            throw new ValidacionException(mensaje, List.of(new DetalleError("observacion", mensaje)));
        }

        Usuario usuario = usuarioActual();
        sesion.setMontoEsperado(cuadre.esperado());
        sesion.setMontoContado(contado);
        sesion.setDiferencia(diferencia);
        sesion.setObservacionCierre(observacion);
        sesion.setUsuarioCierre(usuario);
        sesion.setFechaCierre(OffsetDateTime.now());
        sesion.setEstado(EstadoSesionCaja.CERRADA);
        sesionCajaRepository.flush();
        log.info("Caja id={} cerrada: sesión id={} esperado={} contado={} diferencia={}",
                sesion.getCaja().getId(), sesion.getId(), cuadre.esperado(), contado, diferencia);

        return new CierreCajaResponse(
                sesion.getId(),
                sesion.getCaja().getNombre(),
                cuadre.inicial(),
                cuadre.ventasEfectivo(),
                cuadre.ingresos(),
                cuadre.egresos(),
                cuadre.esperado(),
                contado,
                diferencia,
                observacion,
                local(sesion.getFechaApertura()),
                local(sesion.getFechaCierre()),
                nombreUsuario(sesion.getUsuarioApertura()),
                nombreUsuario(usuario),
                cuadre.otros(),
                cuadre.totalOtros());
    }

    @Transactional(readOnly = true)
    public Page<SesionCajaResumenResponse> listarSesiones(SesionCajaFiltro filtro, Pageable pageable) {
        requerirAcceso();
        Long idCaja = filtro == null ? null : filtro.idCaja();
        OffsetDateTime desde = filtro == null ? null : inicioDelDia(filtro.desde());
        OffsetDateTime hasta = filtro == null ? null : inicioDelDiaSiguiente(filtro.hasta());
        EstadoSesionCaja estado = filtro == null ? null : filtro.estado();
        return sesionCajaRepository.findAll(
                        CajaEspecificaciones.sesiones(idCaja, desde, hasta, estado), ordenado(pageable, "fechaApertura"))
                .map(this::toResumen);
    }

    // ------------------------------------------------------------------ gestión de cajas

    /** Todas las cajas por nombre (CAJERO también: la UI la usa para elegir la caja de la PC). */
    @Transactional(readOnly = true)
    public List<CajaResponse> cajas() {
        requerirAcceso();
        Set<Long> abiertas = new HashSet<>(sesionCajaRepository.idsCajaConEstado(EstadoSesionCaja.ABIERTA));
        return cajaRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")).stream()
                .map(c -> new CajaResponse(c.getId(), c.getNombre(), c.getEstado(), abiertas.contains(c.getId())))
                .toList();
    }

    @Transactional
    public CajaResponse crearCaja(CajaRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);
        String nombre = request.nombre().trim();
        if (cajaRepository.existsByNombreIgnoreCase(nombre)) {
            throw duplicada(nombre);
        }
        Caja caja = new Caja();
        caja.setNombre(nombre);
        caja.setEstado(Estado.ACTIVO);
        caja = cajaRepository.save(caja);
        log.info("Caja creada id={} nombre={}", caja.getId(), nombre);
        return new CajaResponse(caja.getId(), caja.getNombre(), caja.getEstado(), false);
    }

    @Transactional
    public CajaResponse renombrarCaja(Long id, CajaRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);
        String nombre = request.nombre().trim();
        Caja caja = buscarCaja(id);
        if (cajaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw duplicada(nombre);
        }
        caja.setNombre(nombre);
        log.info("Caja id={} renombrada a {}", id, nombre);
        return toCaja(caja);
    }

    @Transactional
    public CajaResponse cambiarEstadoCaja(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);
        Caja caja = cajaRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new NoEncontradoException("Caja", id));
        if (request.estado() == Estado.INACTIVO
                && sesionCajaRepository.existsByCajaIdAndEstado(id, EstadoSesionCaja.ABIERTA)) {
            throw new ReglaNegocioException(CAJA_CON_SESION_ABIERTA,
                    "La caja \"" + caja.getNombre() + "\" tiene una sesión abierta; ciérrela antes de desactivarla");
        }
        caja.setEstado(request.estado());
        log.info("Caja id={} pasa a {}", id, request.estado());
        return toCaja(caja);
    }

    // ------------------------------------------------------------------ para ventas

    /**
     * Sesión ABIERTA de la caja de esta PC con su fila bloqueada ({@code PESSIMISTIC_WRITE}) hasta el
     * fin de la transacción de quien llama (la venta): un cierre simultáneo espera y su esperado
     * incluye la venta, o la venta ve la caja cerrada. Sin caja → {@code CAJA_NO_CONFIGURADA};
     * cerrada → {@code CAJA_CERRADA}. No valida roles (lo hace el Service de ventas).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public SesionCaja sesionAbiertaParaVenta() {
        return sesionAbiertaBloqueada();
    }

    // ------------------------------------------------------------------ para reportes

    /**
     * Efectivo esperado de la sesión: el guardado al cerrar o, si sigue ABIERTA, el calculado en
     * vivo (mismo cálculo del cierre). No valida roles (lo hace el Service de reportes).
     */
    @Transactional(readOnly = true)
    public BigDecimal esperadoDe(SesionCaja sesion) {
        if (sesion.getEstado() != EstadoSesionCaja.ABIERTA && sesion.getMontoEsperado() != null) {
            return escala(sesion.getMontoEsperado());
        }
        return cuadre(sesion).esperado();
    }

    // ------------------------------------------------------------------ cálculo

    /** Totales de la sesión. Ventas: solo pagos de ventas CONFIRMADAS (ver PagoRepository). */
    private Cuadre cuadre(SesionCaja sesion) {
        BigDecimal inicial = escala(sesion.getMontoInicial());
        BigDecimal ingresos = escala(movimientoCajaRepository.sumarPorTipo(sesion.getId(), TipoMovimientoCaja.INGRESO));
        BigDecimal egresos = escala(movimientoCajaRepository.sumarPorTipo(sesion.getId(), TipoMovimientoCaja.EGRESO));

        BigDecimal ventasEfectivo = CERO;
        BigDecimal totalOtros = CERO;
        List<TotalMedioPago> otros = new ArrayList<>();
        // Solo ventas CONFIRMADAS (las EN_PROCESO no cobraron nada; V1 no tiene anulación).
        for (TotalMedioPago total : pagoRepository.totalesPorMedio(sesion.getId(), EstadoVenta.CONFIRMADA)) {
            BigDecimal monto = escala(total.total());
            if (total.tipo() == TipoMedioPago.EFECTIVO) {
                ventasEfectivo = ventasEfectivo.add(monto);
            } else {
                otros.add(new TotalMedioPago(total.medio(), total.tipo(), monto, total.cantidad()));
                totalOtros = totalOtros.add(monto);
            }
        }
        BigDecimal esperado = inicial.add(ventasEfectivo).add(ingresos).subtract(egresos).setScale(ESCALA_MONTO, REDONDEO);
        return new Cuadre(inicial, ventasEfectivo, ingresos, egresos, esperado, List.copyOf(otros), totalOtros);
    }

    private record Cuadre(BigDecimal inicial,
                          BigDecimal ventasEfectivo,
                          BigDecimal ingresos,
                          BigDecimal egresos,
                          BigDecimal esperado,
                          List<TotalMedioPago> otros,
                          BigDecimal totalOtros) {
    }

    // ------------------------------------------------------------------ apoyo

    private void requerirAcceso() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.CAJERO);
    }

    private Optional<Caja> cajaConfigurada() {
        return cajaLocal.idCaja().flatMap(cajaRepository::findById);
    }

    private Long idCajaObligatorio() {
        return cajaConfigurada().map(Caja::getId).orElseThrow(() -> new ReglaNegocioException(CAJA_NO_CONFIGURADA,
                "Esta PC aún no tiene una caja asignada; elija qué caja usa"));
    }

    /** Busca la sesión ABIERTA de la caja de esta PC y bloquea su fila; si ya no está abierta → CAJA_CERRADA. */
    private SesionCaja sesionAbiertaBloqueada() {
        Long idCaja = idCajaObligatorio();
        List<Long> ids = sesionCajaRepository.idsPorCajaYEstado(idCaja, EstadoSesionCaja.ABIERTA);
        if (ids.isEmpty()) {
            throw cerrada();
        }
        SesionCaja sesion = sesionCajaRepository.buscarParaActualizar(ids.get(0))
                .orElseThrow(this::cerrada);
        if (sesion.getEstado() != EstadoSesionCaja.ABIERTA) {
            throw cerrada();
        }
        return sesion;
    }

    private ReglaNegocioException cerrada() {
        return new ReglaNegocioException(CAJA_CERRADA, "La caja está cerrada; ábrala para continuar");
    }

    private ConflictoException yaAbierta(Caja caja) {
        return new ConflictoException(CAJA_YA_ABIERTA,
                "La caja \"" + caja.getNombre() + "\" ya tiene una sesión abierta");
    }

    private ConflictoException duplicada(String nombre) {
        return new ConflictoException(CAJA_DUPLICADA, "Ya existe una caja con el nombre \"" + nombre + "\"");
    }

    private void exigirActiva(Caja caja) {
        if (caja.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException(CAJA_INACTIVA, "La caja \"" + caja.getNombre() + "\" está inactiva");
        }
    }

    private Caja buscarCaja(Long id) {
        return cajaRepository.findById(id).orElseThrow(() -> new NoEncontradoException("Caja", id));
    }

    private Usuario usuarioActual() {
        Long idUsuario = sesionUsuario.getUsuario().id();
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new NoEncontradoException("Usuario", idUsuario));
    }

    private static boolean deOtroDia(SesionCaja sesion) {
        ZoneId zona = ZoneId.systemDefault();
        return sesion.getFechaApertura().atZoneSameInstant(zona).toLocalDate().isBefore(LocalDate.now(zona));
    }

    private static BigDecimal monto(BigDecimal valor) {
        return valor.setScale(ESCALA_MONTO, REDONDEO);
    }

    private static BigDecimal escala(BigDecimal valor) {
        return valor == null ? CERO : valor.setScale(ESCALA_MONTO, REDONDEO);
    }

    private static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    /** Sin orden pedido → más recientes primero. */
    private static Pageable ordenado(Pageable pageable, String campoFecha) {
        Pageable base = pageable == null ? PageRequest.of(0, 20) : pageable;
        if (base.getSort().isSorted() || base.isUnpaged()) {
            return base;
        }
        return PageRequest.of(base.getPageNumber(), base.getPageSize(),
                Sort.by(Sort.Order.desc(campoFecha), Sort.Order.desc("id")));
    }

    private static OffsetDateTime inicioDelDia(LocalDate fecha) {
        return fecha == null ? null : fecha.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private static OffsetDateTime inicioDelDiaSiguiente(LocalDate fecha) {
        return fecha == null ? null : fecha.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private static LocalDateTime local(OffsetDateTime fecha) {
        return fecha == null ? null : fecha.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
    }

    private static String nombreUsuario(Usuario usuario) {
        return usuario == null ? null : usuario.getNombres() + " " + usuario.getApellidos();
    }

    private CajaResponse toCaja(Caja caja) {
        return new CajaResponse(caja.getId(), caja.getNombre(), caja.getEstado(),
                sesionCajaRepository.existsByCajaIdAndEstado(caja.getId(), EstadoSesionCaja.ABIERTA));
    }

    private SesionCajaResponse toSesion(SesionCaja s, Cuadre cuadre) {
        Caja caja = s.getCaja();
        return new SesionCajaResponse(
                s.getId(),
                new CajaResponse(caja.getId(), caja.getNombre(), caja.getEstado(), s.getEstado() == EstadoSesionCaja.ABIERTA),
                s.getUsuarioApertura().getId(),
                nombreUsuario(s.getUsuarioApertura()),
                local(s.getFechaApertura()),
                cuadre.inicial(),
                cuadre.ventasEfectivo(),
                cuadre.ingresos(),
                cuadre.egresos(),
                cuadre.esperado(),
                cuadre.otros(),
                cuadre.totalOtros(),
                deOtroDia(s));
    }

    private MovimientoCajaResponse toMovimiento(MovimientoCaja m) {
        return new MovimientoCajaResponse(
                m.getId(),
                m.getSesionCaja().getId(),
                m.getSesionCaja().getCaja().getNombre(),
                m.getTipo(),
                m.getMonto(),
                m.getMotivo(),
                local(m.getFecha()),
                nombreUsuario(m.getUsuario()));
    }

    private SesionCajaResumenResponse toResumen(SesionCaja s) {
        return new SesionCajaResumenResponse(
                s.getId(),
                s.getCaja().getId(),
                s.getCaja().getNombre(),
                s.getEstado(),
                local(s.getFechaApertura()),
                nombreUsuario(s.getUsuarioApertura()),
                s.getMontoInicial(),
                local(s.getFechaCierre()),
                nombreUsuario(s.getUsuarioCierre()),
                s.getMontoEsperado(),
                s.getMontoContado(),
                s.getDiferencia(),
                s.getObservacionCierre());
    }
}
