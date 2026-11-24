package com.domina.erp.terceros.consulta.factiliza;

import com.domina.erp.terceros.consulta.ConsultaNoDisponibleException;
import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Adaptador HTTP contra un servidor local: nunca llama a la API real. */
class FactilizaConsultaIdentidadTest {

    private static final String TOKEN = "token-de-prueba";

    private HttpServer servidor;
    private final AtomicReference<String> autorizacion = new AtomicReference<>();
    private final AtomicReference<String> ruta = new AtomicReference<>();
    private volatile int estado;
    private volatile String cuerpo;
    private volatile long demoraMs;

    private FactilizaConsultaIdentidad adaptador;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/v1", this::responder);
        servidor.start();
        String url = "http://127.0.0.1:" + servidor.getAddress().getPort() + "/v1/";
        adaptador = new FactilizaConsultaIdentidad(url, TOKEN, Duration.ofMillis(500));
    }

    @AfterEach
    void detener() {
        servidor.stop(0);
    }

    private void responder(HttpExchange intercambio) throws IOException {
        autorizacion.set(intercambio.getRequestHeaders().getFirst("Authorization"));
        ruta.set(intercambio.getRequestURI().getPath());
        if (demoraMs > 0) {
            try {
                Thread.sleep(demoraMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        byte[] bytes = cuerpo == null ? new byte[0] : cuerpo.getBytes(StandardCharsets.UTF_8);
        intercambio.getResponseHeaders().add("Content-Type", "application/json");
        try {
            intercambio.sendResponseHeaders(estado, bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                try (OutputStream os = intercambio.getResponseBody()) {
                    os.write(bytes);
                }
            }
        } catch (IOException ignorada) {
            // el cliente ya cortó por timeout
        } finally {
            intercambio.close();
        }
    }

    private void simular(int estado, String cuerpo) {
        this.estado = estado;
        this.cuerpo = cuerpo;
    }

    @Test
    void dni200DevuelvePersonaYEnviaBearer() {
        simular(200, MapeadorFactilizaTest.JSON_DNI);

        Optional<DatosPersona> p = adaptador.porDni("27427864");

        assertTrue(p.isPresent());
        assertEquals("JOSE PEDRO", p.get().nombres());
        assertEquals("Bearer " + TOKEN, autorizacion.get());
        assertEquals("/v1/dni/info/27427864", ruta.get());
    }

    @Test
    void ruc200DevuelveEmpresa() {
        simular(200, MapeadorFactilizaTest.JSON_RUC);

        Optional<DatosEmpresa> e = adaptador.porRuc("20552103816");

        assertEquals("AGROLIGHT PERU S.A.C.", e.orElseThrow().razonSocial());
        assertEquals("/v1/ruc/info/20552103816", ruta.get());
    }

    @Test
    void error400SuccessFalseEsNoDisponible() {
        simular(400, "{\"status\":400,\"success\":false,\"message\":\"Parámetro inválido\"}");

        ConsultaNoDisponibleException e = assertThrows(ConsultaNoDisponibleException.class,
                () -> adaptador.porRuc("20552103816"));
        assertTrue(e.getMessage().contains("400"));
    }

    @Test
    void error400ConMensajeNoEncontradoEsVacio() {
        simular(400, "{\"status\":400,\"success\":false,\"message\":\"DNI no encontrado\"}");

        assertTrue(adaptador.porDni("12345678").isEmpty());
    }

    @Test
    void success200FalseEsNoDisponible() {
        simular(200, "{\"status\":500,\"success\":false,\"message\":\"Error interno\"}");

        assertThrows(ConsultaNoDisponibleException.class, () -> adaptador.porDni("12345678"));
    }

    @Test
    void error401EsTokenInvalidoSinExponerElToken() {
        simular(401, "{\"message\":\"Unauthorized\"}");

        ConsultaNoDisponibleException e = assertThrows(ConsultaNoDisponibleException.class,
                () -> adaptador.porDni("12345678"));
        assertTrue(e.getMessage().contains("Token"));
        assertFalse(e.getMessage().contains(TOKEN));
    }

    @Test
    void error404EsNoEncontrado() {
        simular(404, "");

        assertTrue(adaptador.porRuc("20131312955").isEmpty());
    }

    @Test
    void error429EsLimiteAgotado() {
        simular(429, "{\"message\":\"Too Many Requests\"}");

        ConsultaNoDisponibleException e = assertThrows(ConsultaNoDisponibleException.class,
                () -> adaptador.porDni("12345678"));
        assertTrue(e.getMessage().contains("Límite"));
    }

    @Test
    void timeoutEsNoDisponible() {
        simular(200, MapeadorFactilizaTest.JSON_DNI);
        demoraMs = 1500;

        assertThrows(ConsultaNoDisponibleException.class, () -> adaptador.porDni("27427864"));
    }

    @Test
    void servidorCaidoEsNoDisponible() {
        servidor.stop(0);

        assertThrows(ConsultaNoDisponibleException.class, () -> adaptador.porDni("27427864"));
    }
}
