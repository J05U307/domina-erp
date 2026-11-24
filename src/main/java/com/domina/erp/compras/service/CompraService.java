package com.domina.erp.compras.service;

import com.domina.erp.compras.dto.CompraFiltro;
import com.domina.erp.compras.dto.CompraRequest;
import com.domina.erp.compras.dto.CompraResponse;
import com.domina.erp.compras.dto.CompraResumenResponse;
import com.domina.erp.compras.dto.DetalleCompraResponse;
import com.domina.erp.compras.dto.LineaCompraRequest;
import com.domina.erp.compras.entity.Compra;
import com.domina.erp.compras.entity.DetalleCompra;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.compras.repository.CompraEspecificaciones;
import com.domina.erp.compras.repository.CompraRepository;
import com.domina.erp.inventario.dto.UnidadMedidaResumenResponse;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.entity.UnidadMedida;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.repository.UnidadMedidaRepository;
import com.domina.erp.inventario.service.InventarioService;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;
import com.domina.erp.terceros.entity.Proveedor;
import com.domina.erp.terceros.repository.ProveedorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * CU-12. Compras: ADMINISTRADOR y COMPRAS (consulta y escritura), doc 7 §27.2.
 *
 * <p>Reglas:
 * <ul>
 *   <li>Totales, factor, cantidad base y subtotal los calcula este Service (nunca la UI):
 *       factor = factorBase(unidad compra) / factorBase(unidad base del insumo) (escala 6);
 *       cantidadBase = cantidadCompra × factorBase(compra) / factorBase(base) (escala 4);
 *       subtotal = cantidadCompra × costoUnitario (escala 2); total = Σ subtotales. HALF_UP.</li>
 *   <li>Unidad de otra magnitud → {@code UNIDAD_INCOMPATIBLE}.</li>
 *   <li>El borrador ({@code EN_PROCESO}) puede guardarse sin líneas; confirmar exige al menos una
 *       ({@code COMPRA_SIN_LINEAS}). El borrador se puede eliminar (borrado físico).</li>
 *   <li>Confirmada: no se edita, no se elimina, no se anula ({@code COMPRA_NO_EDITABLE}). El
 *       comprobante adjunto sí puede asignarse o quitarse en cualquier estado.</li>
 *   <li>Confirmar recalcula las líneas con las unidades vigentes, bloquea la compra y los insumos
 *       (en orden de id, agrupando líneas del mismo insumo), sube stock con un
 *       {@code ENTRADA_COMPRA} por insumo y recalcula el costo promedio ponderado.</li>
 * </ul>
 */
@Service
public class CompraService {

    public static final String UNIDAD_INCOMPATIBLE = "UNIDAD_INCOMPATIBLE";
    public static final String COMPRA_NO_EDITABLE = "COMPRA_NO_EDITABLE";
    public static final String COMPRA_SIN_LINEAS = "COMPRA_SIN_LINEAS";
    public static final String PROVEEDOR_INACTIVO = "PROVEEDOR_INACTIVO";
    public static final String INSUMO_INACTIVO = "INSUMO_INACTIVO";
    public static final String UNIDAD_INACTIVA = "UNIDAD_INACTIVA";

    private static final int ESCALA_CANTIDAD = 4;
    private static final int ESCALA_FACTOR = 6;
    private static final int ESCALA_COSTO_UNITARIO = 4;
    private static final int ESCALA_MONTO = 2;
    private static final int ESCALA_COSTO_BASE = 6;
    private static final RoundingMode REDONDEO = RoundingMode.HALF_UP;

    private static final Logger log = LoggerFactory.getLogger(CompraService.class);

