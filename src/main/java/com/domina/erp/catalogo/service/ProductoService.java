package com.domina.erp.catalogo.service;

import com.domina.erp.catalogo.dto.CategoriaResumenResponse;
import com.domina.erp.catalogo.dto.InsumoResumenResponse;
import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.ProductoFiltro;
import com.domina.erp.catalogo.dto.ProductoResponse;
import com.domina.erp.catalogo.dto.ProductoUpdateRequest;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.dto.VarianteUpdateRequest;
import com.domina.erp.catalogo.entity.CategoriaProducto;
import com.domina.erp.catalogo.entity.Producto;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.catalogo.entity.VarianteProducto;
import com.domina.erp.catalogo.repository.CategoriaRepository;
import com.domina.erp.catalogo.repository.ProductoRepository;
import com.domina.erp.catalogo.repository.RecetaRepository;
import com.domina.erp.catalogo.repository.VarianteProductoRepository;
import com.domina.erp.inventario.entity.Insumo;
import com.domina.erp.inventario.repository.InsumoRepository;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final VarianteProductoRepository varianteRepository;
    private final CategoriaRepository categoriaRepository;
    private final InsumoRepository insumoRepository;
    private final RecetaRepository recetaRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public ProductoService(ProductoRepository productoRepository,
                           VarianteProductoRepository varianteRepository,
                           CategoriaRepository categoriaRepository,
                           InsumoRepository insumoRepository,
                           RecetaRepository recetaRepository,
                           Validador validador,
                           SesionUsuario sesionUsuario) {
        this.productoRepository = productoRepository;
        this.varianteRepository = varianteRepository;
        this.categoriaRepository = categoriaRepository;
        this.insumoRepository = insumoRepository;
        this.recetaRepository = recetaRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public Page<ProductoResponse> listar(ProductoFiltro filtro, Pageable pageable) {
        requerirLectura();
        PaginaProducto datos = normalizar(filtro);
        return productoRepository.buscar(datos.buscar(), datos.estado(),
                datos.idCategoria(), datos.tipoProducto(), pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        requerirLectura();
        return toResponse(buscarProducto(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoCreateRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Producto producto = new Producto();
        producto.setCategoria(buscarCategoriaActiva(request.idCategoria()));
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(request.descripcion());
        producto.setTipoProducto(request.tipoProducto());
        producto.setEstado(Estado.ACTIVO);
        return toResponse(productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoUpdateRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Producto producto = buscarProducto(id);
        producto.setCategoria(buscarCategoriaActiva(request.idCategoria()));
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(request.descripcion());
        return toResponse(producto);
    }

    @Transactional
    public ProductoResponse cambiarEstado(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Producto producto = buscarProducto(id);
        producto.setEstado(request.estado());
        return toResponse(producto);
    }

    @Transactional(readOnly = true)
    public List<VarianteResponse> listarVariantes(Long idProducto) {
        requerirLectura();
        buscarProducto(idProducto);
        return varianteRepository.findByProductoIdOrderByNombreAsc(idProducto)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VarianteResponse obtenerVariante(Long idVariante) {
        requerirLectura();
        return toResponse(buscarVariante(idVariante));
    }

    @Transactional(readOnly = true)
    public List<VarianteResponse> listarVariantesPreparadas() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        return varianteRepository.listarPorTipoProducto(TipoProducto.PREPARADO)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public VarianteResponse crearVariante(Long idProducto, VarianteCreateRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        Producto producto = buscarProducto(idProducto);
        String nombre = request.nombre().trim();
        if (varianteRepository.existsByProductoIdAndNombre(idProducto, nombre)) {
            throw new ConflictoException("Ya existe una variante con ese nombre en el producto");
        }

        VarianteProducto variante = new VarianteProducto();
        variante.setProducto(producto);
        variante.setNombre(nombre);
        variante.setPrecio(request.precio());
        variante.setInsumoReventa(resolverInsumoReventa(producto, request.idInsumoReventa()));
        variante.setEstado(Estado.ACTIVO);
        return toResponse(varianteRepository.save(variante));
    }

    @Transactional
    public VarianteResponse actualizarVariante(Long idVariante, VarianteUpdateRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        VarianteProducto variante = buscarVariante(idVariante);
        Producto producto = variante.getProducto();
        String nombre = request.nombre().trim();
        if (varianteRepository.existsByProductoIdAndNombreAndIdNot(producto.getId(), nombre, idVariante)) {
            throw new ConflictoException("Ya existe una variante con ese nombre en el producto");
        }

        variante.setNombre(nombre);
        variante.setPrecio(request.precio());
        variante.setInsumoReventa(resolverInsumoReventa(producto, request.idInsumoReventa()));
        return toResponse(variante);
    }

    @Transactional
    public VarianteResponse cambiarEstadoVariante(Long idVariante, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        VarianteProducto variante = buscarVariante(idVariante);
        variante.setEstado(request.estado());
        return toResponse(variante);
    }

    private void requerirLectura() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.CAJERO);
    }

    private Producto buscarProducto(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Producto", id));
    }

    private VarianteProducto buscarVariante(Long id) {
        return varianteRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Variante", id));
    }

    private CategoriaProducto buscarCategoriaActiva(Long idCategoria) {
        CategoriaProducto categoria = categoriaRepository.findById(idCategoria)
                .orElseThrow(() -> new NoEncontradoException("Categoría", idCategoria));
        if (categoria.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException("La categoría seleccionada no está activa");
        }
        return categoria;
    }

    private Insumo resolverInsumoReventa(Producto producto, Long idInsumoReventa) {
        if (producto.getTipoProducto() == TipoProducto.PREPARADO) {
            if (idInsumoReventa != null) {
                throw new ValidacionException("Un producto preparado no lleva insumo de reventa");
            }
            return null;
        }
        if (idInsumoReventa == null) {
            throw new ValidacionException("Un producto de reventa requiere un insumo asociado");
        }
        Insumo insumo = insumoRepository.findById(idInsumoReventa)
                .orElseThrow(() -> new NoEncontradoException("Insumo", idInsumoReventa));
        if (insumo.getEstado() != Estado.ACTIVO) {
            throw new ReglaNegocioException("El insumo de reventa no está activo");
        }
        return insumo;
    }

    private ProductoResponse toResponse(Producto producto) {
        CategoriaProducto categoria = producto.getCategoria();
        CategoriaResumenResponse categoriaResumen = categoria == null
                ? null
                : new CategoriaResumenResponse(categoria.getId(), categoria.getNombre());
        return new ProductoResponse(
                producto.getId(),
                categoriaResumen,
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getTipoProducto(),
                producto.getEstado());
    }

    private VarianteResponse toResponse(VarianteProducto variante) {
        Insumo insumo = variante.getInsumoReventa();
        InsumoResumenResponse insumoResumen = insumo == null
                ? null
                : new InsumoResumenResponse(insumo.getId(), insumo.getNombre(), insumo.getUnidadBase().getSimbolo());

        TipoProducto tipo = variante.getProducto().getTipoProducto();
        boolean vendible = tipo == TipoProducto.REVENTA
                ? insumo != null
                : recetaRepository.existsByVarianteId(variante.getId());

        return new VarianteResponse(
                variante.getId(),
                variante.getProducto().getId(),
                variante.getProducto().getNombre(),
                variante.getNombre(),
                variante.getPrecio(),
                insumoResumen,
                tipo,
                vendible,
                variante.getEstado());
    }

    private PaginaProducto normalizar(ProductoFiltro filtro) {
        if (filtro == null) {
            return new PaginaProducto(null, null, null, null);
        }
        String buscar = (filtro.buscar() == null || filtro.buscar().isBlank()) ? null : filtro.buscar().trim();
        return new PaginaProducto(buscar, filtro.estado(), filtro.idCategoria(), filtro.tipoProducto());
    }

    private record PaginaProducto(String buscar, Estado estado, Long idCategoria, TipoProducto tipoProducto) {
    }
}
