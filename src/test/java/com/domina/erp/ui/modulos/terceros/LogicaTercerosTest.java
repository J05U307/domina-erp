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
}