    private final CompraRepository compraRepository;
    private final ProveedorRepository proveedorRepository;
    private final InsumoRepository insumoRepository;
    private final UnidadMedidaRepository unidadMedidaRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioService inventarioService;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public CompraService(CompraRepository compraRepository,
                         ProveedorRepository proveedorRepository,
                         InsumoRepository insumoRepository,
                         UnidadMedidaRepository unidadMedidaRepository,
                         UsuarioRepository usuarioRepository,
                         InventarioService inventarioService,
                         Validador validador,
                         SesionUsuario sesionUsuario) {
        this.compraRepository = compraRepository;
        this.proveedorRepository = proveedorRepository;
        this.insumoRepository = insumoRepository;
        this.unidadMedidaRepository = unidadMedidaRepository;
        this.usuarioRepository = usuarioRepository;
        this.inventarioService = inventarioService;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    // ------------------------------------------------------------------ consultas

    @Transactional(readOnly = true)
    public Page<CompraResumenResponse> listar(CompraFiltro filtro, Pageable pageable) {
        requerirAcceso();
        OffsetDateTime desde = filtro == null ? null : inicioDelDia(filtro.desde());
        OffsetDateTime hasta = filtro == null ? null : inicioDelDiaSiguiente(filtro.hasta());
        Long idProveedor = filtro == null ? null : filtro.idProveedor();
        EstadoCompra estado = filtro == null ? null : filtro.estado();
        String patron = filtro == null ? null : patron(filtro.buscar());
        return compraRepository.findAll(
                        CompraEspecificaciones.filtrar(desde, hasta, idProveedor, estado, patron), pageable)
                .map(this::toResumen);
    }

    @Transactional(readOnly = true)
    public CompraResponse obtener(Long id) {
        requerirAcceso();
        return toResponse(buscar(id));
    }

    /** Para Inicio: cantidad de compras en borrador (EN_PROCESO). */
    @Transactional(readOnly = true)
    public long contarBorradores() {
        requerirAcceso();
        return compraRepository.countByEstado(EstadoCompra.EN_PROCESO);
    }

    // ------------------------------------------------------------------ borrador

    @Transactional
    public CompraResponse crear(CompraRequest request) {
        requerirAcceso();
        validador.validar(request);

        Compra compra = new Compra();
        compra.setUsuario(usuarioActual());
        compra.setEstado(EstadoCompra.EN_PROCESO);
        compra.setFecha(resolverFecha(request.fecha(), null));
        aplicar(compra, request);
        Compra guardada = compraRepository.save(compra);
        log.info("Compra creada id={} lineas={} total={}", guardada.getId(), guardada.getDetalles().size(), guardada.getTotal());
        return toResponse(guardada);
    }

    @Transactional
    public CompraResponse actualizar(Long id, CompraRequest request) {
        requerirAcceso();
        validador.validar(request);

        Compra compra = buscarBloqueada(id);
        exigirEditable(compra);
        compra.setFecha(resolverFecha(request.fecha(), compra.getFecha()));
        aplicar(compra, request);
        log.info("Compra id={} actualizada lineas={} total={}", id, compra.getDetalles().size(), compra.getTotal());
        return toResponse(compra);
    }

    /** Borrado físico del borrador y sus líneas. El archivo adjunto (si hay) lo borra quien llama. */
    @Transactional
    public void eliminar(Long id) {
        requerirAcceso();
        Compra compra = buscarBloqueada(id);
        exigirEditable(compra);
        compraRepository.delete(compra);
        log.info("Compra borrador id={} eliminada", id);
    }

    // ------------------------------------------------------------------ confirmación

    @Transactional
    public CompraResponse confirmar(Long id) {
        requerirAcceso();
        Compra compra = buscarBloqueada(id);
        exigirEditable(compra);
        if (compra.getDetalles().isEmpty()) {
            throw new ReglaNegocioException(COMPRA_SIN_LINEAS, "La compra debe tener al menos una línea para confirmarse");
        }
        exigirProveedorActivo(compra.getProveedor());

        // Agrupa por insumo y ordena por id: bloqueos siempre en el mismo orden (sin deadlocks).
        Map<Long, Acumulado> porInsumo = new TreeMap<>();
        for (DetalleCompra detalle : compra.getDetalles()) {
            porInsumo.computeIfAbsent(detalle.getInsumo().getId(), k -> new Acumulado());
        }
        Map<Long, Insumo> bloqueados = new TreeMap<>();
        for (Long idInsumo : porInsumo.keySet()) {
            Insumo insumo = insumoRepository.buscarParaActualizar(idInsumo)
                    .orElseThrow(() -> new NoEncontradoException("Insumo", idInsumo));
            exigirInsumoActivo(insumo);
            bloqueados.put(idInsumo, insumo);
        }

        // Recalcula cada línea con las unidades vigentes (por si cambió la unidad base del insumo).
        BigDecimal total = BigDecimal.ZERO;
        for (DetalleCompra detalle : compra.getDetalles()) {
            Insumo insumo = bloqueados.get(detalle.getInsumo().getId());
            calcularLinea(detalle, insumo, detalle.getUnidadCompra(), detalle.getCantidadCompra(), detalle.getCostoUnitario());
            total = total.add(detalle.getSubtotal());
            porInsumo.get(insumo.getId()).sumar(detalle);
        }
        compra.setTotal(total.setScale(ESCALA_MONTO, REDONDEO));
        compra.setEstado(EstadoCompra.CONFIRMADA);

        String motivo = motivo(compra);
        for (Map.Entry<Long, Acumulado> entrada : porInsumo.entrySet()) {
            Insumo insumo = bloqueados.get(entrada.getKey());
            Acumulado acumulado = entrada.getValue();
            BigDecimal stockAnterior = insumo.getStockActual();
            BigDecimal promedioAnterior = insumo.getCostoPromedio() == null ? BigDecimal.ZERO : insumo.getCostoPromedio();

            BigDecimal costoBase = acumulado.subtotal.divide(acumulado.cantidadBase, ESCALA_COSTO_BASE, REDONDEO);
            // V4: el movimiento guarda el costo de esta compra por unidad base.
            inventarioService.registrarMovimiento(insumo, TipoMovimiento.ENTRADA_COMPRA,
                    acumulado.cantidadBase, motivo, compra.getId(), null, costoBase);

            insumo.setCostoPromedio(nuevoPromedio(stockAnterior, promedioAnterior, acumulado, costoBase));
            insumo.setUltimoCosto(costoBase);
        }

        log.info("Compra id={} confirmada total={} insumos={}", id, compra.getTotal(), porInsumo.size());
        return toResponse(compra);
    }

    // ------------------------------------------------------------------ comprobante adjunto

    /** Asigna (o reemplaza) el archivo del comprobante. Permitido en cualquier estado. */
    @Transactional
    public CompraResponse asignarComprobante(Long id, String ref, String nombre) {
        requerirAcceso();
        String refLimpia = limpiar(ref);
        if (refLimpia == null) {
            throw new ValidacionException("La referencia del archivo es obligatoria");
        }
        if (refLimpia.length() > 500) {
            throw new ValidacionException("La referencia del archivo no debe superar 500 caracteres");
        }
        String nombreLimpio = limpiar(nombre);
        if (nombreLimpio == null) {
            nombreLimpio = refLimpia;
        }
        if (nombreLimpio.length() > 255) {
            nombreLimpio = nombreLimpio.substring(nombreLimpio.length() - 255);
        }
        Compra compra = buscarBloqueada(id);
        compra.setComprobanteRef(refLimpia);
        compra.setComprobanteNombre(nombreLimpio);
        log.info("Compra id={} comprobante asignado", id);
        return toResponse(compra);
    }

    /** Quita la referencia al archivo (el archivo en el almacén lo borra quien llama). */
    @Transactional
    public CompraResponse quitarComprobante(Long id) {
        requerirAcceso();
        Compra compra = buscarBloqueada(id);
        compra.setComprobanteRef(null);
        compra.setComprobanteNombre(null);
        log.info("Compra id={} comprobante quitado", id);
        return toResponse(compra);
    }

    // ------------------------------------------------------------------ cálculo

    private void aplicar(Compra compra, CompraRequest request) {
        Proveedor proveedor = proveedorRepository.findById(request.idProveedor())
                .orElseThrow(() -> new NoEncontradoException("Proveedor", request.idProveedor()));
        exigirProveedorActivo(proveedor);
        compra.setProveedor(proveedor);

        String numero = limpiar(request.numeroDocumento());
        if (numero != null && request.tipoDocumento() == null) {
            throw new ValidacionException("Indique el tipo de comprobante para el número " + numero);
        }
        compra.setTipoDocumento(request.tipoDocumento());
        compra.setNumeroDocumento(numero == null ? null : numero.toUpperCase(Locale.ROOT));

        compra.getDetalles().clear();
        BigDecimal total = BigDecimal.ZERO;
        List<LineaCompraRequest> lineas = request.lineas() == null ? List.of() : request.lineas();
        for (int i = 0; i < lineas.size(); i++) {
            LineaCompraRequest linea = lineas.get(i);
            Insumo insumo = insumoRepository.findById(linea.idInsumo())
                    .orElseThrow(() -> new NoEncontradoException("Insumo", linea.idInsumo()));
            exigirInsumoActivo(insumo);
            UnidadMedida unidad = unidadMedidaRepository.findById(linea.idUnidadCompra())
                    .orElseThrow(() -> new NoEncontradoException("Unidad de medida", linea.idUnidadCompra()));
            if (unidad.getEstado() != Estado.ACTIVO) {
                throw new ReglaNegocioException(UNIDAD_INACTIVA,
                        "La unidad \"" + unidad.getNombre() + "\" (línea " + (i + 1) + ") no está activa");
            }
            DetalleCompra detalle = new DetalleCompra();
            calcularLinea(detalle, insumo, unidad, linea.cantidadCompra(), linea.costoUnitario());
            compra.agregarDetalle(detalle);
            total = total.add(detalle.getSubtotal());
        }
        compra.setTotal(total.setScale(ESCALA_MONTO, REDONDEO));
    }

    private void calcularLinea(DetalleCompra detalle, Insumo insumo, UnidadMedida unidadCompra,
                               BigDecimal cantidadCompra, BigDecimal costoUnitario) {
        UnidadMedida unidadBase = insumo.getUnidadBase();
        if (unidadCompra.getMagnitud() != unidadBase.getMagnitud()) {
            throw new ReglaNegocioException(UNIDAD_INCOMPATIBLE,
                    "La unidad \"" + unidadCompra.getNombre() + "\" no es compatible con \"" + insumo.getNombre()
                            + "\", que se mide en " + unidadBase.getNombre());
        }
        BigDecimal cantidad = cantidadCompra.setScale(ESCALA_CANTIDAD, REDONDEO);
        BigDecimal costo = costoUnitario.setScale(ESCALA_COSTO_UNITARIO, REDONDEO);
        if (cantidad.signum() <= 0) {
            throw new ValidacionException("La cantidad de \"" + insumo.getNombre() + "\" debe ser mayor que cero");
        }
        if (costo.signum() < 0) {
            throw new ValidacionException("El costo unitario de \"" + insumo.getNombre() + "\" no puede ser negativo");
        }
        BigDecimal factor = unidadCompra.getFactorBase().divide(unidadBase.getFactorBase(), ESCALA_FACTOR, REDONDEO);
        BigDecimal cantidadBase = cantidad.multiply(unidadCompra.getFactorBase())
                .divide(unidadBase.getFactorBase(), ESCALA_CANTIDAD, REDONDEO);
        if (factor.signum() <= 0 || cantidadBase.signum() <= 0) {
            throw new ValidacionException("La cantidad de \"" + insumo.getNombre() + "\" es demasiado pequeña para "
                    + unidadBase.getNombre());
        }
        detalle.setInsumo(insumo);
        detalle.setUnidadCompra(unidadCompra);
        detalle.setCantidadCompra(cantidad);
        detalle.setFactorConversion(factor);
        detalle.setCantidadBase(cantidadBase);
        detalle.setCostoUnitario(costo);
        detalle.setSubtotal(cantidad.multiply(costo).setScale(ESCALA_MONTO, REDONDEO));
    }

    /** (stockAnt·promAnt + Σsubtotal) / (stockAnt + Σcantidad); stockAnt ≤ 0 → costo de esta compra. */
    private BigDecimal nuevoPromedio(BigDecimal stockAnterior, BigDecimal promedioAnterior,
                                     Acumulado acumulado, BigDecimal costoBase) {
        if (stockAnterior == null || stockAnterior.signum() <= 0) {
            return costoBase;
        }
        BigDecimal valorAnterior = stockAnterior.multiply(promedioAnterior);
        BigDecimal valorCompra = acumulado.cantidadBase.multiply(costoBase);
        return valorAnterior.add(valorCompra)
                .divide(stockAnterior.add(acumulado.cantidadBase), ESCALA_COSTO_BASE, REDONDEO);
    }

    private static final class Acumulado {
        private BigDecimal cantidadBase = BigDecimal.ZERO;
        private BigDecimal subtotal = BigDecimal.ZERO;

        private void sumar(DetalleCompra detalle) {
            cantidadBase = cantidadBase.add(detalle.getCantidadBase());
            subtotal = subtotal.add(detalle.getSubtotal());
        }
    }

    // ------------------------------------------------------------------ apoyo

    private void requerirAcceso() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.COMPRAS);
    }

    private Compra buscar(Long id) {
        return compraRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Compra", id));
    }

    private Compra buscarBloqueada(Long id) {
        return compraRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new NoEncontradoException("Compra", id));
    }

    private void exigirEditable(Compra compra) {
        if (compra.getEstado() != EstadoCompra.EN_PROCESO) {
            throw new ReglaNegocioException(COMPRA_NO_EDITABLE,
                    "La compra #" + compra.getId() + " ya está confirmada y no se puede modificar ni eliminar");
        }
    }

    private void exigirProveedorActivo(Proveedor proveedor) {
        if (proveedor.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException(PROVEEDOR_INACTIVO,
                    "El proveedor \"" + proveedor.getNombreRazonSocial() + "\" está inactivo");
        }
    }

    private void exigirInsumoActivo(Insumo insumo) {
        if (insumo.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException(INSUMO_INACTIVO,
                    "El insumo \"" + insumo.getNombre() + "\" está inactivo");
        }
    }

    private Usuario usuarioActual() {
        Long idUsuario = sesionUsuario.getUsuario().id();
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new NoEncontradoException("Usuario", idUsuario));
    }

    /** null → ahora (o conserva la actual al editar si es el mismo día); hoy → ahora; pasado → inicio del día. */
    private OffsetDateTime resolverFecha(LocalDate fecha, OffsetDateTime actual) {
        ZoneId zona = ZoneId.systemDefault();
        if (fecha == null) {
            return actual != null ? actual : OffsetDateTime.now();
        }
        LocalDate hoy = LocalDate.now(zona);
        if (fecha.isAfter(hoy)) {
            throw new ValidacionException("La fecha de la compra no puede ser futura");
        }
        if (actual != null && actual.atZoneSameInstant(zona).toLocalDate().equals(fecha)) {
            return actual;
        }
        return fecha.equals(hoy) ? OffsetDateTime.now() : fecha.atStartOfDay(zona).toOffsetDateTime();
    }

    private String motivo(Compra compra) {
        String texto = "Compra #" + compra.getId() + " - " + compra.getProveedor().getNombreRazonSocial();
        if (compra.getNumeroDocumento() != null) {
            texto += " (" + compra.getNumeroDocumento() + ")";
        }
        return texto.length() > 250 ? texto.substring(0, 250) : texto;
    }

    private static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private static String patron(String buscar) {
        String limpio = limpiar(buscar);
        return limpio == null ? null : "%" + limpio.toLowerCase(Locale.ROOT) + "%";
    }

    private OffsetDateTime inicioDelDia(LocalDate fecha) {
        return fecha == null ? null : fecha.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private OffsetDateTime inicioDelDiaSiguiente(LocalDate fecha) {
        return fecha == null ? null : fecha.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private static String nombreUsuario(Usuario usuario) {
        return usuario == null ? null : usuario.getNombres() + " " + usuario.getApellidos();
    }

    private static UnidadMedidaResumenResponse resumen(UnidadMedida unidad) {
        return new UnidadMedidaResumenResponse(unidad.getId(), unidad.getNombre(), unidad.getSimbolo());
    }

    private CompraResumenResponse toResumen(Compra c) {
        Proveedor p = c.getProveedor();
        return new CompraResumenResponse(
                c.getId(),
                c.getFecha().atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime(),
                p.getId(),
                p.getNombreRazonSocial(),
                c.getTipoDocumento(),
                c.getNumeroDocumento(),
                c.getTotal(),
                c.getEstado(),
                c.getComprobanteRef() != null,
                nombreUsuario(c.getUsuario()));
    }

    private CompraResponse toResponse(Compra c) {
        Proveedor p = c.getProveedor();
        List<DetalleCompraResponse> lineas = c.getDetalles().stream()
                .map(d -> new DetalleCompraResponse(
                        d.getId(),
                        d.getInsumo().getId(),
                        d.getInsumo().getNombre(),
                        resumen(d.getUnidadCompra()),
                        resumen(d.getInsumo().getUnidadBase()),
                        d.getCantidadCompra(),
                        d.getFactorConversion(),
                        d.getCantidadBase(),
                        d.getCostoUnitario(),
                        d.getSubtotal()))
                .toList();
        return new CompraResponse(
                c.getId(),
                c.getFecha().atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime(),
                new ProveedorResumenResponse(p.getId(), p.getNombreRazonSocial(), p.getTipoDocumento(), p.getNumeroDocumento()),
                nombreUsuario(c.getUsuario()),
                c.getTipoDocumento(),
                c.getNumeroDocumento(),
                c.getTotal(),
                c.getEstado(),
                c.getEstado() == EstadoCompra.EN_PROCESO,
                c.getComprobanteRef(),
                c.getComprobanteNombre(),
                lineas);
    }
}
