package com.domina.erp.shared.archivos;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Contenidos mínimos con la firma correcta de cada formato. */
final class Muestras {

    private Muestras() {
    }

    static byte[] pdf() {
        return "%PDF-1.4\n%prueba\n".getBytes();
    }

    static byte[] png() {
        byte[] b = new byte[64];
        byte[] firma = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(firma, 0, b, 0, firma.length);
        return b;
    }

    static byte[] jpeg() {
        byte[] b = new byte[32];
        b[0] = (byte) 0xFF;
        b[1] = (byte) 0xD8;
        b[2] = (byte) 0xFF;
        return b;
    }

    static byte[] grande(int bytes) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(pdf());
        byte[] relleno = new byte[Math.max(0, bytes - pdf().length)];
        Arrays.fill(relleno, (byte) 'x');
        out.writeBytes(relleno);
        return out.toByteArray();
    }

    static Path escribir(Path dir, String nombre, byte[] contenido) throws IOException {
        Path p = dir.resolve(nombre);
        Files.write(p, contenido);
        return p;
    }
}
