package com.domina.erp.terceros.service;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.dto.ClienteFiltro;
import com.domina.erp.terceros.dto.ClienteResponse;
import com.domina.erp.terceros.dto.ClienteResumenResponse;
import com.domina.erp.terceros.dto.ClienteUpdateRequest;
import com.domina.erp.terceros.entity.Cliente;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.terceros.repository.ClienteEspecificaciones;
import com.domina.erp.terceros.repository.ClienteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** CU-16. Clientes: ADMINISTRADOR y CAJERO (consulta y escritura), doc 7 §27.2. */
@Service
public class ClienteService {

    public static final String DOCUMENTO_DUPLICADO = "DOCUMENTO_DUPLICADO";

    private static final Logger log = LoggerFactory.getLogger(ClienteService.class);

    private final ClienteRepository clienteRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public ClienteService(ClienteRepository clienteRepository,
                          Validador validador,
                          SesionUsuario sesionUsuario) {
        this.clienteRepository = clienteRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public Page<ClienteResponse> listar(ClienteFiltro filtro, Pageable pageable) {
        requerirAcceso();
        String patron = filtro == null ? null : DocumentoIdentidad.patron(filtro.buscar());
        Estado estado = filtro == null ? null : filtro.estado();
        TipoCliente tipo = filtro == null ? null : filtro.tipo();
        return clienteRepository.findAll(ClienteEspecificaciones.filtrar(patron, estado, tipo), pageable).map(this::toResponse);
    }

    /** Búsqueda ligera para combos: solo ACTIVOS, más recientes primero; límite 1–50 (≤0 → 20). */
    @Transactional(readOnly = true)
    public List<ClienteResumenResponse> buscarActivos(String texto, int limite) {
        requerirAcceso();
        PageRequest pagina = PageRequest.of(0, DocumentoIdentidad.acotarLimite(limite), Sort.by(Sort.Direction.DESC, "id"));
        return clienteRepository.findAll(ClienteEspecificaciones.filtrar(DocumentoIdentidad.patron(texto), Estado.ACTIVO, null), pagina)
                .map(c -> new ClienteResumenResponse(c.getId(), c.getTipoCliente(), c.nombreMostrado(),
                        c.getTipoDocumento(), c.getNumeroDocumento()))
                .getContent();
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        requerirAcceso();
        return toResponse(buscar(id));
    }

    @Transactional
    public ClienteResponse crear(ClienteCreateRequest request) {
        requerirAcceso();
        validador.validar(request);

        Cliente cliente = new Cliente();
        aplicar(cliente, request.tipoCliente(), request.tipoDocumento(), request.numeroDocumento(),
                request.nombres(), request.apellidos(), request.razonSocial(),
                request.telefono(), request.correo(), null);
        cliente.setEstado(Estado.ACTIVO);
        Cliente guardado = clienteRepository.save(cliente);
        log.info("Cliente creado id={} tipo={}", guardado.getId(), guardado.getTipoCliente());
        return toResponse(guardado);
    }

    @Transactional
    public ClienteResponse actualizar(Long id, ClienteUpdateRequest request) {
        requerirAcceso();
        validador.validar(request);

        Cliente cliente = buscar(id);
        aplicar(cliente, request.tipoCliente(), request.tipoDocumento(), request.numeroDocumento(),
                request.nombres(), request.apellidos(), request.razonSocial(),
                request.telefono(), request.correo(), id);
        return toResponse(cliente);
    }

    @Transactional
    public ClienteResponse cambiarEstado(Long id, EstadoRequest request) {
        requerirAcceso();
        validador.validar(request);

        Cliente cliente = buscar(id);
        cliente.setEstado(request.estado());
        log.info("Cliente id={} cambia a estado {}", id, request.estado());
        return toResponse(cliente);
    }

    private void aplicar(Cliente cliente, TipoCliente tipo, TipoDocumento tipoDocumento, String numeroDocumento,
                         String nombres, String apellidos, String razonSocial,
                         String telefono, String correo, Long idActual) {
        String nombresLimpios = DocumentoIdentidad.limpiar(nombres);
        String apellidosLimpios = DocumentoIdentidad.limpiar(apellidos);
        String razonLimpia = DocumentoIdentidad.limpiar(razonSocial);

        List<DetalleError> errores = new ArrayList<>();
        if (tipo == TipoCliente.PERSONA) {
            if (nombresLimpios == null) {
                errores.add(new DetalleError("nombres", "Los nombres son obligatorios para una persona"));
            }
            if (apellidosLimpios == null) {
                errores.add(new DetalleError("apellidos", "Los apellidos son obligatorios para una persona"));
            }
        } else if (razonLimpia == null) {
            errores.add(new DetalleError("razonSocial", "La razón social es obligatoria para una empresa"));
        }
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }

        DocumentoIdentidad documento = DocumentoIdentidad.normalizar(tipoDocumento, numeroDocumento);
        verificarDocumentoUnico(documento.numero(), idActual);

        cliente.setTipoCliente(tipo);
        cliente.setTipoDocumento(documento.tipo());
        cliente.setNumeroDocumento(documento.numero());
        // Se guardan solo los datos del tipo elegido (CHECK ck_cliente_datos_tipo).
        cliente.setNombres(tipo == TipoCliente.PERSONA ? nombresLimpios : null);
        cliente.setApellidos(tipo == TipoCliente.PERSONA ? apellidosLimpios : null);
        cliente.setRazonSocial(tipo == TipoCliente.EMPRESA ? razonLimpia : null);
        cliente.setTelefono(DocumentoIdentidad.limpiar(telefono));
        cliente.setCorreo(DocumentoIdentidad.limpiar(correo));
    }

    private void verificarDocumentoUnico(String numero, Long idActual) {
        if (numero == null) {
            return;
        }
        boolean existe = idActual == null
                ? clienteRepository.existsByNumeroDocumento(numero)
                : clienteRepository.existsByNumeroDocumentoAndIdNot(numero, idActual);
        if (existe) {
            throw new ConflictoException(DOCUMENTO_DUPLICADO,
                    "Ya existe un cliente con el documento " + numero);
        }
    }

    private void requerirAcceso() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.CAJERO);
    }

    private Cliente buscar(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Cliente", id));
    }

    private ClienteResponse toResponse(Cliente c) {
        return new ClienteResponse(
                c.getId(),
                c.getTipoCliente(),
                c.getTipoDocumento(),
                c.getNumeroDocumento(),
                c.getNombres(),
                c.getApellidos(),
                c.getRazonSocial(),
                c.nombreMostrado(),
                c.getTelefono(),
                c.getCorreo(),
                c.getEstado());
    }
}
