package com.domina.erp.terceros.consulta;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NoEncontradoException;
import com.domina.erp.shared.exception.ReglaNegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Consulta de DNI (RENIEC) y RUC (SUNAT) para autocompletar clientes y proveedores. */
@Service
public class ConsultaDocumentoService {

    public static final String DOCUMENTO_NO_ENCONTRADO = "DOCUMENTO_NO_ENCONTRADO";
    public static final String CONSULTA_NO_DISPONIBLE = "CONSULTA_NO_DISPONIBLE";
    public static final String CAMPO = "numeroDocumento";

    private static final Logger log = LoggerFactory.getLogger(ConsultaDocumentoService.class);
    private static final String MENSAJE_NO_DISPONIBLE = "No se pudo consultar RENIEC/SUNAT ahora. Completa los datos a mano.";
    private static final int[] PESOS_RUC = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private final ConsultaIdentidad consulta;
    private final SesionUsuario sesionUsuario;

    public ConsultaDocumentoService(ConsultaIdentidad consulta, SesionUsuario sesionUsuario) {
        this.consulta = consulta;
        this.sesionUsuario = sesionUsuario;
    }

    public boolean disponible() {
        return consulta.disponible();
    }

    public DatosPersona consultarDni(String dni) {
        String numero = limpiar(dni);
        if (!esDniValido(numero)) {
            throw invalido("El DNI debe tener 8 dígitos");
        }
        requerirAcceso();
        return ejecutar(() -> consulta.porDni(numero), "DNI")
                .orElseThrow(() -> NoEncontradoException.conCodigo(DOCUMENTO_NO_ENCONTRADO,
                        "No se encontró el DNI " + numero + " en RENIEC"));
    }

    public DatosEmpresa consultarRuc(String ruc) {
        String numero = limpiar(ruc);
        if (!esRucValido(numero)) {
            throw invalido("El RUC debe tener 11 dígitos, empezar por 10, 15, 16, 17 o 20 y tener un dígito verificador válido");
        }
        requerirAcceso();
        return ejecutar(() -> consulta.porRuc(numero), "RUC")
                .orElseThrow(() -> NoEncontradoException.conCodigo(DOCUMENTO_NO_ENCONTRADO,
                        "No se encontró el RUC " + numero + " en SUNAT"));
    }

    static boolean esDniValido(String dni) {
        return dni != null && dni.matches("\\d{8}");
    }

    static boolean esRucValido(String ruc) {
        if (ruc == null || !ruc.matches("(10|15|16|17|20)\\d{9}")) {
            return false;
        }
        int suma = 0;
        for (int i = 0; i < PESOS_RUC.length; i++) {
            suma += (ruc.charAt(i) - '0') * PESOS_RUC[i];
        }
        int verificador = 11 - (suma % 11);
        if (verificador == 10) {
            verificador = 0;
        } else if (verificador == 11) {
            verificador = 1;
        }
        return verificador == ruc.charAt(10) - '0';
    }

    private <T> Optional<T> ejecutar(Supplier<Optional<T>> llamada, String tipo) {
        if (!consulta.disponible()) {
            throw new ReglaNegocioException(CONSULTA_NO_DISPONIBLE, MENSAJE_NO_DISPONIBLE);
        }
        try {
            return llamada.get();
        } catch (ConsultaNoDisponibleException e) {
            log.warn("Consulta de {} no disponible: {}", tipo, e.getMessage());
            throw new ReglaNegocioException(CONSULTA_NO_DISPONIBLE, MENSAJE_NO_DISPONIBLE);
        }
    }

    private void requerirAcceso() {
        sesionUsuario.requerirRol(Roles.ADMINISTRADOR, Roles.CAJERO, Roles.COMPRAS);
    }

    private static ValidacionException invalido(String mensaje) {
        return new ValidacionException(mensaje, List.of(new DetalleError(CAMPO, mensaje)));
    }

    private static String limpiar(String texto) {
        return texto == null ? null : texto.trim();
    }
}
