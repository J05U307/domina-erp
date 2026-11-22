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

    // ===== Autocompletar con RENIEC/SUNAT =====

    static final String CODIGO_NO_DISPONIBLE = "CONSULTA_NO_DISPONIBLE";
    static final String CODIGO_NO_ENCONTRADO = "DOCUMENTO_NO_ENCONTRADO";
    static final String AYUDA_RENIEC = "Datos de RENIEC";
    static final String TOOLTIP_NO_CONFIGURADA = "Consulta RENIEC/SUNAT no configurada (FACTILIZA_TOKEN)";
    static final String TOOLTIP_BUSCAR = "Buscar en RENIEC/SUNAT";

    /** Número listo para consultar: DNI de 8 dígitos o RUC de 11. Otros tipos no se consultan. */
    static boolean consultable(TipoDocumento tipo, String numero) {
        if (tipo == null || numero == null) {
            return false;
        }
        String n = numero.trim();
        return switch (tipo) {
            case DNI -> n.matches("\\d{8}");
            case RUC -> n.matches("\\d{11}");
            case OTRO -> false;
        };
    }

    /** RUC de 11 dígitos que empieza por 10, 15, 16, 17 o 20. */
    static boolean pareceRuc(String numero) {
        return numero != null && numero.trim().matches("(10|15|16|17|20)\\d{9}");
    }

    /**
     * Tipo de documento que corresponde al número escrito: 11 dígitos con prefijo de RUC → RUC; 8 dígitos → DNI
     * (este último solo en búsqueda manual, porque al teclear un RUC se pasa por 8 dígitos). Si no encaja,
     * se respeta el tipo elegido.
     */
    static TipoDocumento tipoSugerido(TipoDocumento actual, String numero, boolean manual) {
        if (pareceRuc(numero)) {
            return TipoDocumento.RUC;
        }
        if (manual && numero != null && numero.trim().matches("\\d{8}")) {
            return TipoDocumento.DNI;
        }
        return actual;
    }

    /** Un RUC 20 es de persona jurídica: el cliente pasa a Empresa. */
    static boolean esRucDeEmpresa(String ruc) {
        return ruc != null && ruc.trim().startsWith("20");
    }

    /** La búsqueda automática se dispara una sola vez por número (y tipo) ya consultado. */
    static boolean debeBuscarAuto(TipoDocumento tipo, String numero, String claveUltima) {
        return consultable(tipo, numero) && !claveConsulta(tipo, numero).equals(claveUltima);
    }

    /** Identifica una consulta: tipo + número recortado. */
    static String claveConsulta(TipoDocumento tipo, String numero) {
        return tipo + ":" + (numero == null ? "" : numero.trim());
    }

    /**
     * Un campo se rellena si está vacío o si lo que tiene vino de una consulta anterior
     * ({@code valorDeConsulta}); lo escrito a mano no se pisa.
     */
    static boolean puedeRellenar(String actual, String valorDeConsulta) {
        return actual == null || actual.isBlank()
                || (valorDeConsulta != null && actual.trim().equalsIgnoreCase(valorDeConsulta.trim()));
    }

    /** Nombre completo para proveedores persona: «NOMBRES APELLIDOS». */
    static String nombreCompleto(String nombres, String apellidos) {
        return unir(nombres, apellidos);
    }

    /** Une los textos no vacíos con un espacio. */
    static String unir(String... partes) {
        StringBuilder sb = new StringBuilder();
        for (String p : partes) {
            if (p != null && !p.isBlank()) {
                if (!sb.isEmpty()) {
                    sb.append(' ');
                }
                sb.append(p.trim());
            }
        }
        return sb.toString();
    }

    /** Ayuda bajo el número tras consultar un RUC: «SUNAT: ACTIVO · HABIDO». */
    static String ayudaSunat(String estado, String condicion) {
        String e = estado == null || estado.isBlank() ? null : estado.trim();
        String c = condicion == null || condicion.isBlank() ? null : condicion.trim();
        if (e == null && c == null) {
            return "Datos de SUNAT";
        }
        return "SUNAT: " + (e != null && c != null ? e + " · " + c : e != null ? e : c);
    }

    /** Advertencia (permite guardar) cuando el RUC no está ACTIVO y HABIDO. */
    static boolean advertenciaSunat(String estado, String condicion) {
        return !"ACTIVO".equalsIgnoreCase(estado == null ? "" : estado.trim())
                || !"HABIDO".equalsIgnoreCase(condicion == null ? "" : condicion.trim());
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
