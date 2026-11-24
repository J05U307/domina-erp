package com.domina.erp.terceros.consulta.factiliza;

import com.domina.erp.terceros.consulta.ConsultaIdentidad;
import com.domina.erp.terceros.consulta.ConsultaNoDisponibleException;
import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Adaptador de {@link ConsultaIdentidad} sobre la API de Factiliza
 * ({@code GET /dni/info/{dni}} y {@code GET /ruc/info/{ruc}}, autenticación Bearer).
 * El token nunca se escribe en el log.
 */
public class FactilizaConsultaIdentidad implements ConsultaIdentidad {

    private static final Logger log = LoggerFactory.getLogger(FactilizaConsultaIdentidad.class);

    private final String baseUrl;
    private final String token;
    private final Duration timeout;
    private final HttpClient httpClient;
    private final JsonMapper jsonMapper;

    public FactilizaConsultaIdentidad(String baseUrl, String token, Duration timeout) {
        this.baseUrl = quitarBarraFinal(baseUrl);
        this.token = token;
        this.timeout = timeout;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.jsonMapper = JsonMapper.builder()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
    }

    @Override
    public boolean disponible() {
        return true;
    }

    @Override
    public Optional<DatosPersona> porDni(String dni) {
        return consultar("/dni/info/", dni, DniFactiliza.class, MapeadorFactiliza::aPersona);
    }

    @Override
    public Optional<DatosEmpresa> porRuc(String ruc) {
        return consultar("/ruc/info/", ruc, RucFactiliza.class, MapeadorFactiliza::aEmpresa);
    }

    private <D, R> Optional<R> consultar(String ruta, String numero, Class<D> tipoDatos,
                                         BiFunction<D, String, R> mapear) {
        HttpRequest peticion = HttpRequest.newBuilder(URI.create(baseUrl + ruta + numero))
                .timeout(timeout)
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> respuesta;
        try {
            respuesta = httpClient.send(peticion, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new ConsultaNoDisponibleException("Tiempo de espera agotado al consultar Factiliza", e);
        } catch (IOException e) {
            throw new ConsultaNoDisponibleException("No se pudo conectar con Factiliza: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConsultaNoDisponibleException("Consulta a Factiliza interrumpida", e);
        }

        int codigo = respuesta.statusCode();
        RespuestaFactiliza<D> cuerpo = leer(respuesta.body(), tipoDatos);
        String mensaje = cuerpo == null ? null : MapeadorFactiliza.limpiar(cuerpo.message());
        log.debug("Factiliza {}{} → HTTP {}", ruta, numero, codigo);

        if (codigo == 401 || codigo == 403) {
            throw new ConsultaNoDisponibleException("Token de Factiliza inválido o sin permisos (HTTP " + codigo + ")");
        }
        if (codigo == 429) {
            throw new ConsultaNoDisponibleException("Límite de consultas de Factiliza agotado (HTTP 429)");
        }
        if (codigo == 404 || esNoEncontrado(mensaje)) {
            return Optional.empty();
        }
        if (codigo != 200 || cuerpo == null || !Boolean.TRUE.equals(cuerpo.success())) {
            throw new ConsultaNoDisponibleException("Factiliza respondió HTTP " + codigo
                    + (mensaje == null ? "" : ": " + mensaje));
        }
        if (cuerpo.data() == null) {
            return Optional.empty();
        }
        return Optional.of(mapear.apply(cuerpo.data(), numero));
    }

    private <D> RespuestaFactiliza<D> leer(String json, Class<D> tipoDatos) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            JavaType tipo = jsonMapper.getTypeFactory().constructParametricType(RespuestaFactiliza.class, tipoDatos);
            return jsonMapper.readValue(json, tipo);
        } catch (JacksonException e) {
            log.debug("Respuesta de Factiliza no es JSON válido: {}", e.getOriginalMessage());
            return null;
        }
    }

    private static boolean esNoEncontrado(String mensaje) {
        if (mensaje == null) {
            return false;
        }
        String m = mensaje.toLowerCase(Locale.ROOT);
        return m.contains("no encontrado") || m.contains("no se encontr") || m.contains("not found")
                || m.contains("no existe");
    }

    private static String quitarBarraFinal(String url) {
        String limpio = url == null ? "" : url.trim();
        return limpio.endsWith("/") ? limpio.substring(0, limpio.length() - 1) : limpio;
    }
}
