package com.domina.erp.shared.archivos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlmacenLocalTest {

    @TempDir
    Path tmp;

    private AlmacenLocal almacen(long maximo) {
        Clock reloj = Clock.fixed(Instant.parse("2026-11-20T15:00:00Z"), ZoneId.of("America/Lima"));
        return new AlmacenLocal(tmp.resolve("archivos"), new ReglasArchivos(maximo), reloj);
    }

    @Test
    void guardaObtieneYEliminaDesdeRuta() throws IOException {
        AlmacenLocal a = almacen(1024);
        Path origen = Muestras.escribir(tmp, "Factura 001.pdf", Muestras.pdf());

        ArchivoGuardado g = a.guardar(origen, "compras");

        assertThat(g.clave()).matches("compras/2026/11/[0-9a-f-]{36}-factura-001\\.pdf");
        assertThat(g.nombreOriginal()).isEqualTo("Factura 001.pdf");
        assertThat(g.tamano()).isEqualTo(Muestras.pdf().length);
        assertThat(g.tipoMime()).isEqualTo("application/pdf");
        Path guardado = a.obtener(g.clave());
        assertThat(guardado).startsWith(a.raiz()).hasBinaryContent(Muestras.pdf());
        try (InputStream in = a.abrir(g.clave())) {
            assertThat(in.readAllBytes()).isEqualTo(Muestras.pdf());
        }
        assertThat(a.disponible()).isTrue();
        assertThat(a.nombre()).isEqualTo("local");

        a.eliminar(g.clave());
        assertThat(guardado).doesNotExist();
        a.eliminar(g.clave());   // idempotente
        assertThatThrownBy(() -> a.obtener(g.clave())).isInstanceOf(ArchivoNoEncontradoException.class);
        assertThat(origen).exists();   // el original no se toca
    }

    @Test
    void guardaDesdeFlujoConNombresUnicos() {
        AlmacenLocal a = almacen(1024);
        ArchivoGuardado uno = a.guardar(new ByteArrayInputStream(Muestras.png()), "foto.png", "compras");
        ArchivoGuardado dos = a.guardar(new ByteArrayInputStream(Muestras.png()), "foto.png", "compras");
        assertThat(uno.clave()).isNotEqualTo(dos.clave());
        assertThat(uno.tipoMime()).isEqualTo("image/png");
        assertThat(a.obtener(uno.clave())).hasBinaryContent(Muestras.png());
        assertThat(a.obtener(dos.clave())).exists();
    }

    @Test
    void rechazaTiposYTamanos() throws IOException {
        AlmacenLocal a = almacen(100);
        Path exe = Muestras.escribir(tmp, "programa.exe", Muestras.pdf());
        assertThatThrownBy(() -> a.guardar(exe, "compras"))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.TIPO_NO_PERMITIDO);
        Path falso = Muestras.escribir(tmp, "falso.pdf", "no soy pdf".getBytes());
        assertThatThrownBy(() -> a.guardar(falso, "compras"))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.TIPO_NO_PERMITIDO);
        Path grande = Muestras.escribir(tmp, "grande.pdf", Muestras.grande(101));
        assertThatThrownBy(() -> a.guardar(grande, "compras"))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.DEMASIADO_GRANDE);
        assertThatThrownBy(() -> a.guardar(new ByteArrayInputStream(Muestras.grande(5000)), "g.pdf", "compras"))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.DEMASIADO_GRANDE);
        Path vacio = Muestras.escribir(tmp, "vacio.pdf", new byte[0]);
        assertThatThrownBy(() -> a.guardar(vacio, "compras"))
                .extracting("codigo").isEqualTo(ArchivoNoValidoException.VACIO);
        // No quedan restos en la carpeta (ni archivos ni temporales).
        try (var s = Files.walk(a.raiz())) {
            assertThat(s.filter(Files::isRegularFile).toList()).isEmpty();
        }
    }

    @Test
    void impidePathTraversal() throws IOException {
        AlmacenLocal a = almacen(1024);
        Files.writeString(tmp.resolve("secreto.pdf"), "%PDF secreto");
        Path origen = Muestras.escribir(tmp, "a.pdf", Muestras.pdf());
        assertThatThrownBy(() -> a.obtener("../secreto.pdf")).isInstanceOf(ArchivoNoValidoException.class);
        assertThatThrownBy(() -> a.obtener("compras/../../secreto.pdf")).isInstanceOf(ArchivoNoValidoException.class);
        assertThatThrownBy(() -> a.eliminar("../secreto.pdf")).isInstanceOf(ArchivoNoValidoException.class);
        assertThatThrownBy(() -> a.guardar(origen, "../fuera")).isInstanceOf(ArchivoNoValidoException.class);
        assertThat(tmp.resolve("secreto.pdf")).exists();
        // Nombre malicioso: se sanea y queda dentro de la carpeta.
        ArchivoGuardado g = a.guardar(new ByteArrayInputStream(Muestras.pdf()), "../../x/../evil.pdf", "compras");
        assertThat(a.obtener(g.clave())).startsWith(a.raiz().resolve("compras"));
    }

    @Test
    void configCaeALocalSiR2NoTieneCredenciales() {
        AlmacenArchivos a = AlmacenArchivosConfig.crear("r2", tmp.resolve("loc"), tmp.resolve("cache"),
                ReglasArchivos.porDefecto(), new ConfigR2("", "", "", "", ""), Clock.systemUTC());
        assertThat(a).isInstanceOf(AlmacenLocal.class);
        assertThat(AlmacenArchivosConfig.crear("local", tmp.resolve("loc"), tmp.resolve("cache"),
                ReglasArchivos.porDefecto(), new ConfigR2("", "", "", "", ""), Clock.systemUTC()).nombre()).isEqualTo("local");
        AlmacenArchivos r2 = AlmacenArchivosConfig.crear("R2", tmp.resolve("loc"), tmp.resolve("cache"),
                ReglasArchivos.porDefecto(), new ConfigR2("cuenta", "id", "secreto", "bucket", ""), Clock.systemUTC());
        assertThat(r2).isInstanceOf(AlmacenR2.class);
        ((AlmacenR2) r2).close();
    }
}
