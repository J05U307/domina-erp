package com.domina.erp.seguridad.repository;

import com.domina.erp.seguridad.entity.Usuario;
import com.domina.erp.shared.enums.Estado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    boolean existsByUsername(String username);

    long countByRolIdAndEstado(Long idRol, Estado estado);

    @Query("""
            select u from Usuario u
            where (:estado is null or u.estado = :estado)
              and (cast(:buscar as string) is null or
                   lower(u.nombres) like lower(concat('%', cast(:buscar as string), '%')) or
                   lower(u.apellidos) like lower(concat('%', cast(:buscar as string), '%')) or
                   lower(u.username) like lower(concat('%', cast(:buscar as string), '%')))
            """)
    Page<Usuario> buscar(@Param("buscar") String buscar,
                         @Param("estado") Estado estado,
                         Pageable pageable);
}
