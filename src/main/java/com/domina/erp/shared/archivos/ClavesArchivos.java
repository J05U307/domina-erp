package com.domina.erp.shared.archivos;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Formato de las claves de archivo: {@code <carpeta>/<año>/<mes>/<uuid>-<nombre-saneado>.<ext>},
 * p. ej. {@code compras/2026/11/0f8c…-factura-001.pdf}. Solo minúsculas ASCII,
 * dígitos, {@code - _ .} y {@code /}; sin {@code ..} ni rutas absolutas, así
 * que una clave nunca sale de la carpeta del almacén (ni del bucket).
 */
public final class ClavesArchivos {

    private static final Pattern CARPETA = Pattern.compile("[a-z0-9][a-z0-9_-]*(/[a-z0-9][a-z0-9_-]*)*");
    private static final Pattern CLAVE = Pattern.compile("[a-z0-9][a-z0-9_-]*(/[a-z0-9][a-z0-9._-]*)+");
    private static final int MAXIMO_NOMBRE = 60;
    private static final int MAXIMO_CLAVE = 300;

    private ClavesArchivos() {
    }

    public static String nueva(String carpeta, String nombreOriginal, TipoArchivo tipo, LocalDate fecha, UUID id) {
        String c = carpetaValida(carpeta);
        return String.format(Locale.ROOT, "%s/%04d/%02d/%s-%s.%s", c, fecha.getYear(), fecha.getMonthValue(),
                id, sanear(nombreOriginal), tipo.extension());
    }

    /** "Factura N.º 001 (Lácteos).PDF" → "factura-n-o-001-lacteos". */
    public static String sanear(String nombre) {
        String base = nombre == null ? "" : nombre;
        int barra = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        base = base.substring(barra + 1);
        int punto = base.lastIndexOf('.');
        if (punto > 0) {
            base = base.substring(0, punto);
        }
        base = Normalizer.normalize(base, Normalizer.Form.NFKD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+)|(-+$)", "");
        if (base.length() > MAXIMO_NOMBRE) {
            base = base.substring(0, MAXIMO_NOMBRE).replaceAll("-+$", "");
        }
        return base.isEmpty() ? "archivo" : base;
    }

    /** Normaliza la carpeta lógica ({@code "Compras/"} → {@code "compras"}) o la rechaza. */
    public static String carpetaValida(String carpeta) {
        String c = carpeta == null ? "" : carpeta.trim().toLowerCase(Locale.ROOT).replaceAll("^/+|/+$", "");
        if (!CARPETA.matcher(c).matches()) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.CLAVE_INVALIDA,
                    "Carpeta de archivos inválida: " + carpeta);
        }
        return c;
    }

    /** @throws ArchivoNoValidoException si la clave no tiene el formato esperado (o intenta salir con {@code ..}) */
    public static String validar(String clave) {
        if (clave == null || clave.length() > MAXIMO_CLAVE || !CLAVE.matcher(clave).matches()
                || clave.contains("..")) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.CLAVE_INVALIDA, "Clave de archivo inválida.");
        }
        return clave;
    }
}
