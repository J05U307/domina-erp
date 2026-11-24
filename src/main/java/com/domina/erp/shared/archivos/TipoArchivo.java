package com.domina.erp.shared.archivos;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Tipos de archivo que se aceptan como adjunto (comprobantes, fotos de
 * facturas). Solo los que el {@code VisorDocumento} sabe mostrar: PDF (con
 * PDFBox) y PNG/JPEG (con {@code javafx.scene.image.Image}). WEBP queda fuera
 * porque JavaFX no lo decodifica sin librerías nativas extra.
 */
public enum TipoArchivo {

    PDF("application/pdf", "pdf", Set.of("pdf")),
    PNG("image/png", "png", Set.of("png")),
    JPEG("image/jpeg", "jpg", Set.of("jpg", "jpeg"));

    private final String mime;
    private final String extension;
    private final Set<String> extensiones;

    TipoArchivo(String mime, String extension, Set<String> extensiones) {
        this.mime = mime;
        this.extension = extension;
        this.extensiones = extensiones;
    }

    public String mime() {
        return mime;
    }

    /** Extensión canónica (sin punto) con la que se guarda. */
    public String extension() {
        return extension;
    }

    public boolean esImagen() {
        return this != PDF;
    }

    /** Tipo según la extensión del nombre ({@code "Factura.PDF"} → PDF). */
    public static Optional<TipoArchivo> deNombre(String nombre) {
        if (nombre == null) {
            return Optional.empty();
        }
        int punto = nombre.lastIndexOf('.');
        if (punto < 0 || punto == nombre.length() - 1) {
            return Optional.empty();
        }
        String ext = nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
        for (TipoArchivo t : values()) {
            if (t.extensiones.contains(ext)) {
                return Optional.of(t);
            }
        }
        return Optional.empty();
    }

    /** Tipo según los primeros bytes del contenido (firma del formato). */
    public static Optional<TipoArchivo> deContenido(byte[] cabecera) {
        if (cabecera == null) {
            return Optional.empty();
        }
        if (empieza(cabecera, 0x25, 0x50, 0x44, 0x46)) {   // %PDF
            return Optional.of(PDF);
        }
        if (empieza(cabecera, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {
            return Optional.of(PNG);
        }
        if (empieza(cabecera, 0xFF, 0xD8, 0xFF)) {
            return Optional.of(JPEG);
        }
        return Optional.empty();
    }

    /** Texto para mensajes: "PDF, PNG o JPG". */
    public static String listaLegible() {
        return "PDF, PNG o JPG";
    }

    private static boolean empieza(byte[] datos, int... firma) {
        if (datos.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if ((datos[i] & 0xFF) != firma[i]) {
                return false;
            }
        }
        return true;
    }
}
