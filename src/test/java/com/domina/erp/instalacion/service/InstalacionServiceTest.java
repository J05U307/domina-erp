package com.domina.erp.instalacion.service;

import com.domina.erp.instalacion.dto.AdministradorInicialRequest;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.soporte.UsuariosDePrueba;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Primer arranque sin usuario por defecto. Cada test deja la BD "sin administradores
 * activos" desactivándolos dentro de su transacción (se revierte al terminar).
 */
@SpringBootTest
@Transactional
class InstalacionServiceTest {

    @Autowired private InstalacionService instalacionService;
    @Autowired private AuthService authService;
    @Autowired private SesionUsuario sesionUsuario;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void sinAdministradores() {
        sesionUsuario.cerrar();
        jdbc.update("update usuario set estado = 'INACTIVO' where id_rol = "
                + "(select id_rol from rol where nombre = 'ADMINISTRADOR')");
    }

    @AfterEach
    void limpiar() {
        sesionUsuario.cerrar();
    }

    private static AdministradorInicialRequest pedido(String username, String clave, String confirmacion) {
        return new AdministradorInicialRequest("María", "Quispe Rojas", username, clave, confirmacion);
    }

    @Test
    void requiereConfiguracionInicialSinAdministradoresActivos() {
        assertTrue(instalacionService.requiereConfiguracionInicial());
    }

    @Test
    void noRequiereConfiguracionSiHayUnAdministradorActivo() {
        usuariosPrueba.administrador();

        assertFalse(instalacionService.requiereConfiguracionInicial());
    }

    @Test
    void creaElPrimerAdministradorSinSesionYPermiteIniciarSesion() {
        UsuarioResponse creado = instalacionService.crearAdministradorInicial(
                pedido("  maria.q  ", "secreta1", "secreta1"));

        assertEquals("maria.q", creado.username());
        assertEquals(Roles.ADMINISTRADOR, creado.rol().nombre());
        assertEquals(Estado.ACTIVO, creado.estado());
        assertFalse(sesionUsuario.haySesion(), "no debe iniciar sesión solo");
        assertFalse(instalacionService.requiereConfiguracionInicial());

        String hash = jdbc.queryForObject("select password_hash from usuario where username = 'maria.q'", String.class);
        assertNotEquals("secreta1", hash);

        UsuarioSesionResponse sesion = authService.iniciarSesion(new LoginRequest("maria.q", "secreta1"));
        assertEquals(Roles.ADMINISTRADOR, sesion.rol());
    }

    @Test
    void rechazaUnSegundoAdministrador() {
        instalacionService.crearAdministradorInicial(pedido("primero", "secreta1", "secreta1"));

        ConflictoException ex = assertThrows(ConflictoException.class,
                () -> instalacionService.crearAdministradorInicial(pedido("segundo", "secreta1", "secreta1")));

        assertEquals(InstalacionService.INSTALACION_COMPLETADA, ex.getCodigo());
        assertEquals(0, jdbc.queryForObject("select count(*) from usuario where username = 'segundo'", Integer.class));
    }

    @Test
    void rechazaSiYaExisteOtroAdministradorActivo() {
        usuariosPrueba.administrador();

        ConflictoException ex = assertThrows(ConflictoException.class,
                () -> instalacionService.crearAdministradorInicial(pedido("otro", "secreta1", "secreta1")));

        assertEquals(InstalacionService.INSTALACION_COMPLETADA, ex.getCodigo());
    }

    @Test
    void rechazaContrasenasDistintas() {
        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> instalacionService.crearAdministradorInicial(pedido("maria.q", "secreta1", "secreta2")));

