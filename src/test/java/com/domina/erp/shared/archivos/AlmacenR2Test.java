package com.domina.erp.shared.archivos;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** {@link AlmacenR2} contra un S3 falso en un puerto libre (sin red real). */
class AlmacenR2Test {

    private static final String BUCKET = "domina-test";

    @TempDir
    Path tmp;

    private HttpServer servidor;
    private final Map<String, byte[]> objetos = new ConcurrentHashMap<>();
    private final Map<String, String> tipos = new ConcurrentHashMap<>();
    private final List<String> peticiones = new CopyOnWriteArrayList<>();
    private AlmacenR2 almacen;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", this::atender);
        servidor.start();
        String endpoint = "http://127.0.0.1:" + servidor.getAddress().getPort();
        ConfigR2 config = new ConfigR2("cuenta", "LLAVE", "SECRETO", BUCKET, endpoint);
        almacen = new AlmacenR2(AlmacenR2.crearCliente(config), BUCKET, new ReglasArchivos(1024), tmp.resolve("cache"),
                Clock.fixed(Instant.parse("2026-11-20T15:00:00Z"), ZoneOffset.UTC));
    }

    @AfterEach
    void detener() {
        almacen.close();
        servidor.stop(0);
    }

    private void atender(HttpExchange ex) throws IOException {
        String ruta = ex.getRequestURI().getPath();
        String metodo = ex.getRequestMethod();
        peticiones.add(metodo + " " + ruta);
        byte[] cuerpo = ex.getRequestBody().readAllBytes();
        String prefijo = "/" + BUCKET + "/";
        String clave = ruta.startsWith(prefijo) ? ruta.substring(prefijo.length()) : null;
        switch (metodo) {
            case "PUT" -> {
                objetos.put(clave, cuerpo);
                tipos.put(clave, String.valueOf(ex.getRequestHeaders().getFirst("Content-Type")));
                ex.getResponseHeaders().add("ETag", "\"abc\"");
                ex.sendResponseHeaders(200, -1);
            }
            case "GET" -> {
                byte[] datos = clave == null ? null : objetos.get(clave);
                if (datos == null) {
                    byte[] error = ("<?xml version=\"1.0\" encoding=\"UTF-8\"?><Error><Code>NoSuchKey</Code>"
                            + "<Message>No existe</Message></Error>").getBytes(StandardCharsets.UTF_8);
                    ex.getResponseHeaders().add("Content-Type", "application/xml");
                    ex.sendResponseHeaders(404, error.length);
                    ex.getResponseBody().write(error);
                } else {
                    ex.getResponseHeaders().add("Content-Type", tipos.getOrDefault(clave, "application/octet-stream"));
                    ex.sendResponseHeaders(200, datos.length);
                    ex.getResponseBody().write(datos);
                }
            }
            case "DELETE" -> {
                objetos.remove(clave);
                ex.sendResponseHeaders(204, -1);
            }
            case "HEAD" -> ex.sendResponseHeaders(ruta.equals("/" + BUCKET) || ruta.equals(prefijo) ? 200 : 404, -1);
            default -> ex.sendResponseHeaders(405, -1);
        }
        ex.close();
    }

    @Test
    void subeDescargaYBorraLaClaveCorrecta() throws IOException {
        Path origen = Muestras.escribir(tmp, "Factura 7.pdf", Muestras.pdf());

        ArchivoGuardado g = almacen.guardar(origen, "compras");

        assertThat(g.clave()).matches("compras/2026/11/[0-9a-f-]{36}-factura-7\\.pdf");
        assertThat(peticiones).contains("PUT /" + BUCKET + "/" + g.clave());
        assertThat(objetos.get(g.clave())).isEqualTo(Muestras.pdf());
        assertThat(tipos.get(g.clave())).isEqualTo("application/pdf");

        // Sin caché: lo descarga con GET a una carpeta local y luego reutiliza la copia.
        Files.delete(almacen.enCache(g.clave()));
        Path local = almacen.obtener(g.clave());
        assertThat(local).startsWith(tmp.resolve("cache")).hasBinaryContent(Muestras.pdf());
        assertThat(peticiones).contains("GET /" + BUCKET + "/" + g.clave());
        int antes = peticiones.size();
        almacen.obtener(g.clave());
        assertThat(peticiones).hasSize(antes);

        almacen.eliminar(g.clave());
        assertThat(peticiones).contains("DELETE /" + BUCKET + "/" + g.clave());
        assertThat(objetos).doesNotContainKey(g.clave());
        assertThat(local).doesNotExist();
        assertThatThrownBy(() -> almacen.obtener(g.clave())).isInstanceOf(ArchivoNoEncontradoException.class);
    }

    @Test
    void validaAntesDeSubirYCompruebaDisponibilidad() throws IOException {
        Path exe = Muestras.escribir(tmp, "x.exe", Muestras.pdf());
        assertThatThrownBy(() -> almacen.guardar(exe, "compras")).isInstanceOf(ArchivoNoValidoException.class);
        assertThatThrownBy(() -> almacen.obtener("../fuera.pdf")).isInstanceOf(ArchivoNoValidoException.class);
        assertThat(peticiones).isEmpty();
        assertThat(almacen.disponible()).isTrue();
        servidor.stop(0);
        assertThat(almacen.disponible()).isFalse();
    }
}
