package com.domina.erp.terceros.service;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import com.domina.erp.terceros.dto.ProveedorFiltro;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.dto.ProveedorResponse;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;
import com.domina.erp.terceros.entity.Proveedor;
import com.domina.erp.terceros.repository.ProveedorEspecificaciones;
import com.domina.erp.terceros.repository.ProveedorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** CU-11. Proveedores: ADMINISTRADOR y COMPRAS (consulta y escritura), doc 7 §27.2. */
@Service
public class ProveedorService {

    public static final String DOCUMENTO_DUPLICADO = "DOCUMENTO_DUPLICADO";

    private static final Logger log = LoggerFactory.getLogger(ProveedorService.class);

    private final ProveedorRepository proveedorRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public ProveedorService(ProveedorRepository proveedorRepository,
                            Validador validador,
                            SesionUsuario sesionUsuario) {
        this.proveedorRepository = proveedorRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public Page<ProveedorResponse> listar(ProveedorFiltro filtro, Pageable pageable) {
        requerirAcceso();
        String patron = filtro == null ? null : DocumentoIdentidad.patron(filtro.buscar());
        Estado estado = filtro == null ? null : filtro.estado();
        return proveedorRepository.findAll(ProveedorEspecificaciones.filtrar(patron, estado), pageable).map(this::toResponse);
    }

    /** Búsqueda ligera para combos: solo ACTIVOS, más recientes primero; límite 1–50 (≤0 → 20). */
    @Transactional(readOnly = true)
    public List<ProveedorResumenResponse> buscarActivos(String texto, int limite) {
        requerirAcceso();
        PageRequest pagina = PageRequest.of(0, DocumentoIdentidad.acotarLimite(limite), Sort.by(Sort.Direction.DESC, "id"));
        return proveedorRepository.findAll(ProveedorEspecificaciones.filtrar(DocumentoIdentidad.patron(texto), Estado.ACTIVO), pagina)
                .map(p -> new ProveedorResumenResponse(p.getId(), p.getNombreRazonSocial(),
                        p.getTipoDocumento(), p.getNumeroDocumento()))
                .getContent();
    }

    @Transactional(readOnly = true)
    public ProveedorResponse obtener(Long id) {
        requerirAcceso();
        return toResponse(buscar(id));
    }

    @Transactional
    public ProveedorResponse crear(ProveedorRequest request) {
        requerirAcceso();
        validador.validar(request);

        Proveedor proveedor = new Proveedor();
        aplicar(proveedor, request, null);
        proveedor.setEstado(Estado.ACTIVO);
        Proveedor guardado = proveedorRepository.save(proveedor);
        log.info("Proveedor creado id={}", guardado.getId());
        return toResponse(guardado);
    }

    @Transactional
    public ProveedorResponse actualizar(Long id, ProveedorRequest request) {
        requerirAcceso();
        validador.validar(request);

        Proveedor proveedor = buscar(id);
        aplicar(proveedor, request, id);
        return toResponse(proveedor);
    }

    @Transactional
    public ProveedorResponse cambiarEstado(Long id, EstadoRequest request) {
        requerirAcceso();
        validador.validar(request);

        Proveedor proveedor = buscar(id);
        proveedor.setEstado(request.estado());
        log.info("Proveedor id={} cambia a estado {}", id, request.estado());
        return toResponse(proveedor);
    }

    private void aplicar(Proveedor proveedor, ProveedorRequest request, Long idActual) {
        DocumentoIdentidad documento = DocumentoIdentidad.normalizar(request.tipoDocumento(), request.numeroDocumento());
        if (documento.numero() != null) {
            boolean existe = idActual == null
                    ? proveedorRepository.existsByNumeroDocumento(documento.numero())
                    : proveedorRepository.existsByNumeroDocumentoAndIdNot(documento.numero(), idActual);
            if (existe) {
                throw new ConflictoException(DOCUMENTO_DUPLICADO,
                        "Ya existe un proveedor con el documento " + documento.numero());
            }
        }
        proveedor.setTipoDocumento(documento.tipo());
        proveedor.setNumeroDocumento(documento.numero());
        proveedor.setNombreRazonSocial(request.nombreRazonSocial().trim());
        proveedor.setTelefono(DocumentoIdentidad.limpiar(request.telefono()));
        proveedor.setCorreo(DocumentoIdentidad.limpiar(request.correo()));
    }

    private void requerirAcceso() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.COMPRAS);
    }

    private Proveedor buscar(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Proveedor", id));
    }

    private ProveedorResponse toResponse(Proveedor p) {
        return new ProveedorResponse(
                p.getId(),
                p.getTipoDocumento(),
                p.getNumeroDocumento(),
                p.getNombreRazonSocial(),
                p.getTelefono(),
                p.getCorreo(),
                p.getEstado());
    }
}
