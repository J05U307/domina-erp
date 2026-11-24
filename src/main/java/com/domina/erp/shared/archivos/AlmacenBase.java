package com.domina.erp.shared.archivos;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Lógica común de los almacenes: valida tipo y tamaño, arma la clave y, si
 * llega un flujo, lo vuelca a un temporal (cortando al pasar el máximo) antes
 * de entregarlo a {@link #escribir}.
 */
abstract class AlmacenBase implements AlmacenArchivos {

    private final ReglasArchivos reglas;
    private final Clock reloj;

    AlmacenBase(ReglasArchivos reglas, Clock reloj) {
        this.reglas = Objects.requireNonNull(reglas);
        this.reloj = Objects.requireNonNull(reloj);
    }

    /** Copia {@code origen} (ya validado) a {@code clave}. */
    protected abstract void escribir(Path origen, String clave, TipoArchivo tipo, String nombreOriginal) throws IOException;

    /** Carpeta para temporales del volcado de flujos. */
    protected abstract Path carpetaTemporal() throws IOException;

    @Override
    public ReglasArchivos reglas() {
        return reglas;
    }

    @Override
    public final ArchivoGuardado guardar(Path origen, String carpeta) {
        Objects.requireNonNull(origen, "origen");
        TipoArchivo tipo = reglas.validar(origen);
        String nombre = String.valueOf(origen.getFileName());
        return guardarValidado(origen, nombre, tipo, carpeta);
    }

    @Override
    public final ArchivoGuardado guardar(InputStream datos, String nombreOriginal, String carpeta) {
        Objects.requireNonNull(datos, "datos");
        reglas.validar(nombreOriginal, 1, null);   // tipo por extensión antes de leer nada
        ClavesArchivos.carpetaValida(carpeta);
        Path tmp = null;
        try {
            tmp = Files.createTempFile(carpetaTemporal(), "subida-", ".tmp");
            long copiados = copiarConLimite(datos, tmp, reglas.tamanoMaximo());
            TipoArchivo tipo = reglas.validar(nombreOriginal, copiados, ReglasArchivos.leerCabecera(tmp));
            return guardarValidado(tmp, nombreOriginal, tipo, carpeta);
        } catch (IOException e) {
            throw new AlmacenNoDisponibleException("No se pudo guardar el archivo " + nombreOriginal, e);
        } finally {
            borrarSilencioso(tmp);
        }
    }

    private ArchivoGuardado guardarValidado(Path origen, String nombre, TipoArchivo tipo, String carpeta) {
        String clave = ClavesArchivos.nueva(carpeta, nombre, tipo, LocalDate.now(reloj), UUID.randomUUID());
        try {
            long tamano = Files.size(origen);
            escribir(origen, clave, tipo, nombre);
            return new ArchivoGuardado(clave, nombre, tamano, tipo.mime());
        } catch (IOException e) {
            throw new AlmacenNoDisponibleException("No se pudo guardar el archivo " + nombre, e);
        }
    }

    /** Copia hasta {@code maximo + 1} bytes: si llega a pasarse, la validación lo rechaza sin leer todo. */
    private static long copiarConLimite(InputStream in, Path destino, long maximo) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long total = 0;
        try (OutputStream out = Files.newOutputStream(destino)) {
            int n;
            while ((n = in.read(buffer)) > 0) {
                total += n;
                out.write(buffer, 0, n);
                if (total > maximo) {
                    break;
                }
            }
        }
        return total;
    }

    static void borrarSilencioso(Path p) {
        if (p != null) {
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignorado) {
                // temporal: se limpia en el próximo arranque o por el sistema
            }
        }
    }
}
