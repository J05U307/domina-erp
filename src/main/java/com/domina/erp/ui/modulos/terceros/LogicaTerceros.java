package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.terceros.dto.ClienteFiltro;
import com.domina.erp.terceros.dto.ProveedorFiltro;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import com.domina.erp.ui.componentes.bloques.Filtros;
import com.domina.erp.ui.plantillas.ConfigColeccion;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

/** Lógica pura de Clientes y Proveedores (sin JavaFX), para poder probarla. */
public final class LogicaTerceros {

    static final String CLAVE_TIPO = "tipo";
    static final String CODIGO_DOCUMENTO_DUPLICADO = "DOCUMENTO_DUPLICADO";
    static final String SIN_DOCUMENTO = "Sin documento";

    private LogicaTerceros() {
    }

    /** Texto del documento para listas y combos: «DNI 12345678»; vacío si no tiene número. */
    public static String textoDocumento(TipoDocumento tipo, String numero) {
        if (numero == null || numero.isBlank()) {
            return "";
        }
        return tipo == null ? numero.trim() : etiqueta(tipo) + " " + numero.trim();
    }

    /** Como {@link #textoDocumento} pero con «Sin documento» cuando no hay número (subtexto de combos). */
    public static String documentoOSinDato(TipoDocumento tipo, String numero) {
        String t = textoDocumento(tipo, numero);
        return t.isEmpty() ? SIN_DOCUMENTO : t;
    }

    private static String etiqueta(TipoDocumento tipo) {
        return switch (tipo) {
            case DNI -> "DNI";
            case RUC -> "RUC";
            case OTRO -> "Otro";
        };
    }

    /** Persona pide nombres y apellidos. */
    static boolean muestraNombres(TipoCliente tipo) {
        return tipo != TipoCliente.EMPRESA;
    }

    /** Empresa pide razón social. */
    static boolean muestraRazonSocial(TipoCliente tipo) {
        return tipo == TipoCliente.EMPRESA;
    }

    /** Documento que se sugiere al elegir el tipo de cliente. */
    static TipoDocumento documentoSugerido(TipoCliente tipo) {
        return tipo == TipoCliente.EMPRESA ? TipoDocumento.RUC : TipoDocumento.DNI;
    }

    /** Ayuda local: DNI = 8 dígitos, RUC = 11 dígitos; OTRO, sin tipo o sin número no se valida. */
    static String errorDocumento(TipoDocumento tipo, String numero) {
        if (tipo == null || numero == null || numero.isBlank()) {
            return null;
        }
        String n = numero.trim();
        return switch (tipo) {
            case DNI -> n.matches("\\d{8}") ? null : "El DNI debe tener 8 dígitos";
            case RUC -> n.matches("\\d{11}") ? null : "El RUC debe tener 11 dígitos";
            case OTRO -> null;
        };
    }

    static ClienteFiltro aFiltroCliente(Filtros f) {
        return new ClienteFiltro(f.textoONulo(), f.valor(ConfigColeccion.CLAVE_ESTADO), f.valor(CLAVE_TIPO));
    }

    static ProveedorFiltro aFiltroProveedor(Filtros f) {
        return new ProveedorFiltro(f.textoONulo(), f.valor(ConfigColeccion.CLAVE_ESTADO));
    }

    /** Sin orden elegido, lo más reciente primero (igual que las búsquedas de los combos). */
    static Pageable conOrdenPorDefecto(Pageable p) {
        return p.getSort().isSorted() ? p
                : PageRequest.of(p.getPageNumber(), p.getPageSize(), Sort.by(Sort.Direction.DESC, "id"));
    }

    /**
     * El backend avisa del documento repetido como conflicto sin campo; se convierte en un error de
     * validación sobre {@code numeroDocumento} para pintarlo en ese campo. Otros errores pasan igual.
     */
    static NegocioException enCampoDocumento(NegocioException ex) {
        if (CODIGO_DOCUMENTO_DUPLICADO.equals(ex.getCodigo())) {
            return new ValidacionException(ex.getMessage(),
                    List.of(new DetalleError("numeroDocumento", ex.getMessage())));
        }
        return ex;
    }
}
