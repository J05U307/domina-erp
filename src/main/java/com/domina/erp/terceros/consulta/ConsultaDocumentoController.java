package com.domina.erp.terceros.consulta;

import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;
import org.springframework.stereotype.Component;

/**
 * Consulta RENIEC/SUNAT para la UI. Errores: {@code VALIDACION} (campo {@code numeroDocumento}),
 * {@code DOCUMENTO_NO_ENCONTRADO}, {@code CONSULTA_NO_DISPONIBLE} y {@code SIN_PERMISO}.
 */
@Component
public class ConsultaDocumentoController {

    private final ConsultaDocumentoService consultaDocumentoService;

    public ConsultaDocumentoController(ConsultaDocumentoService consultaDocumentoService) {
        this.consultaDocumentoService = consultaDocumentoService;
    }

    /** {@code false} si no hay token configurado: la UI desactiva el botón de búsqueda. */
    public boolean disponible() {
        return consultaDocumentoService.disponible();
    }

    public DatosPersona consultarDni(String dni) {
        return consultaDocumentoService.consultarDni(dni);
    }

    public DatosEmpresa consultarRuc(String ruc) {
        return consultaDocumentoService.consultarRuc(ruc);
    }
}
