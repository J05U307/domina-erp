package com.domina.erp.ui.modulos.compras;

import com.domina.erp.compras.dto.CompraRequest;
import com.domina.erp.compras.dto.CompraResponse;
import com.domina.erp.compras.entity.TipoComprobante;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.dto.UnidadMedidaResumenResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.terceros.dto.ProveedorResumenResponse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lógica pura del documento de compra (sin JavaFX): unidades, totales, textos y errores. */
final class LogicaDocumentoCompra {

    static final String CAMPO_PROVEEDOR = "proveedor";
    static final String CAMPO_FECHA = "fecha";
    static final String CAMPO_TIPO = "tipoDocumento";
    static final String CAMPO_NUMERO = "numeroDocumento";
    /** Propiedad de línea con la que se marcan los errores de unidad ({@code lineas[i].unidad}). */
    static final String PROP_UNIDAD = "unidad";

    private static final Pattern INCOMPATIBLE = Pattern.compile("no es compatible con \"(.+?)\"");
    private static final Pattern INSUMO_ENTRE_COMILLAS = Pattern.compile("(?:insumo|de) \"(.+?)\"");
    private static final Pattern LINEA_N = Pattern.compile("\\(línea (\\d+)\\)");

    private LogicaDocumentoCompra() {
    }

    // ------------------------------------------------------------------ unidades

    /**
     * Unidades activas de la misma magnitud que {@code base} (la unidad del
     * insumo), la base primero y el resto de menor a mayor factor. Si el
     * catálogo aún no llegó o no trae la base, solo la base.
     */
    static List<UnidadMedidaResumenResponse> unidadesCompatibles(List<UnidadMedidaResponse> catalogo,
                                                                  UnidadMedidaResumenResponse base) {
        if (base == null) {
            return List.of();
        }
        UnidadMedidaResponse deBase = catalogo == null ? null
                : catalogo.stream().filter(u -> Objects.equals(u.id(), base.id())).findFirst().orElse(null);
        if (deBase == null) {
            return List.of(base);
        }
        return catalogo.stream()
                .filter(u -> u.estado() == Estado.ACTIVO && u.magnitud() == deBase.magnitud())
                .sorted(Comparator.<UnidadMedidaResponse, Boolean>comparing(u -> !Objects.equals(u.id(), base.id()))
                        .thenComparing(u -> u.factorBase() == null ? BigDecimal.ZERO : u.factorBase()))
                .map(u -> new UnidadMedidaResumenResponse(u.id(), u.nombre(), u.simbolo()))
                .toList();
    }

    // ------------------------------------------------------------------ montos

    /** Costo propuesto para una línea nueva (por unidad base): el último costo, o el promedio si no hay. */
    static BigDecimal costoInicial(InsumoResponse i) {
        BigDecimal c = i.ultimoCosto() != null && i.ultimoCosto().signum() > 0 ? i.ultimoCosto() : i.costoPromedio();
        return c == null || c.signum() <= 0 ? null : c.setScale(2, RoundingMode.HALF_UP);
    }

    /** cantidad × costo a 2 decimales (0 si falta alguno). El definitivo lo calcula el backend. */
    static BigDecimal subtotalProvisional(BigDecimal cantidad, BigDecimal costo) {
        return cantidad == null || costo == null ? BigDecimal.ZERO
                : cantidad.multiply(costo).setScale(2, RoundingMode.HALF_UP);
    }

