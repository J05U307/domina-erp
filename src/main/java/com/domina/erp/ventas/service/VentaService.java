package com.domina.erp.ventas.service;

import com.domina.erp.caja.entity.Caja;
import com.domina.erp.caja.entity.EstadoSesionCaja;
import com.domina.erp.caja.entity.SesionCaja;
import com.domina.erp.caja.repository.SesionCajaRepository;
import com.domina.erp.caja.service.CajaLocal;
import com.domina.erp.caja.service.CajaService;
import com.domina.erp.catalogo.dto.CategoriaResumenResponse;
import com.domina.erp.catalogo.entity.DetalleReceta;
import com.domina.erp.catalogo.entity.Producto;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.catalogo.entity.VarianteProducto;
import com.domina.erp.configuracion.entity.MedioPago;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.configuracion.repository.MedioPagoRepository;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.inventario.service.InventarioService;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.seguridad.repository.UsuarioRepository;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.entity.Cliente;
import com.domina.erp.terceros.repository.ClienteRepository;
import com.domina.erp.ventas.config.NegocioProperties;
import com.domina.erp.ventas.config.TicketProperties;
import com.domina.erp.ventas.dto.CajeroResumen;
import com.domina.erp.ventas.dto.ClienteVentaResponse;
import com.domina.erp.ventas.dto.TicketResponse;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.ventas.dto.CotizacionResponse;
import com.domina.erp.ventas.dto.DetalleVentaResponse;
import com.domina.erp.ventas.dto.InsumoDescontadoResponse;
import com.domina.erp.ventas.dto.FaltanteStock;
import com.domina.erp.ventas.dto.LineaCotizadaResponse;
import com.domina.erp.ventas.dto.LineaNoDisponibleResponse;
import com.domina.erp.ventas.dto.LineaVentaRequest;
import com.domina.erp.ventas.dto.PagoRequest;
import com.domina.erp.ventas.dto.PagoResponse;
import com.domina.erp.ventas.dto.ProductoVentaResponse;
import com.domina.erp.ventas.dto.RegistrarVentaRequest;
import com.domina.erp.ventas.dto.ResumenVentasResponse;
import com.domina.erp.ventas.dto.VarianteVentaResponse;
import com.domina.erp.ventas.dto.ResumenHistorialResponse;
import com.domina.erp.ventas.dto.VentaFiltro;
import com.domina.erp.ventas.dto.VentaResponse;
import com.domina.erp.ventas.dto.VentaResumenResponse;
import com.domina.erp.ventas.entity.DetalleVenta;
import com.domina.erp.ventas.entity.EstadoVenta;
import com.domina.erp.ventas.entity.Pago;
import com.domina.erp.ventas.entity.Venta;
import com.domina.erp.ventas.repository.CatalogoVentaRepository;
import com.domina.erp.ventas.repository.PagoRepository;
import com.domina.erp.ventas.repository.TotalesVentas;
import com.domina.erp.ventas.repository.VentaEspecificaciones;
import com.domina.erp.ventas.repository.VentaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * CU-06 / CU-07. Ventas: ADMINISTRADOR y CAJERO (doc 7 §27.2).
 *
 * <p>Opción B (decisión del usuario): el carrito vive en memoria en la PC y la venta se guarda
 * solo al cobrar con {@link #registrar}, que la crea ya CONFIRMADA en una sola transacción
 * (doc 7 §20). No hay ventas EN_PROCESO desde el POS ni anulación en V1.
 *
 * <p>Reglas:
 * <ul>
 *   <li>Precio vigente: el Service siempre toma {@code variante.precio}; la UI nunca envía precios.
 *       Precios con IGV incluido: subtotal = total. Sin descuentos.</li>
 *   <li>Vendible: variante y producto ACTIVOS; PREPARADO con receta ACTIVA y al menos un insumo;
 *       REVENTA con insumo asociado. Si no → {@code VARIANTE_NO_VENDIBLE}.</li>
 *   <li>Cantidades enteras ≥ 1 ({@code VALIDACION}); sin líneas → {@code VENTA_VACIA}.</li>
 *   <li>Consumo: receta × cantidad (PREPARADO) y 1 unidad base del insumo por unidad (REVENTA),
 *       agrupado por insumo. Los insumos se bloquean ({@code PESSIMISTIC_WRITE}) en orden de id,
 *       después de la sesión de caja (siempre el mismo orden: sin deadlocks). Faltante →
 *       {@link StockInsuficienteException} con el detalle de todos los faltantes, sin cambios.</li>
 *   <li>Pagos: medio ACTIVO ({@code MEDIO_PAGO_INACTIVO}); monto &gt; 0; Σ montos = total
 *       ({@code PAGOS_NO_CUADRAN}). Vuelto solo en EFECTIVO: recibido ≥ monto
 *       ({@code MONTO_RECIBIDO_INSUFICIENTE}), vuelto = recibido − monto. Digital/tarjeta: monto
 *       exacto, referencia opcional.</li>
 *   <li>Sale stock con un {@code SALIDA_VENTA} por insumo, motivo "Venta #id". Cualquier fallo →
 *       rollback total.</li>
 *   <li>Montos en escala 2, HALF_UP.</li>
 * </ul>
 */
@Service
public class VentaService {

    public static final String VENTA_VACIA = "VENTA_VACIA";
    public static final String VARIANTE_NO_VENDIBLE = "VARIANTE_NO_VENDIBLE";
    public static final String PAGOS_NO_CUADRAN = "PAGOS_NO_CUADRAN";
    public static final String MEDIO_PAGO_INACTIVO = "MEDIO_PAGO_INACTIVO";
    public static final String MONTO_RECIBIDO_INSUFICIENTE = "MONTO_RECIBIDO_INSUFICIENTE";
    public static final String CLIENTE_INACTIVO = "CLIENTE_INACTIVO";
    public static final String STOCK_INSUFICIENTE = StockInsuficienteException.CODIGO;

    private static final int ESCALA_MONTO = 2;
    private static final int ESCALA_CANTIDAD = 4;
    private static final int LARGO_REFERENCIA = 100;
    private static final RoundingMode REDONDEO = RoundingMode.HALF_UP;
    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(ESCALA_MONTO);

    private static final Logger log = LoggerFactory.getLogger(VentaService.class);

    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;
    private final CatalogoVentaRepository catalogoRepository;
    private final InsumoRepository insumoRepository;
    private final MedioPagoRepository medioPagoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final SesionCajaRepository sesionCajaRepository;
    private final InventarioService inventarioService;
    private final CajaService cajaService;
    private final CajaLocal cajaLocal;
    private final SesionUsuario sesionUsuario;
    private final NegocioProperties negocio;
    private final TicketProperties ticket;

    @PersistenceContext
    private EntityManager entityManager;

    public VentaService(VentaRepository ventaRepository,
                        PagoRepository pagoRepository,
                        CatalogoVentaRepository catalogoRepository,
                        InsumoRepository insumoRepository,
                        MedioPagoRepository medioPagoRepository,
                        ClienteRepository clienteRepository,
                        UsuarioRepository usuarioRepository,
                        SesionCajaRepository sesionCajaRepository,
                        InventarioService inventarioService,
                        CajaService cajaService,
                        CajaLocal cajaLocal,
                        SesionUsuario sesionUsuario,
                        NegocioProperties negocio,
                        TicketProperties ticket) {
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.catalogoRepository = catalogoRepository;
        this.insumoRepository = insumoRepository;
        this.medioPagoRepository = medioPagoRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.sesionCajaRepository = sesionCajaRepository;
        this.inventarioService = inventarioService;
        this.cajaService = cajaService;
        this.cajaLocal = cajaLocal;
        this.sesionUsuario = sesionUsuario;
        this.negocio = negocio;
        this.ticket = ticket;
    }

    // ------------------------------------------------------------------ catálogo del POS

    /** Productos ACTIVOS con sus variantes ACTIVAS y vendibles, por categoría y nombre. */
    @Transactional(readOnly = true)
    public List<ProductoVentaResponse> catalogoVenta() {
        requerirAcceso();
        List<VarianteProducto> variantes = catalogoRepository.variantesActivas(Estado.ACTIVO);
        Set<Long> conReceta = idsConReceta(variantes);

        Map<Long, List<VarianteProducto>> porProducto = new LinkedHashMap<>();
        for (VarianteProducto v : variantes) {
            if (motivoNoVendible(v, conReceta) == null) {
                porProducto.computeIfAbsent(v.getProducto().getId(), k -> new ArrayList<>()).add(v);
            }
        }
        Comparator<String> texto = String.CASE_INSENSITIVE_ORDER;
        return porProducto.values().stream()
                .map(lista -> {
                    Producto p = lista.get(0).getProducto();
                    List<VarianteVentaResponse> opciones = lista.stream()
                            .sorted(Comparator.comparing(VarianteProducto::getNombre, texto))
                            .map(v -> new VarianteVentaResponse(v.getId(), v.getNombre(), monto(v.getPrecio())))
                            .toList();
                    return new ProductoVentaResponse(p.getId(), p.getNombre(),
                            new CategoriaResumenResponse(p.getCategoria().getId(), p.getCategoria().getNombre()),
                            p.getTipoProducto(), opciones);
                })
                .sorted(Comparator.comparing((ProductoVentaResponse r) -> r.categoria().nombre(), texto)
                        .thenComparing(ProductoVentaResponse::producto, texto))
                .toList();
    }

    /** Precios vigentes del carrito y líneas que ya no se pueden vender. No guarda nada. */
    @Transactional(readOnly = true)
    public CotizacionResponse cotizar(List<LineaVentaRequest> lineas) {
        requerirAcceso();
        List<LineaVentaRequest> entrada = lineas == null ? List.of() : lineas;
        validarLineas(entrada);

        Map<Long, VarianteProducto> variantes = cargarVariantes(entrada);
        Set<Long> conReceta = idsConReceta(variantes.values());
        List<LineaCotizadaResponse> cotizadas = new ArrayList<>();
        List<LineaNoDisponibleResponse> noDisponibles = new ArrayList<>();
        BigDecimal total = CERO;
        for (LineaVentaRequest linea : entrada) {
            VarianteProducto v = variantes.get(linea.idVariante());
            if (v == null) {
                noDisponibles.add(new LineaNoDisponibleResponse(linea.idVariante(), null, "La variante no existe"));
                continue;
            }
            String motivo = motivoNoVendible(v, conReceta);
            if (motivo != null) {
                noDisponibles.add(new LineaNoDisponibleResponse(v.getId(), descripcion(v), motivo));
                continue;
            }
            BigDecimal precio = monto(v.getPrecio());
            BigDecimal subtotal = precio.multiply(linea.cantidad()).setScale(ESCALA_MONTO, REDONDEO);
            cotizadas.add(new LineaCotizadaResponse(v.getId(), v.getProducto().getNombre(), v.getNombre(),
                    linea.cantidad().intValueExact(), precio, subtotal));
            total = total.add(subtotal);
        }
        return new CotizacionResponse(List.copyOf(cotizadas), total, List.copyOf(noDisponibles));
    }

    // ------------------------------------------------------------------ registrar (cobro)

    /** Crea la venta ya CONFIRMADA con sus pagos y descuenta stock, todo en una transacción (doc 7 §20). */
    @Transactional
    public VentaResponse registrar(RegistrarVentaRequest request) {
        requerirAcceso();
        if (request == null) {
            throw new ValidacionException("Los datos de la venta son obligatorios");
        }
        List<LineaVentaRequest> lineas = request.detalles() == null ? List.of() : request.detalles();
        validarLineas(lineas);
        if (lineas.isEmpty()) {
            throw new ReglaNegocioException(VENTA_VACIA, "Agregue al menos un producto a la venta");
        }
        List<PagoRequest> pagos = request.pagos() == null ? List.of() : request.pagos();
        validarPagos(pagos);
        Cliente cliente = resolverCliente(request.idCliente());

        // 1. Sesión de caja ABIERTA de esta PC (bloqueada hasta el commit).
        SesionCaja sesion = cajaService.sesionAbiertaParaVenta();

        // 2. Variantes activas y vendibles con su precio vigente.
        Map<Long, VarianteProducto> variantes = cargarVariantes(lineas);
        Set<Long> conReceta = idsConReceta(variantes.values());
        List<DetalleError> noVendibles = new ArrayList<>();
        for (LineaVentaRequest linea : lineas) {
            VarianteProducto v = variantes.get(linea.idVariante());
            if (v == null) {
                throw new NoEncontradoException("Variante", linea.idVariante());
            }
            String motivo = motivoNoVendible(v, conReceta);
            if (motivo != null) {
                noVendibles.add(new DetalleError(descripcion(v), motivo));
            }
        }
        if (!noVendibles.isEmpty()) {
            throw new ReglaNegocioException(VARIANTE_NO_VENDIBLE, noVendibles.size() == 1
                    ? "\"" + noVendibles.get(0).campo() + "\" ya no se puede vender: " + noVendibles.get(0).mensaje()
                    : "Hay productos que ya no se pueden vender", noVendibles);
        }

        // 3. Consumo por insumo (recetas + reventa), agrupado y ordenado por id.
        Map<Long, BigDecimal> consumo = consumoPorInsumo(lineas, variantes);

        // 4. Bloqueo de insumos en orden de id y validación de stock (todos los faltantes juntos).
        Map<Long, Insumo> bloqueados = new TreeMap<>();
        List<FaltanteStock> faltantes = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entrada : consumo.entrySet()) {
            Long idInsumo = entrada.getKey();
            Insumo insumo = insumoRepository.buscarParaActualizar(idInsumo)
                    .orElseThrow(() -> new NoEncontradoException("Insumo", idInsumo));
            bloqueados.put(idInsumo, insumo);
            BigDecimal disponible = insumo.getStockActual() == null ? BigDecimal.ZERO : insumo.getStockActual();
            if (disponible.compareTo(entrada.getValue()) < 0) {
                faltantes.add(new FaltanteStock(insumo.getId(), insumo.getNombre(),
                        cantidadLegible(entrada.getValue()), cantidadLegible(disponible),
                        insumo.getUnidadBase().getSimbolo()));
            }
        }
        if (!faltantes.isEmpty()) {
            log.info("Venta rechazada por stock insuficiente: {}", faltantes);
            throw new StockInsuficienteException(faltantes);
        }

        // 5. Venta y líneas con el precio vigente.
        OffsetDateTime ahora = OffsetDateTime.now();
        Venta venta = new Venta();
        venta.setUsuario(usuarioActual());
        venta.setCliente(cliente);
        venta.setSesionCaja(sesion);
        venta.setFecha(ahora);
        venta.setEstado(EstadoVenta.EN_PROCESO);
        BigDecimal total = CERO;
        for (LineaVentaRequest linea : lineas) {
            VarianteProducto v = variantes.get(linea.idVariante());
            DetalleVenta detalle = new DetalleVenta();
            detalle.setVariante(v);
            detalle.setCantidad(linea.cantidad().setScale(3, REDONDEO));
            detalle.setPrecioUnitario(monto(v.getPrecio()));
            detalle.setSubtotal(detalle.getPrecioUnitario().multiply(linea.cantidad()).setScale(ESCALA_MONTO, REDONDEO));
            venta.agregarDetalle(detalle);
            total = total.add(detalle.getSubtotal());
        }
        venta.setSubtotal(total);
        venta.setTotal(total);

        // 6. Medios de pago, Σ pagos = total, vuelto y registro de pagos.
        registrarPagos(venta, pagos, ahora);

        venta = ventaRepository.saveAndFlush(venta);

        // 7. Descuento de stock (SALIDA_VENTA por insumo) y confirmación.
        String motivo = "Venta #" + venta.getId();
        for (Map.Entry<Long, BigDecimal> entrada : consumo.entrySet()) {
            inventarioService.registrarMovimiento(bloqueados.get(entrada.getKey()), TipoMovimiento.SALIDA_VENTA,
                    entrada.getValue(), motivo, null, venta.getId());
        }
        venta.setEstado(EstadoVenta.CONFIRMADA);
        ventaRepository.flush();

        log.info("Venta id={} confirmada: total={} líneas={} pagos={} sesión={} insumos={}", venta.getId(), total,
                venta.getDetalles().size(), venta.getPagos().size(), sesion.getId(), consumo.size());
        return toResponse(venta);
    }

    // ------------------------------------------------------------------ consultas

    @Transactional(readOnly = true)
    public Page<VentaResumenResponse> listar(VentaFiltro filtro, Pageable pageable) {
        requerirAcceso();
        Page<Venta> pagina = ventaRepository.findAll(especificacion(filtro), ordenado(pageable));

        Map<Long, List<String>> medios = new HashMap<>();
        List<Long> ids = pagina.getContent().stream().map(Venta::getId).toList();
        if (!ids.isEmpty()) {
            for (Pago p : pagoRepository.buscarPorVentas(ids)) {
                List<String> lista = medios.computeIfAbsent(p.getVenta().getId(), k -> new ArrayList<>());
                if (!lista.contains(p.getMedioPago().getNombre())) {
                    lista.add(p.getMedioPago().getNombre());
                }
            }
        }
        return pagina.map(v -> new VentaResumenResponse(
                v.getId(),
                local(v.getFecha()),
                v.getEstado(),
                v.getCliente() == null ? null : v.getCliente().nombreMostrado(),
                nombreUsuario(v.getUsuario()),
                v.getSesionCaja().getCaja().getNombre(),
                v.getSesionCaja().getId(),
                v.getTotal(),
                String.join(" + ", medios.getOrDefault(v.getId(), List.of()))));
    }

    /**
     * Cantidad y suma del total de las ventas que muestra el historial con este filtro (mismo
     * criterio que {@link #listar}: el CAJERO solo las suyas; si el filtro no trae estado se
     * cuentan todas las que lista). Total escala 2, 0.00 si no hay.
     */
    @Transactional(readOnly = true)
    public ResumenHistorialResponse totalesHistorial(VentaFiltro filtro) {
        requerirAcceso();
        Specification<Venta> spec = especificacion(filtro);
        long cantidad = ventaRepository.count(spec);
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<BigDecimal> consulta = cb.createQuery(BigDecimal.class);
        Root<Venta> raiz = consulta.from(Venta.class);
        consulta.select(cb.sum(raiz.<BigDecimal>get("total"))).where(spec.toPredicate(raiz, consulta, cb));
        BigDecimal total = entityManager.createQuery(consulta).getSingleResult();
        return new ResumenHistorialResponse(cantidad, monto(total));
    }

    /** Filtro del historial. El CAJERO solo ve sus ventas: se ignora el idUsuario que mande la UI. */
    private Specification<Venta> especificacion(VentaFiltro filtro) {
        OffsetDateTime desde = filtro == null ? null : inicioDelDia(filtro.desde());
        OffsetDateTime hasta = filtro == null ? null : inicioDelDiaSiguiente(filtro.hasta());
        Long idUsuario = esAdministrador() ? (filtro == null ? null : filtro.idUsuario())
                : sesionUsuario.getUsuario().id();
        return VentaEspecificaciones.filtrar(desde, hasta,
                filtro == null ? null : filtro.idCliente(),
                idUsuario,
                filtro == null ? null : filtro.estado(),
                filtro == null ? null : filtro.idSesionCaja(),
                filtro == null ? null : filtro.idCaja(),
                filtro == null ? null : filtro.idMedioPago(),
                filtro == null ? null : filtro.numero());
    }

    @Transactional(readOnly = true)
    public VentaResponse obtener(Long id) {
        requerirAcceso();
        return toResponse(buscarPropia(id));
    }

    /**
     * Insumos que descontó la venta (movimientos {@code SALIDA_VENTA} con su id), agrupados por
     * insumo, en unidad base. Mismos permisos que {@link #obtener}: el CAJERO solo los de sus
     * ventas ({@code SIN_PERMISO} si es ajena); venta inexistente → {@code NO_ENCONTRADO}.
     */
    @Transactional(readOnly = true)
    public List<InsumoDescontadoResponse> insumosDescontados(Long idVenta) {
        requerirAcceso();
        Venta v = buscarPropia(idVenta);
        return ventaRepository.insumosDescontados(v.getId(), TipoMovimiento.SALIDA_VENTA);
    }

    /** Ticket de una venta CONFIRMADA. CAJERO: solo de sus ventas ({@code SIN_PERMISO} si es ajena). */
    @Transactional(readOnly = true)
    public TicketResponse obtenerTicket(Long idVenta) {
        requerirAcceso();
        Venta v = buscarPropia(idVenta);
        if (v.getEstado() != EstadoVenta.CONFIRMADA) {
            throw new ReglaNegocioException("VENTA_NO_CONFIRMADA", "Solo las ventas confirmadas tienen ticket");
        }
        Cliente c = v.getCliente();
        BigDecimal vueltoTotal = CERO;
        List<TicketResponse.Pago> pagos = new ArrayList<>();
        for (Pago p : v.getPagos()) {
            MedioPago m = p.getMedioPago();
            pagos.add(new TicketResponse.Pago(m.getNombre(), m.getTipo(), p.getMonto(), p.getMontoRecibido(),
                    p.getVuelto(), p.getReferencia()));
            if (p.getVuelto() != null) {
                vueltoTotal = vueltoTotal.add(p.getVuelto());
            }
        }
        List<TicketResponse.Linea> lineas = v.getDetalles().stream()
                .map(d -> new TicketResponse.Linea(descripcion(d.getVariante()), d.getCantidad().intValue(),
                        d.getPrecioUnitario(), d.getSubtotal()))
                .toList();
        log.debug("Ticket de la venta {} generado para {}", v.getId(), sesionUsuario.getUsuario().username());
        return new TicketResponse(
                new TicketResponse.Negocio(negocio.nombre(), negocio.ruc(), negocio.direccion(),
                        negocio.telefono(), negocio.mensajePie()),
                ticket.anchoMm(),
                String.format("%06d", v.getId()),
                v.getId(),
                local(v.getFecha()),
                v.getSesionCaja().getCaja().getNombre(),
                nombreUsuario(v.getUsuario()),
                c == null ? null : new TicketResponse.Cliente(c.nombreMostrado(), c.getTipoDocumento(),
                        c.getNumeroDocumento()),
                lineas,
                v.getTotal(),
                List.copyOf(pagos),
                vueltoTotal.setScale(ESCALA_MONTO, REDONDEO),
                List.of("Precios incluyen IGV", "No válido como comprobante de pago"));
    }

    /** Usuarios que han registrado ventas (combo de cajeros del historial). Solo ADMINISTRADOR. */
    @Transactional(readOnly = true)
    public List<CajeroResumen> cajerosConVentas() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        return ventaRepository.usuariosConVentas().stream()
                .map(u -> new CajeroResumen(u.getId(), nombreUsuario(u)))
                .toList();
    }

    private Venta buscarPropia(Long id) {
        Venta v = ventaRepository.buscarConRelaciones(id)
                .orElseThrow(() -> new NoEncontradoException("Venta", id));
        if (!esAdministrador() && !v.getUsuario().getId().equals(sesionUsuario.getUsuario().id())) {
            throw NoAutorizadoException.sinPermiso(Roles.ADMINISTRADOR);
        }
        return v;
    }

    /** Para Inicio: ventas CONFIRMADAS de hoy. CAJERO: solo las suyas; ADMINISTRADOR: todas. */
    @Transactional(readOnly = true)
    public ResumenVentasResponse resumenHoy() {
        requerirAcceso();
        ZoneId zona = ZoneId.systemDefault();
        LocalDate hoy = LocalDate.now(zona);
        OffsetDateTime desde = inicioDelDia(hoy);
        OffsetDateTime hasta = inicioDelDiaSiguiente(hoy);
        TotalesVentas totales = esAdministrador()
                ? ventaRepository.totales(EstadoVenta.CONFIRMADA, desde, hasta)
                : ventaRepository.totalesDeUsuario(EstadoVenta.CONFIRMADA, desde, hasta, sesionUsuario.getUsuario().id());
        return resumen(totales);
    }

    /** Ventas CONFIRMADAS de la sesión abierta de la caja de esta PC; vacío si está cerrada o sin configurar. */
    @Transactional(readOnly = true)
    public Optional<ResumenVentasResponse> resumenSesionActual() {
        requerirAcceso();
        return cajaLocal.idCaja()
                .flatMap(idCaja -> sesionCajaRepository.buscarPorCajaYEstado(idCaja, EstadoSesionCaja.ABIERTA))
                .map(s -> resumen(ventaRepository.totalesDeSesion(EstadoVenta.CONFIRMADA, s.getId())));
    }

    // ------------------------------------------------------------------ validación

    private void validarLineas(List<LineaVentaRequest> lineas) {
        List<DetalleError> errores = new ArrayList<>();
        for (int i = 0; i < lineas.size(); i++) {
            LineaVentaRequest linea = lineas.get(i);
            String campo = "detalles[" + i + "]";
            if (linea == null || linea.idVariante() == null) {
                errores.add(new DetalleError(campo + ".idVariante", "Seleccione el producto de la línea " + (i + 1)));
                continue;
            }
            BigDecimal cantidad = linea.cantidad();
            if (cantidad == null || cantidad.signum() <= 0) {
                errores.add(new DetalleError(campo + ".cantidad", "La cantidad de la línea " + (i + 1) + " debe ser mayor que cero"));
            } else if (!esEntero(cantidad)) {
                errores.add(new DetalleError(campo + ".cantidad", "La cantidad de la línea " + (i + 1) + " debe ser un número entero"));
            } else if (cantidad.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
                errores.add(new DetalleError(campo + ".cantidad", "La cantidad de la línea " + (i + 1) + " es demasiado grande"));
            }
        }
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores.size() == 1 ? errores.get(0).mensaje() : "Revise las cantidades de la venta",
                    errores);
        }
    }

    private void validarPagos(List<PagoRequest> pagos) {
        List<DetalleError> errores = new ArrayList<>();
        for (int i = 0; i < pagos.size(); i++) {
            PagoRequest pago = pagos.get(i);
            String campo = "pagos[" + i + "]";
            if (pago == null || pago.idMedioPago() == null) {
                errores.add(new DetalleError(campo + ".idMedioPago", "Seleccione el medio del pago " + (i + 1)));
                continue;
            }
            if (pago.monto() == null || monto(pago.monto()).signum() <= 0) {
                errores.add(new DetalleError(campo + ".monto", "El monto del pago " + (i + 1) + " debe ser mayor que cero"));
            }
            String referencia = limpiar(pago.referencia());
            if (referencia != null && referencia.length() > LARGO_REFERENCIA) {
                errores.add(new DetalleError(campo + ".referencia",
                        "La referencia del pago " + (i + 1) + " no debe superar " + LARGO_REFERENCIA + " caracteres"));
            }
        }
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores.size() == 1 ? errores.get(0).mensaje() : "Revise los pagos", errores);
        }
    }

    private Cliente resolverCliente(Long idCliente) {
        if (idCliente == null) {
            return null;
        }
        Cliente cliente = clienteRepository.findById(idCliente)
                .orElseThrow(() -> new NoEncontradoException("Cliente", idCliente));
        if (cliente.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException(CLIENTE_INACTIVO, "El cliente \"" + cliente.nombreMostrado() + "\" está inactivo");
        }
        return cliente;
    }

    /** Medios activos, Σ montos = total y vuelto (solo efectivo). Agrega los pagos a la venta. */
    private void registrarPagos(Venta venta, List<PagoRequest> pagos, OffsetDateTime ahora) {
        Map<Long, MedioPago> medios = new HashMap<>();
        for (MedioPago m : medioPagoRepository.findAllById(
                pagos.stream().map(PagoRequest::idMedioPago).collect(Collectors.toSet()))) {
            medios.put(m.getId(), m);
        }
        BigDecimal suma = CERO;
        for (PagoRequest request : pagos) {
            MedioPago medio = medios.get(request.idMedioPago());
            if (medio == null) {
                throw new NoEncontradoException("Medio de pago", request.idMedioPago());
            }
            if (medio.getEstado() != Estado.ACTIVO) {
                throw new ReglaNegocioException(MEDIO_PAGO_INACTIVO, "El medio de pago \"" + medio.getNombre() + "\" está inactivo");
            }
            Pago pago = new Pago();
            pago.setMedioPago(medio);
            pago.setMonto(monto(request.monto()));
            pago.setReferencia(limpiar(request.referencia()));
            pago.setFecha(ahora);
            if (medio.getTipo() == TipoMedioPago.EFECTIVO) {
                BigDecimal recibido = request.montoRecibido() == null ? pago.getMonto() : monto(request.montoRecibido());
                if (recibido.compareTo(pago.getMonto()) < 0) {
                    throw new ReglaNegocioException(MONTO_RECIBIDO_INSUFICIENTE, "El efectivo recibido (" + recibido
                            + ") es menor que el monto a cobrar en efectivo (" + pago.getMonto() + ")");
                }
                pago.setMontoRecibido(recibido);
                pago.setVuelto(recibido.subtract(pago.getMonto()).setScale(ESCALA_MONTO, REDONDEO));
            }
            venta.agregarPago(pago);
            suma = suma.add(pago.getMonto());
        }
        if (suma.compareTo(venta.getTotal()) != 0) {
            BigDecimal diferencia = venta.getTotal().subtract(suma);
            String mensaje = diferencia.signum() > 0
                    ? "Faltan " + diferencia + " por cobrar: los pagos suman " + suma + " y el total es " + venta.getTotal()
                    : "Los pagos (" + suma + ") superan el total (" + venta.getTotal() + ") en " + diferencia.negate()
                      + "; registre el vuelto con el efectivo recibido";
            throw new ReglaNegocioException(PAGOS_NO_CUADRAN, mensaje);
        }
    }

    // ------------------------------------------------------------------ catálogo y consumo

    private Map<Long, VarianteProducto> cargarVariantes(List<LineaVentaRequest> lineas) {
        Set<Long> ids = lineas.stream().map(LineaVentaRequest::idVariante).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, VarianteProducto> variantes = new HashMap<>();
        if (!ids.isEmpty()) {
            catalogoRepository.variantesPorId(ids).forEach(v -> variantes.put(v.getId(), v));
        }
        return variantes;
    }

    private Set<Long> idsConReceta(Collection<VarianteProducto> variantes) {
        List<Long> preparadas = variantes.stream()
                .filter(v -> v.getProducto().getTipoProducto() == TipoProducto.PREPARADO)
                .map(VarianteProducto::getId)
                .toList();
        return preparadas.isEmpty() ? Set.of() : new HashSet<>(catalogoRepository.variantesConReceta(preparadas, Estado.ACTIVO));
    }

    /** null si la variante se puede vender; si no, el motivo legible. */
    private static String motivoNoVendible(VarianteProducto v, Set<Long> conReceta) {
        if (v.getProducto().getEstado() != Estado.ACTIVO) {
            return "El producto está inactivo";
        }
        if (v.getEstado() != Estado.ACTIVO) {
            return "La variante está inactiva";
        }
        if (v.getProducto().getTipoProducto() == TipoProducto.REVENTA) {
            return v.getInsumoReventa() == null ? "No tiene un insumo de reventa asociado" : null;
        }
        return conReceta.contains(v.getId()) ? null : "No tiene una receta activa";
    }

    /** Consumo total por insumo en unidad base (TreeMap: orden de id para bloquear). */
    private Map<Long, BigDecimal> consumoPorInsumo(List<LineaVentaRequest> lineas, Map<Long, VarianteProducto> variantes) {
        Map<Long, List<DetalleReceta>> recetas = new HashMap<>();
        List<Long> preparadas = variantes.values().stream()
                .filter(v -> v.getProducto().getTipoProducto() == TipoProducto.PREPARADO)
                .map(VarianteProducto::getId)
                .toList();
        if (!preparadas.isEmpty()) {
            for (DetalleReceta d : catalogoRepository.detallesReceta(preparadas, Estado.ACTIVO)) {
                recetas.computeIfAbsent(d.getReceta().getVariante().getId(), k -> new ArrayList<>()).add(d);
            }
        }
        Map<Long, BigDecimal> consumo = new TreeMap<>();
        for (LineaVentaRequest linea : lineas) {
            VarianteProducto v = variantes.get(linea.idVariante());
            if (v.getProducto().getTipoProducto() == TipoProducto.REVENTA) {
                consumo.merge(v.getInsumoReventa().getId(), linea.cantidad(), BigDecimal::add);
            } else {
                for (DetalleReceta d : recetas.getOrDefault(v.getId(), List.of())) {
                    consumo.merge(d.getInsumo().getId(), d.getCantidad().multiply(linea.cantidad()), BigDecimal::add);
                }
            }
        }
        consumo.replaceAll((id, cantidad) -> cantidad.setScale(ESCALA_CANTIDAD, REDONDEO));
        return consumo;
    }

    // ------------------------------------------------------------------ apoyo

    private void requerirAcceso() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.CAJERO);
    }

    private boolean esAdministrador() {
        return Roles.ADMINISTRADOR.equals(sesionUsuario.getUsuario().rol());
    }

    private Usuario usuarioActual() {
        Long idUsuario = sesionUsuario.getUsuario().id();
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new NoEncontradoException("Usuario", idUsuario));
    }

    private static boolean esEntero(BigDecimal valor) {
        return valor.signum() == 0 || valor.stripTrailingZeros().scale() <= 0;
    }

    /** 600.0000 → 600; 12.5000 → 12.5 (sin notación científica). */
    private static BigDecimal cantidadLegible(BigDecimal valor) {
        BigDecimal limpio = valor.stripTrailingZeros();
        return limpio.scale() < 0 ? limpio.setScale(0) : limpio;
    }

    private static BigDecimal monto(BigDecimal valor) {
        return valor == null ? CERO : valor.setScale(ESCALA_MONTO, REDONDEO);
    }

    private static ResumenVentasResponse resumen(TotalesVentas totales) {
        long cantidad = totales == null || totales.cantidad() == null ? 0 : totales.cantidad();
        return new ResumenVentasResponse(cantidad, monto(totales == null ? null : totales.total()));
    }

    private static String descripcion(VarianteProducto v) {
        return v.getProducto().getNombre() + " - " + v.getNombre();
    }

    private static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    /** Sin orden pedido → más recientes primero. */
    private static Pageable ordenado(Pageable pageable) {
        Pageable base = pageable == null ? PageRequest.of(0, 20) : pageable;
        if (base.getSort().isSorted() || base.isUnpaged()) {
            return base;
        }
        return PageRequest.of(base.getPageNumber(), base.getPageSize(),
                Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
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

    private VentaResponse toResponse(Venta v) {
        SesionCaja sesion = v.getSesionCaja();
        Caja caja = sesion.getCaja();
        Cliente c = v.getCliente();
        List<DetalleVentaResponse> detalles = v.getDetalles().stream()
                .map(d -> new DetalleVentaResponse(
                        d.getId(),
                        d.getVariante().getId(),
                        d.getVariante().getProducto().getNombre(),
                        d.getVariante().getNombre(),
                        d.getCantidad().intValue(),
                        d.getPrecioUnitario(),
                        d.getSubtotal(),
                        d.getVariante().getProducto().getCategoria().getNombre()))
                .toList();
        BigDecimal vuelto = CERO;
        List<PagoResponse> pagos = new ArrayList<>();
        for (Pago p : v.getPagos()) {
            MedioPago m = p.getMedioPago();
            pagos.add(new PagoResponse(p.getId(), m.getId(), m.getNombre(), m.getTipo(), p.getMonto(),
                    p.getMontoRecibido(), p.getVuelto(), p.getReferencia()));
            if (p.getVuelto() != null) {
                vuelto = vuelto.add(p.getVuelto());
            }
        }
        return new VentaResponse(
                v.getId(),
                local(v.getFecha()),
                v.getEstado(),
                c == null ? null : new ClienteVentaResponse(c.getId(), c.nombreMostrado(), c.getNumeroDocumento(),
                        c.getNumeroDocumento() == null || c.getNumeroDocumento().isBlank() ? null : c.getTipoDocumento()),
                v.getUsuario().getId(),
                nombreUsuario(v.getUsuario()),
                caja.getId(),
                caja.getNombre(),
                sesion.getId(),
                detalles,
                List.copyOf(pagos),
                v.getSubtotal(),
                v.getTotal(),
                vuelto.setScale(ESCALA_MONTO, REDONDEO),
                local(sesion.getFechaApertura()));
    }
}
