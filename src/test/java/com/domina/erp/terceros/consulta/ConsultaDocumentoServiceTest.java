package com.domina.erp.terceros.consulta;

import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.NoAutorizadoException;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.consulta.ConsultaIdentidadConCacheTest.ConsultaIdentidadFalsa;
import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Servicio con un puerto falso: sin Spring ni red. */
class ConsultaDocumentoServiceTest {

    private final ConsultaIdentidadFalsa consulta = new ConsultaIdentidadFalsa();
    private final SesionUsuario sesion = new SesionUsuario();
    private final ConsultaDocumentoService service = new ConsultaDocumentoService(consulta, sesion);

    @BeforeEach
    void iniciarSesion() {
        sesion.iniciar(new UsuarioSesionResponse(1L, "caja", "Caja", "Uno", "CAJERO"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"20552103816", "20131312955", "10467793549", "20100070970"})
    void rucConDigitoVerificadorValido(String ruc) {
        assertTrue(ConsultaDocumentoService.esRucValido(ruc));
    }

    @ParameterizedTest
    @ValueSource(strings = {"20552103817", "30552103816", "2055210381", "205521038160", "2055210381A", ""})
    void rucInvalido(String ruc) {
        assertFalse(ConsultaDocumentoService.esRucValido(ruc));
    }

    @Test
    void validaFormatoDeDni() {
        assertTrue(ConsultaDocumentoService.esDniValido("27427864"));
        assertFalse(ConsultaDocumentoService.esDniValido("2742786"));
        assertFalse(ConsultaDocumentoService.esDniValido("2742786a"));
        assertFalse(ConsultaDocumentoService.esDniValido(null));
    }

    @Test
    void documentoInvalidoLanzaValidacionConCampoYNoConsulta() {
        ValidacionException e = assertThrows(ValidacionException.class, () -> service.consultarRuc("20552103817"));
        assertEquals("numeroDocumento", e.getDetalles().getFirst().campo());
        assertThrows(ValidacionException.class, () -> service.consultarDni("123"));
        assertEquals(0, consulta.llamadas);
    }

    @Test
    void encontradoDevuelveDatos() {
        consulta.persona = new DatosPersona("27427864", "JOSE PEDRO", "CASTILLO", "TERRONES");
        consulta.empresa = new DatosEmpresa("20131312955", "SUNAT", "ACTIVO", "HABIDO", "AV. GARCILASO");

        assertEquals("CASTILLO TERRONES", service.consultarDni(" 27427864 ").apellidos());
        assertTrue(service.consultarRuc("20131312955").activoYHabido());
    }

    @Test
    void noEncontradoLanzaDocumentoNoEncontrado() {
        NoEncontradoException dni = assertThrows(NoEncontradoException.class, () -> service.consultarDni("12345678"));
        assertEquals(ConsultaDocumentoService.DOCUMENTO_NO_ENCONTRADO, dni.getCodigo());
        assertEquals("No se encontró el DNI 12345678 en RENIEC", dni.getMessage());

        NoEncontradoException ruc = assertThrows(NoEncontradoException.class, () -> service.consultarRuc("20552103816"));
        assertEquals("No se encontró el RUC 20552103816 en SUNAT", ruc.getMessage());
    }

    @Test
    void falloTecnicoLanzaConsultaNoDisponible() {
        consulta.fallar = true;

        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> service.consultarDni("12345678"));
        assertEquals(ConsultaDocumentoService.CONSULTA_NO_DISPONIBLE, e.getCodigo());
    }

    @Test
    void sinConfigurarLanzaConsultaNoDisponible() {
        ConsultaDocumentoService sinToken = new ConsultaDocumentoService(new ConsultaIdentidadNoConfigurada(), sesion);

        assertFalse(sinToken.disponible());
        NegocioException e = assertThrows(NegocioException.class, () -> sinToken.consultarRuc("20131312955"));
        assertEquals(ConsultaDocumentoService.CONSULTA_NO_DISPONIBLE, e.getCodigo());
    }

    @Test
    void rolSinPermisoLanzaSinPermiso() {
        sesion.iniciar(new UsuarioSesionResponse(2L, "alm", "Alma", "Cén", "ALMACEN"));

        NoAutorizadoException e = assertThrows(NoAutorizadoException.class, () -> service.consultarDni("12345678"));
        assertEquals(NoAutorizadoException.SIN_PERMISO, e.getCodigo());
        assertEquals(0, consulta.llamadas);
    }

    @Test
    void sinSesionNoConsulta() {
        sesion.cerrar();

        assertThrows(NoAutorizadoException.class, () -> service.consultarRuc("20131312955"));
    }

    @Test
    void comprasPuedeConsultar() {
        sesion.iniciar(new UsuarioSesionResponse(3L, "comp", "Com", "Pras", "COMPRAS"));
        consulta.empresa = new DatosEmpresa("20131312955", "SUNAT", "ACTIVO", "HABIDO", null);

        assertEquals("SUNAT", service.consultarRuc("20131312955").razonSocial());
    }
}