    static BigDecimal totalProvisional(List<LineaCompra> lineas) {
        return lineas.stream().map(LineaCompra::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Total a mostrar: el del backend si la compra está guardada sin cambios o confirmada; si no, el provisional. */
    static BigDecimal totalAMostrar(CompraResponse c, boolean editable, boolean hayCambios, List<LineaCompra> lineas) {
        if (c != null && c.id() != null && c.total() != null && (!editable || !hayCambios)) {
            return c.total();
        }
        return totalProvisional(lineas);
    }

    static long insumosDistintos(List<LineaCompra> lineas) {
        return lineas.stream().map(LineaCompra::idInsumo).filter(Objects::nonNull).distinct().count();
    }

    // ------------------------------------------------------------------ textos

    static String mensajeConfirmacion(long insumos) {
        return "Se sumará el stock de " + insumos + (insumos == 1 ? " insumo" : " insumos")
                + ". La compra ya no podrá editarse.";
    }

    static String mensajeConfirmada(long insumos) {
        return "Compra confirmada: " + insumos + (insumos == 1 ? " insumo actualizado" : " insumos actualizados");
    }

    static String titulo(CompraResponse c) {
        return c == null || c.id() == null ? "Nueva compra" : "Compra N.º " + c.id();
    }

    /** Error de una línea antes de guardar ({@code null} = válida). */
    static String validarLinea(LineaCompra l) {
        if (l.unidad() == null) {
            return "Elige la unidad de compra";
        }
        if (l.cantidad() == null || l.cantidad().signum() <= 0) {
            return "La cantidad debe ser mayor que cero";
        }
        if (l.costo() == null) {
            return "Indica el costo unitario";
        }
        return l.costo().signum() < 0 ? "El costo unitario no puede ser negativo" : null;
    }

    /** "La fecha no puede ser futura" o {@code null}. */
    static String validarFecha(LocalDate fecha, LocalDate hoy) {
        return fecha != null && fecha.isAfter(hoy) ? "La fecha no puede ser futura" : null;
    }

    /** Un número de comprobante exige el tipo (regla del backend). */
    static String validarNumero(String numero, TipoComprobante tipo) {
        return numero != null && !numero.isBlank() && tipo == null ? "Elige el tipo de comprobante" : null;
    }

    // ------------------------------------------------------------------ request

    static CompraRequest request(ProveedorResumenResponse proveedor, LocalDate fecha, TipoComprobante tipo,
                                 String numero, List<LineaCompra> lineas) {
        String n = numero == null || numero.isBlank() ? null : numero.trim();
        return new CompraRequest(proveedor == null ? null : proveedor.id(), fecha, tipo, n,
                lineas.stream().map(LineaCompra::aRequest).toList());
    }

    // ------------------------------------------------------------------ errores

    /**
     * Lleva los errores del backend a su campo o línea: los códigos de línea
     * ({@code UNIDAD_INCOMPATIBLE}, {@code UNIDAD_INACTIVA}, {@code INSUMO_INACTIVO})
     * a {@code lineas[i].unidad}/{@code lineas[i].insumo} y {@code PROVEEDOR_INACTIVO}
     * y las validaciones de fecha o comprobante a su campo de cabecera. Si ya trae
     * detalles o no se reconoce, la devuelve igual.
     */
    static NegocioException mapearError(NegocioException e, List<LineaCompra> lineas) {
        return mapearError(e, lineas, null);
    }

    /**
     * Como {@link #mapearError(NegocioException, List)}; en los errores de unidad
     * agrega qué unidades sí sirven para ese insumo ({@code compatibles} de su unidad base).
     */
    static NegocioException mapearError(NegocioException e, List<LineaCompra> lineas,
                                         java.util.function.Function<UnidadMedidaResumenResponse,
                                                 List<UnidadMedidaResumenResponse>> compatibles) {
        NegocioException r = mapearSinSugerencia(e, lineas);
        if (r == e || compatibles == null || r.getDetalles().size() != 1) {
            return r;
        }
        DetalleError d = r.getDetalles().get(0);
        if (!d.campo().endsWith("." + PROP_UNIDAD)) {
            return r;
        }
        int i = Integer.parseInt(d.campo().substring(d.campo().indexOf('[') + 1, d.campo().indexOf(']')));
        String msg = d.mensaje() + sugerenciaUnidades(compatibles.apply(lineas.get(i).unidadBase()));
        return new NegocioException(r.getCodigo(), msg, List.of(new DetalleError(d.campo(), msg)));
    }

    /** ". Elige: Litro (L) o Mililitro (ml)." (vacío si no hay opciones). */
    static String sugerenciaUnidades(List<UnidadMedidaResumenResponse> opciones) {
        if (opciones == null || opciones.isEmpty()) {
            return "";
        }
        List<String> t = opciones.stream().map(u -> u.nombre() + " (" + u.simbolo() + ")").toList();
        String lista = t.size() == 1 ? t.get(0)
                : String.join(", ", t.subList(0, t.size() - 1)) + " o " + t.get(t.size() - 1);
        return ". Elige: " + lista + ".";
    }

    private static NegocioException mapearSinSugerencia(NegocioException e, List<LineaCompra> lineas) {
        if (e == null || !e.getDetalles().isEmpty()) {
            return e;
        }
        String msg = e.getMessage() == null ? "" : e.getMessage();
        String codigo = e.getCodigo() == null ? "" : e.getCodigo();
        String campo = switch (codigo) {
            case "UNIDAD_INCOMPATIBLE" -> campoLinea(indicePorNombre(lineas, extraer(INCOMPATIBLE, msg)), PROP_UNIDAD);
            case "UNIDAD_INACTIVA" -> campoLinea(indicePorNumero(lineas, extraer(LINEA_N, msg)), PROP_UNIDAD);
            case "INSUMO_INACTIVO" -> campoLinea(indicePorNombre(lineas, extraer(INSUMO_ENTRE_COMILLAS, msg)), "insumo");
            case "PROVEEDOR_INACTIVO" -> CAMPO_PROVEEDOR;
            case "VALIDACION" -> campoDeValidacion(msg, lineas);
            default -> null;
        };
        if (campo == null) {
            return e;
        }
        return new NegocioException(codigo, msg, List.of(new DetalleError(campo, msg)));
    }

    private static String campoDeValidacion(String msg, List<LineaCompra> lineas) {
        String m = msg.toLowerCase(Locale.ROOT);
        if (m.contains("fecha")) {
            return CAMPO_FECHA;
        }
        if (m.contains("tipo de comprobante")) {
            return CAMPO_TIPO;
        }
        if (m.contains("número de comprobante")) {
            return CAMPO_NUMERO;
        }
        if (m.contains("cantidad") || m.contains("costo")) {
            return campoLinea(indicePorNombre(lineas, extraer(INSUMO_ENTRE_COMILLAS, msg)),
                    m.contains("costo") ? "costo" : "cantidad");
        }
        return null;
    }

    private static String campoLinea(int indice, String propiedad) {
        return indice < 0 ? null : "lineas[" + indice + "]." + propiedad;
    }

    private static String extraer(Pattern p, String texto) {
        Matcher m = p.matcher(texto);
        return m.find() ? m.group(1) : null;
    }

    private static int indicePorNombre(List<LineaCompra> lineas, String nombre) {
        if (nombre == null) {
            return -1;
        }
        for (int i = 0; i < lineas.size(); i++) {
            if (nombre.equalsIgnoreCase(lineas.get(i).insumo())) {
                return i;
            }
        }
        return -1;
    }

    private static int indicePorNumero(List<LineaCompra> lineas, String numero) {
        if (numero == null) {
            return -1;
        }
        int i = Integer.parseInt(numero) - 1;
        return i >= 0 && i < lineas.size() ? i : -1;
    }

    /** Líneas sin el subtotal del backend (para detectar cambios solo en lo que se edita). */
    static List<LineaCompra> sinSubtotales(List<LineaCompra> lineas) {
        List<LineaCompra> r = new ArrayList<>(lineas.size());
        lineas.forEach(l -> r.add(l.sinSubtotal()));
        return r;
    }
}
