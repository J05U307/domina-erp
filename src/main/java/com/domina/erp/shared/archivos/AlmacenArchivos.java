package com.domina.erp.shared.archivos;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Puerto para guardar adjuntos (fotos y PDF de comprobantes). La BD solo
 * guarda la {@link ArchivoGuardado#clave() clave}; el contenido vive aquí.
 *
 * <ul>
 *   <li>{@link AlmacenLocal}: carpeta {@code ${domina.datos}/archivos} (hoy, una sola caja).</li>
 *   <li>{@link AlmacenR2}: Cloudflare R2 (API S3) para cuando la BD pase a Supabase con varias cajas.</li>
 * </ul>
 * Se elige con {@code domina.archivos.almacen=local|r2} ({@link AlmacenArchivosConfig}).
 * Los métodos hacen E/S: llamarlos fuera del hilo de UI ({@code Tareas}).
 *
 * <pre>{@code
 * ArchivoGuardado g = almacen.guardar(path, "compras");
 * compra.setClaveComprobante(g.clave());
 * Path local = almacen.obtener(g.clave());   // para el VisorDocumento
 * }</pre>
 */
public interface AlmacenArchivos {

    /**
     * Copia un archivo del disco al almacén.
     *
     * @param carpeta carpeta lógica ({@code "compras"}, {@code "ventas/tickets"})
     * @throws ArchivoNoValidoException tipo no permitido, vacío o demasiado grande
     * @throws AlmacenNoDisponibleException fallo de disco o de red
     */
    ArchivoGuardado guardar(Path origen, String carpeta);

    /** Igual que {@link #guardar(Path, String)} desde un flujo; {@code nombreOriginal} decide la extensión. */
    ArchivoGuardado guardar(InputStream datos, String nombreOriginal, String carpeta);

    /**
     * Ruta local legible del archivo. En R2 lo descarga a una caché local
     * temporal la primera vez.
     *
     * @throws ArchivoNoEncontradoException si la clave no existe
     */
    Path obtener(String clave);

    /** Flujo del contenido (el que lo pide lo cierra). */
    default InputStream abrir(String clave) {
        try {
            return Files.newInputStream(obtener(clave));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Borra el archivo; no falla si ya no existía. */
    void eliminar(String clave);

    /** ¿Se puede usar ahora? (carpeta escribible / bucket accesible). */
    boolean disponible();

    /** Reglas de tipo y tamaño que aplica (para validar también en la UI). */
    ReglasArchivos reglas();

    /** "local" o "r2" (para logs y diagnóstico). */
    String nombre();
}
