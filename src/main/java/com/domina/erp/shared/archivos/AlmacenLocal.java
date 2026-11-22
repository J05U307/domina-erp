package com.domina.erp.shared.archivos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;

/**
 * Archivos en una carpeta local ({@code ${domina.datos}/archivos} o
 * {@code domina.archivos.carpeta}). Crea las subcarpetas de la clave; copia a
 * un temporal y lo mueve, así nunca queda un archivo a medias con la clave
 * final. Toda ruta resuelta se comprueba dentro de la raíz.
 */
public class AlmacenLocal extends AlmacenBase {

    private static final Logger log = LoggerFactory.getLogger(AlmacenLocal.class);
    private static final String TEMPORALES = ".tmp";

    private final Path raiz;

    public AlmacenLocal(Path raiz, ReglasArchivos reglas, Clock reloj) {
        super(reglas, reloj);
        this.raiz = raiz.toAbsolutePath().normalize();
    }

    public AlmacenLocal(Path raiz) {
        this(raiz, ReglasArchivos.porDefecto(), Clock.systemDefaultZone());
    }

    public Path raiz() {
        return raiz;
    }

    @Override
    public String nombre() {
        return "local";
    }

    @Override
    protected void escribir(Path origen, String clave, TipoArchivo tipo, String nombreOriginal) throws IOException {
        Path destino = resolver(clave);
        Files.createDirectories(destino.getParent());
        Path tmp = Files.createTempFile(carpetaTemporal(), "copia-", ".tmp");
        try {
            Files.copy(origen, tmp, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(tmp, destino, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            log.debug("Archivo guardado en el almacén local: {}", clave);
        } finally {
            borrarSilencioso(tmp);
        }
    }

    @Override
    protected Path carpetaTemporal() throws IOException {
        return Files.createDirectories(raiz.resolve(TEMPORALES));
    }

    @Override
    public Path obtener(String clave) {
        Path p = resolver(clave);
        if (!Files.isRegularFile(p)) {
            throw new ArchivoNoEncontradoException(clave);
        }
        return p;
    }

    @Override
    public void eliminar(String clave) {
        try {
            Files.deleteIfExists(resolver(clave));
        } catch (IOException e) {
            throw new AlmacenNoDisponibleException("No se pudo eliminar el archivo " + clave, e);
        }
    }

    @Override
    public boolean disponible() {
        try {
            Files.createDirectories(raiz);
            return Files.isWritable(raiz);
        } catch (IOException | SecurityException e) {
            log.warn("Carpeta de archivos no disponible: {} ({})", raiz, e.getMessage());
            return false;
        }
    }

    /** Clave → ruta dentro de la raíz (formato validado y comprobación final de que no se sale). */
    Path resolver(String clave) {
        ClavesArchivos.validar(clave);
        Path p = raiz.resolve(clave).normalize();
        if (!p.startsWith(raiz) || p.equals(raiz)) {
            throw new ArchivoNoValidoException(ArchivoNoValidoException.CLAVE_INVALIDA, "Clave de archivo inválida.");
        }
        return p;
    }
}
