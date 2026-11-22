package com.domina.erp.terceros.consulta;

import com.domina.erp.terceros.consulta.factiliza.FactilizaConsultaIdentidad;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/** Elige la implementación de {@link ConsultaIdentidad} según haya o no token de Factiliza. */
@Configuration
public class ConsultaConfig {

    private static final Logger log = LoggerFactory.getLogger(ConsultaConfig.class);
    private static final int MAXIMO_EN_CACHE = 500;

    @Bean
    public ConsultaIdentidad consultaIdentidad(
            @Value("${domina.consulta.factiliza.token:}") String token,
            @Value("${domina.consulta.factiliza.url:https://api.factiliza.com/v1}") String url,
            @Value("${domina.consulta.factiliza.timeout:5s}") Duration timeout,
            @Value("${domina.consulta.cache-minutos:60}") long cacheMinutos) {
        if (token == null || token.isBlank()) {
            log.info("Consulta RENIEC/SUNAT no configurada (defina FACTILIZA_TOKEN o config/local.properties)");
            return new ConsultaIdentidadNoConfigurada();
        }
        log.info("Consulta RENIEC/SUNAT activa con Factiliza ({})", url);
        ConsultaIdentidad factiliza = new FactilizaConsultaIdentidad(url, token.trim(), timeout);
        if (cacheMinutos <= 0) {
            return factiliza;
        }
        return new ConsultaIdentidadConCache(factiliza, Duration.ofMinutes(cacheMinutos), MAXIMO_EN_CACHE, Clock.systemUTC());
    }
}
