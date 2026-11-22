package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.ConflictoException;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.terceros.dto.ClienteFiltro;
import com.domina.erp.terceros.dto.ProveedorFiltro;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.plantillas.ConfigColeccion;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LogicaTercerosTest {

    @Test
    void textoDelDocumento() {
        assertEquals("DNI 12345678", LogicaTerceros.textoDocumento(TipoDocumento.DNI, "12345678"));
        assertEquals("RUC 20512345678", LogicaTerceros.textoDocumento(TipoDocumento.RUC, " 20512345678 "));
        assertEquals("AB-1", LogicaTerceros.textoDocumento(null, "AB-1"));
        assertEquals("", LogicaTerceros.textoDocumento(TipoDocumento.DNI, "  "));
        assertEquals("Sin documento", LogicaTerceros.documentoOSinDato(null, null));
    }

    @Test
    void camposVisiblesPorTipo() {
        assertTrue(LogicaTerceros.muestraNombres(TipoCliente.PERSONA));
        assertFalse(LogicaTerceros.muestraRazonSocial(TipoCliente.PERSONA));
        assertFalse(LogicaTerceros.muestraNombres(TipoCliente.EMPRESA));
        assertTrue(LogicaTerceros.muestraRazonSocial(TipoCliente.EMPRESA));
    }

    @Test
    void documentoSugeridoSegunTipoDeCliente() {
        assertEquals(TipoDocumento.DNI, LogicaTerceros.documentoSugerido(TipoCliente.PERSONA));
        assertEquals(TipoDocumento.RUC, LogicaTerceros.documentoSugerido(TipoCliente.EMPRESA));
    }

    @Test
    void ayudaLocalDeLongitudSoloParaDniYRuc() {
        assertNull(LogicaTerceros.errorDocumento(TipoDocumento.DNI, "12345678"));
        assertNotNull(LogicaTerceros.errorDocumento(TipoDocumento.DNI, "1234"));
        assertNotNull(LogicaTerceros.errorDocumento(TipoDocumento.DNI, "1234567a"));
        assertNull(LogicaTerceros.errorDocumento(TipoDocumento.RUC, "20512345678"));
        assertNotNull(LogicaTerceros.errorDocumento(TipoDocumento.RUC, "2051234567"));
        assertNull(LogicaTerceros.errorDocumento(TipoDocumento.OTRO, "cualquier cosa"));
        assertNull(LogicaTerceros.errorDocumento(TipoDocumento.DNI, ""));
        assertNull(LogicaTerceros.errorDocumento(null, "123"));
    }

    @Test
    void filtrosTraducenBusquedaEstadoYTipo() {
        Map<String, Object> m = new HashMap<>();
        m.put(Filtros.BUSQUEDA, "  ana ");
        m.put(ConfigColeccion.CLAVE_ESTADO, Estado.ACTIVO);
        m.put(LogicaTerceros.CLAVE_TIPO, TipoCliente.EMPRESA);
        ClienteFiltro f = LogicaTerceros.aFiltroCliente(new Filtros(m));
        assertEquals("ana", f.buscar());
        assertEquals(Estado.ACTIVO, f.estado());
        assertEquals(TipoCliente.EMPRESA, f.tipo());

        ProveedorFiltro p = LogicaTerceros.aFiltroProveedor(new Filtros(new HashMap<>()));
        assertNull(p.buscar());
        assertNull(p.estado());
    }

    @Test
    void ordenPorDefectoRespetaElOrdenElegido() {
        assertTrue(LogicaTerceros.conOrdenPorDefecto(PageRequest.of(2, 25)).getSort().isSorted());
        assertEquals(2, LogicaTerceros.conOrdenPorDefecto(PageRequest.of(2, 25)).getPageNumber());
        var propio = PageRequest.of(0, 10, Sort.by("nombres"));
        assertSame(propio, LogicaTerceros.conOrdenPorDefecto(propio));
    }

    @Test
    void documentoDuplicadoSePintaEnSuCampo() {
        NegocioException traducido = LogicaTerceros.enCampoDocumento(
                new ConflictoException("DOCUMENTO_DUPLICADO", "Ya existe un cliente con el documento 1"));
        assertEquals(1, traducido.getDetalles().size());
        assertEquals("numeroDocumento", traducido.getDetalles().get(0).campo());

        NegocioException otro = new ConflictoException("Otro conflicto");
        assertSame(otro, LogicaTerceros.enCampoDocumento(otro));
    }

    // ===== Autocompletar RENIEC/SUNAT =====

    @Test
    void soloSeConsultanDniDe8YRucDe11() {
        assertTrue(LogicaTerceros.consultable(TipoDocumento.DNI, "12345678"));
        assertTrue(LogicaTerceros.consultable(TipoDocumento.DNI, " 12345678 "));
        assertFalse(LogicaTerceros.consultable(TipoDocumento.DNI, "1234567"));
        assertFalse(LogicaTerceros.consultable(TipoDocumento.DNI, "12345678a"));
        assertTrue(LogicaTerceros.consultable(TipoDocumento.RUC, "20552103816"));
        assertFalse(LogicaTerceros.consultable(TipoDocumento.RUC, "12345678"));
        assertFalse(LogicaTerceros.consultable(TipoDocumento.OTRO, "12345678"));
        assertFalse(LogicaTerceros.consultable(null, "12345678"));
        assertFalse(LogicaTerceros.consultable(TipoDocumento.DNI, null));
    }

    @Test
    void laBusquedaAutomaticaSeDisparaUnaVezPorNumero() {
        String clave = LogicaTerceros.claveConsulta(TipoDocumento.DNI, "12345678");
        assertTrue(LogicaTerceros.debeBuscarAuto(TipoDocumento.DNI, "12345678", null));
        assertFalse(LogicaTerceros.debeBuscarAuto(TipoDocumento.DNI, "12345678", clave));
        assertTrue(LogicaTerceros.debeBuscarAuto(TipoDocumento.DNI, "12345679", clave));
        // Mismo número con otro tipo es otra consulta.
        assertTrue(LogicaTerceros.debeBuscarAuto(TipoDocumento.RUC, "20552103816",
                LogicaTerceros.claveConsulta(TipoDocumento.DNI, "20552103816")));
        assertFalse(LogicaTerceros.debeBuscarAuto(TipoDocumento.DNI, "123", null));
    }

    @Test
    void noSePisaLoEscritoAMano() {
        assertTrue(LogicaTerceros.puedeRellenar(null, null));
        assertTrue(LogicaTerceros.puedeRellenar("  ", null));
        assertTrue(LogicaTerceros.puedeRellenar("JOSE PEDRO", "JOSE PEDRO"));
        assertTrue(LogicaTerceros.puedeRellenar("jose pedro", "JOSE PEDRO"));
        assertFalse(LogicaTerceros.puedeRellenar("Pepe", "JOSE PEDRO"));
        assertFalse(LogicaTerceros.puedeRellenar("Pepe", null));
    }

    @Test
    void ayudaDeSunatYTonoDeAdvertencia() {
        assertEquals("SUNAT: ACTIVO · HABIDO", LogicaTerceros.ayudaSunat("ACTIVO", "HABIDO"));
        assertEquals("SUNAT: BAJA DEFINITIVA", LogicaTerceros.ayudaSunat("BAJA DEFINITIVA", null));
        assertEquals("Datos de SUNAT", LogicaTerceros.ayudaSunat(null, " "));
        assertFalse(LogicaTerceros.advertenciaSunat("ACTIVO", "HABIDO"));
        assertFalse(LogicaTerceros.advertenciaSunat(" activo ", "habido"));
        assertTrue(LogicaTerceros.advertenciaSunat("SUSPENSION TEMPORAL", "HABIDO"));
        assertTrue(LogicaTerceros.advertenciaSunat("ACTIVO", "NO HABIDO"));
        assertTrue(LogicaTerceros.advertenciaSunat(null, null));
    }

    @Test
    void nombreCompletoOmiteLoQueFalta() {
        assertEquals("JOSE PEDRO CASTILLO TERRONES", LogicaTerceros.nombreCompleto("JOSE PEDRO", "CASTILLO TERRONES"));
        assertEquals("JOSE", LogicaTerceros.nombreCompleto("JOSE", null));
        assertEquals("", LogicaTerceros.nombreCompleto(null, " "));
    }

    @Test
    void registrarAManoNuncaExigeHaberConsultado() {
        // Sin consulta (no configurada, falló o no encontró) el documento escrito a mano se valida solo por formato.
        assertNull(LogicaTerceros.errorDocumento(TipoDocumento.DNI, "12345678"));
        assertNull(LogicaTerceros.errorDocumento(TipoDocumento.RUC, "20552103816"));
        assertNull(LogicaTerceros.errorDocumento(TipoDocumento.DNI, null));
        assertNull(LogicaTerceros.errorDocumento(TipoDocumento.OTRO, "X-1"));
        // Y un error de consulta ajeno al documento duplicado pasa sin convertirse en bloqueo de campo.
        NegocioException otro = new ConflictoException("x", "CONSULTA_NO_DISPONIBLE");
        assertSame(otro, LogicaTerceros.enCampoDocumento(otro));
    }

    @Test
    void elTipoSeAjustaAlNumeroEscrito() {
        assertEquals(TipoDocumento.RUC, LogicaTerceros.tipoSugerido(TipoDocumento.DNI, "20131312955", false));
        assertEquals(TipoDocumento.RUC, LogicaTerceros.tipoSugerido(TipoDocumento.DNI, "10456789012", true));
        // Al teclear (auto) 8 dígitos no cambian un RUC en curso; en manual sí pasa a DNI.
        assertEquals(TipoDocumento.RUC, LogicaTerceros.tipoSugerido(TipoDocumento.RUC, "20131312", false));
        assertEquals(TipoDocumento.DNI, LogicaTerceros.tipoSugerido(TipoDocumento.RUC, "20131312", true));
        // 11 dígitos sin prefijo de RUC no encajan: se respeta el tipo.
        assertEquals(TipoDocumento.DNI, LogicaTerceros.tipoSugerido(TipoDocumento.DNI, "99131312955", true));
        assertEquals(TipoDocumento.OTRO, LogicaTerceros.tipoSugerido(TipoDocumento.OTRO, "AB-123", true));
        assertTrue(LogicaTerceros.esRucDeEmpresa("20131312955"));
        assertFalse(LogicaTerceros.esRucDeEmpresa("10456789012"));
    }
}
