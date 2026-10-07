package com.domina.erp.catalogo.service;

import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.CategoriaResponse;
import com.domina.erp.catalogo.entity.CategoriaProducto;
import com.domina.erp.catalogo.repository.CategoriaRepository;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.shared.validation.Validador;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final Validador validador;
    private final SesionUsuario sesionUsuario;

    public CategoriaService(CategoriaRepository categoriaRepository,
                            Validador validador,
                            SesionUsuario sesionUsuario) {
        this.categoriaRepository = categoriaRepository;
        this.validador = validador;
        this.sesionUsuario = sesionUsuario;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        requerirLectura();
        return categoriaRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse obtener(Long id) {
        requerirLectura();
        return toResponse(buscar(id));
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        String nombre = request.nombre().trim();
        if (categoriaRepository.existsByNombre(nombre)) {
            throw new ConflictoException("El nombre de la categoría ya existe");
        }

        CategoriaProducto categoria = new CategoriaProducto();
        categoria.setNombre(nombre);
        categoria.setDescripcion(request.descripcion());
        categoria.setEstado(Estado.ACTIVO);
        return toResponse(categoriaRepository.save(categoria));
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        CategoriaProducto categoria = buscar(id);
        String nombre = request.nombre().trim();
        if (!nombre.equals(categoria.getNombre()) && categoriaRepository.existsByNombre(nombre)) {
            throw new ConflictoException("El nombre de la categoría ya existe");
        }

        categoria.setNombre(nombre);
        categoria.setDescripcion(request.descripcion());
        return toResponse(categoria);
    }

    @Transactional
    public CategoriaResponse cambiarEstado(Long id, EstadoRequest request) {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR);
        validador.validar(request);

        CategoriaProducto categoria = buscar(id);
        categoria.setEstado(request.estado());
        return toResponse(categoria);
    }

    private void requerirLectura() {
        sesionUsuario.requerirRol(
                Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS, Roles.ALMACEN);
    }

    private CategoriaProducto buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new NoEncontradoException("Categoría", id));
    }

    private CategoriaResponse toResponse(CategoriaProducto categoria) {
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNombre(),
                categoria.getDescripcion(),
                categoria.getEstado());
    }
}
