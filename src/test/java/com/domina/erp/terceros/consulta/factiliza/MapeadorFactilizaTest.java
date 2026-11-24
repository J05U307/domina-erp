package com.domina.erp.terceros.consulta.factiliza;

import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapeadorFactilizaTest {

    static final String JSON_DNI = """
            {"status":200,"success":true,"message":"Exito","data":{"numero":"27427864","nombres":"JOSE PEDRO",\
            "apellido_paterno":"CASTILLO","apellido_materno":"TERRONES","nombre_completo":"CASTILLO TERRONES, JOSE PEDRO",\
            "departamento":"CAJAMARCA","provincia":"CHOTA","distrito":"TACABAMBA","direccion":"CASERIO PUÑA",\
            "direccion_completa":"CASERIO PUÑA, CAJAMARCA - CHOTA - TACABAMBA","ubigeo_reniec":"060615",\
            "ubigeo_sunat":"060417","ubigeo":["06","0604","060417"],"fecha_nacimiento":"","sexo":""}}""";

    static final String JSON_RUC = """
            {"status":200,"success":true,"message":"Exito","data":{"numero":"20552103816",\
            "nombre_o_razon_social":"AGROLIGHT PERU S.A.C.","tipo_contribuyente":"SOCIEDAD ANONIMA CERRADA",\
            "estado":"SUSPENSION TEMPORAL","condicion":"HABIDO","departamento":"LIMA","provincia":"LIMA",\
            "distrito":"SANTA ANITA","direccion":"PJ. JORGE BASADRE NRO. 158","direccion_completa":"PJ. JORGE BASADRE NRO. 158 LIMA - LIMA - SANTA ANITA",\
            "ubigeo_sunat":"150137","ubigeo":["15","1501","150137"]}}""";

    private final JsonMapper mapper = JsonMapper.builder().build();

    private <D> RespuestaFactiliza<D> leer(String json, Class<D> tipo) {
        JavaType t = mapper.getTypeFactory().constructParametricType(RespuestaFactiliza.class, tipo);
        return mapper.readValue(json, t);
    }

    @Test
    void mapeaDniDeEjemploIgnorandoCamposDesconocidos() {
        RespuestaFactiliza<DniFactiliza> r = leer(JSON_DNI, DniFactiliza.class);
        DatosPersona p = MapeadorFactiliza.aPersona(r.data(), "27427864");

        assertTrue(r.success());
        assertEquals(new DatosPersona("27427864", "JOSE PEDRO", "CASTILLO", "TERRONES"), p);
        assertEquals("CASTILLO TERRONES", p.apellidos());
    }

    @Test
    void mapeaRucDeEjemplo() {
        DatosEmpresa e = MapeadorFactiliza.aEmpresa(leer(JSON_RUC, RucFactiliza.class).data(), "20552103816");

        assertEquals("20552103816", e.ruc());
        assertEquals("AGROLIGHT PERU S.A.C.", e.razonSocial());
        assertEquals("SUSPENSION TEMPORAL", e.estado());
        assertEquals("HABIDO", e.condicion());
        assertEquals("PJ. JORGE BASADRE NRO. 158 LIMA - LIMA - SANTA ANITA", e.direccion());
        assertFalse(e.activoYHabido());
    }

    @Test
    void recortaEspaciosYConvierteVaciosEnNull() {
        DatosPersona p = MapeadorFactiliza.aPersona(new DniFactiliza(" ", "  ANA  ", "", null), "12345678");

        assertEquals("12345678", p.dni());
        assertEquals("ANA", p.nombres());
        assertNull(p.apellidoPaterno());
        assertNull(p.apellidoMaterno());
        assertEquals("", p.apellidos());

        DatosEmpresa e = MapeadorFactiliza.aEmpresa(
                new RucFactiliza("20131312955", "SUNAT", " ACTIVO ", "HABIDO", "AV. GARCILASO", ""), "20131312955");
        assertEquals("AV. GARCILASO", e.direccion());
        assertTrue(e.activoYHabido());
    }
}
