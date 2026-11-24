package com.domina.erp.terceros.consulta;

import com.domina.erp.soporte.UsuariosDePrueba;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.dto.ClienteCreateRequest;
import com.domina.erp.terceros.dto.ProveedorRequest;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.terceros.service.ClienteService;
import com.domina.erp.terceros.service.ProveedorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Sin token de Factiliza la app arranca y el alta de clientes/proveedores funciona a mano. */
@SpringBootTest(properties = "domina.consulta.factiliza.token=")
@Transactional
class ConsultaSinTokenTest {

    @Autowired
    private ConsultaDocumentoController consultaDocumentoController;
    @Autowired
    private ConsultaIdentidad consultaIdentidad;
    @Autowired
    private ClienteService clienteService;
    @Autowired
    private ProveedorService proveedorService;
    @Autowired
    private AuthService authService;
    @Autowired private UsuariosDePrueba usuariosPrueba;
    @Autowired
    private SesionUsuario sesionUsuario;

    @Test
    void sinTokenNoHayConsultaYSeGuardaAMano() {
        sesionUsuario.cerrar();
        usuariosPrueba.iniciarSesionAdministrador();

        assertFalse(consultaDocumentoController.disponible());
        assertInstanceOf(ConsultaIdentidadNoConfigurada.class, consultaIdentidad);

        var cliente = clienteService.crear(new ClienteCreateRequest(TipoCliente.EMPRESA, TipoDocumento.RUC,
                "20552103816", null, null, "Agrolight Perú S.A.C.", null, null));
        var proveedor = proveedorService.crear(new ProveedorRequest(TipoDocumento.RUC, "20131312955",
                "Proveedor a mano S.A.C.", null, null));

        assertNotNull(cliente.id());
        assertEquals("Proveedor a mano S.A.C.", proveedor.nombreRazonSocial());
    }
}
