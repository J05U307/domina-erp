package com.domina.erp.ui.modulos.ventas;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * Archivo local {@code ${domina.datos}/pos/venta-en-curso.json} con el
 * {@link RespaldoVenta} de esta PC. Escribe en un temporal y lo mueve (así un
 * corte a medias no deja un JSON roto). Seguro entre hilos: cada escritura
 * lleva un número creciente y una escritura vieja que llega tarde se ignora,
 * igual que un {@link #borrar} posterior gana a escrituras anteriores.
 *
 * <p>Se llama desde hilos de fondo ({@code Tareas}); nunca lanza: los fallos
 * se registran en el log (el respaldo es una ayuda, no debe cortar la venta).</p>
 */
public final class ArchivoVentaEnCurso {

    private static final Logger log = LoggerFactory.getLogger(ArchivoVentaEnCurso.class);
    public static final String CARPETA = "pos";
    public static final String NOMBRE = "venta-en-curso.json";

    private final Path archivo;
    private long ultimaOrden = -1;

    public ArchivoVentaEnCurso(Path archivo) {
        this.archivo = archivo;
    }

    /** Archivo dentro de la carpeta de datos ({@code domina.datos}). */
    public static ArchivoVentaEnCurso enCarpetaDatos(Path datos) {
        return new ArchivoVentaEnCurso(datos.resolve(CARPETA).resolve(NOMBRE));
    }

    public Path ruta() {
        return archivo;
    }

    /** Guarda el JSON si {@code orden} es más nueva que la última operación aplicada. */
    public synchronized void guardar(long orden, String json) {
        if (orden <= ultimaOrden) {
            return;
        }
        ultimaOrden = orden;
        try {
            Files.createDirectories(archivo.getParent());
            Path tmp = archivo.resolveSibling(NOMBRE + ".tmp");
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, archivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, archivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException ex) {
            log.warn("No se pudo guardar el respaldo de la venta en curso en {}", archivo, ex);
        }
    }

    /** Borra el respaldo si {@code orden} es más nueva que la última operación aplicada. */
    public synchronized void borrar(long orden) {
        if (orden <= ultimaOrden) {
            return;
        }
        ultimaOrden = orden;
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException | RuntimeException ex) {
            log.warn("No se pudo borrar el respaldo de la venta en curso {}", archivo, ex);
        }
    }

    /** Respaldo guardado y con al menos una línea; vacío si no hay, está dañado o vacío. */
    public synchronized Optional<RespaldoVenta> leer() {
        if (!Files.isRegularFile(archivo)) {
            return Optional.empty();
        }
        try {
            return RespaldoVenta.deJson(Files.readString(archivo, StandardCharsets.UTF_8)).filter(r -> !r.vacio());
        } catch (IOException | RuntimeException ex) {
            log.warn("No se pudo leer el respaldo de la venta en curso {}", archivo, ex);
            return Optional.empty();
        }
    }
}
