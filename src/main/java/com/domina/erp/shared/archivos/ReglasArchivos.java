package com.domina.erp.shared.archivos;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Optional;

/**
 * Reglas para aceptar un adjunto: tipo ({@link TipoArchivo}, por extensión
 * y por firma del contenido) y tamaño máximo. Sin Spring: la usan los
 * almacenes y también {@code CampoArchivo} para validar antes de guardar.
 *
 * <pre>{@code
 * TipoArchivo t = ReglasArchivos.porDefecto().validar(Path.of("factura.pdf"));
 * }</pre>
 */
public final class ReglasArchivos {

    /** 10 MB. */
    public static final long TAMANO_MAXIMO_POR_DEFECTO = 10L * 1024 * 1024;
    static final int BYTES_CABECERA = 16;

    private static final ReglasArchivos POR_DEFECTO = new ReglasArchivos(TAMANO_MAXIMO_POR_DEFECTO);

    private final long tamanoMaximo;

    public ReglasArchivos(long tamanoMaximo) {
        if (tamanoMaximo <= 0) {
            throw new IllegalArgumentException("El tamaño máximo debe ser mayor a 0");
        }
        this.tamanoMaximo = tamanoMaximo;
    }

    public static ReglasArchivos porDefecto() {
        return POR_DEFECTO;
    }

    public long tamanoMaximo() {
        return tamanoMaximo;
    }

    /** Valida un archivo del disco. @return su tipo. @throws ArchivoNoValidoException si no se acepta */
    public TipoArchivo validar(Path archivo) {
        if (archivo == null || !Files.isRegularFile(archivo)) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.VACIO, "El archivo no existe o no se puede leer.");
        }
        try {
            return validar(String.valueOf(archivo.getFileName()), Files.size(archivo), leerCabecera(archivo));
        } catch (IOException e) {
            throw new AlmacenNoDisponibleException("No se pudo leer el archivo " + archivo.getFileName(), e);
        }
    }

    /**
     * Valida nombre, tamaño y (si se conoce) la cabecera del contenido.
     *
     * @param cabecera primeros bytes del archivo o {@code null} para validar solo por extensión
     * @return el tipo detectado (el del contenido si difiere de la extensión entre imágenes)
     */
    public TipoArchivo validar(String nombre, long tamano, byte[] cabecera) {
        Optional<TipoArchivo> porNombre = TipoArchivo.deNombre(nombre);
        if (porNombre.isEmpty()) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.TIPO_NO_PERMITIDO,
                    "Tipo de archivo no permitido. Usa " + TipoArchivo.listaLegible() + ".");
        }
        if (tamano <= 0) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.VACIO, "El archivo está vacío.");
        }
        if (tamano > tamanoMaximo) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.DEMASIADO_GRANDE,
                    "El archivo pesa " + tamanoLegible(tamano) + "; el máximo es " + tamanoLegible(tamanoMaximo) + ".");
        }
        if (cabecera == null) {
            return porNombre.get();
        }
        Optional<TipoArchivo> porContenido = TipoArchivo.deContenido(cabecera);
        if (porContenido.isEmpty() || porContenido.get().esImagen() != porNombre.get().esImagen()) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.TIPO_NO_PERMITIDO,
                    "El contenido no corresponde a un archivo " + porNombre.get().extension().toUpperCase(Locale.ROOT)
                            + " válido.");
        }
        return porContenido.get();   // p. ej. un PNG guardado como .jpg
    }

    /** "850 B", "12 KB", "1.5 MB" (formato es-PE). */
    public static String tamanoLegible(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        DecimalFormat f = new DecimalFormat("#,##0.#", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-PE")));
        if (bytes < 1024 * 1024) {
            return f.format(Math.round(bytes / 1024.0)) + " KB";
        }
        return f.format(bytes / (1024.0 * 1024.0)) + " MB";
    }

    static byte[] leerCabecera(Path archivo) throws IOException {
        try (InputStream in = Files.newInputStream(archivo)) {
            return in.readNBytes(BYTES_CABECERA);
        }
    }
}