        assertEquals("confirmacion", ex.getDetalles().get(0).campo());
        assertTrue(instalacionService.requiereConfiguracionInicial());
    }

    @Test
    void validaLongitudesYObligatorios() {
        ValidacionException corta = assertThrows(ValidacionException.class,
                () -> instalacionService.crearAdministradorInicial(pedido("maria.q", "123", "123")));
        assertTrue(corta.getDetalles().stream().anyMatch(d -> d.campo().equals("password")));

        ValidacionException vacios = assertThrows(ValidacionException.class,
                () -> instalacionService.crearAdministradorInicial(
                        new AdministradorInicialRequest(" ", "", "x".repeat(61), "secreta1", "secreta1")));
        assertEquals("apellidos,nombres,username", vacios.getDetalles().stream()
                .map(d -> d.campo()).sorted().distinct().collect(Collectors.joining(",")));

        assertThrows(ValidacionException.class, () -> instalacionService.crearAdministradorInicial(null));
    }

    @Test
    void rechazaUsuarioDuplicado() {
        jdbc.update("insert into usuario (id_rol, nombres, apellidos, username, password_hash, estado) "
                + "values ((select id_rol from rol where nombre = 'CAJERO'), 'Ana', 'Caja', 'ana.caja', 'x', 'ACTIVO')");

        ConflictoException ex = assertThrows(ConflictoException.class,
                () -> instalacionService.crearAdministradorInicial(pedido("ana.caja", "secreta1", "secreta1")));

        assertEquals("USERNAME_DUPLICADO", ex.getCodigo());
    }

    // ------------------------------------------------------------- migración V5

    @Test
    void laBaseNoTraeElUsuarioSemillaYV5EstaAplicada() {
        assertEquals(0, jdbc.queryForObject("select count(*) from usuario where username = 'admin'", Integer.class));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from flyway_schema_history where version = '5' and success = true", Integer.class));
        // Los datos base de la V1 siguen ahí.
        assertEquals(4, jdbc.queryForObject("select count(*) from rol", Integer.class));
        assertTrue(jdbc.queryForObject("select count(*) from caja where nombre = 'Caja principal'", Integer.class) == 1);
        assertTrue(jdbc.queryForObject("select count(*) from medio_pago", Integer.class) >= 4);
    }

    @Test
    void v5BorraLaSemillaSinHistorialYConservaLaQueTieneRegistros() throws Exception {
        Long idRol = jdbc.queryForObject("select id_rol from rol where nombre = 'ADMINISTRADOR'", Long.class);
        insertarSemilla(idRol);
        ejecutarV5();
        assertEquals(0, jdbc.queryForObject("select count(*) from usuario where username = 'admin'", Integer.class));

        Long idSemilla = insertarSemilla(idRol);
        Long idCaja = jdbc.queryForObject("select id_caja from caja where nombre = 'Caja principal'", Long.class);
        jdbc.update("insert into sesion_caja (id_caja, id_usuario_apertura, monto_inicial, fecha_cierre, estado) "
                + "values (?, ?, 0, current_timestamp, 'CERRADA')", idCaja, idSemilla);
        ejecutarV5();
        assertEquals(1, jdbc.queryForObject("select count(*) from usuario where username = 'admin'", Integer.class));
    }

    private Long insertarSemilla(Long idRol) {
        jdbc.update("insert into usuario (id_rol, nombres, apellidos, username, password_hash, estado) "
                + "values (?, 'Administrador', 'Sistema', 'admin', 'x', 'ACTIVO')", idRol);
        return jdbc.queryForObject("select id_usuario from usuario where username = 'admin'", Long.class);
    }

    private void ejecutarV5() throws Exception {
        for (String carpeta : new String[]{"h2", "postgresql"}) {
            String sql = new ClassPathResource("db/migration/" + carpeta + "/V5__sin_usuario_por_defecto.sql")
                    .getContentAsString(StandardCharsets.UTF_8);
            String sinComentarios = sql.lines().filter(l -> !l.trim().startsWith("--"))
                    .collect(Collectors.joining("\n")).trim();
            jdbc.update(sinComentarios.endsWith(";")
                    ? sinComentarios.substring(0, sinComentarios.length() - 1) : sinComentarios);
        }
    }
}
