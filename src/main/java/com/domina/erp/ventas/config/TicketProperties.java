package com.domina.erp.ventas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Formato del ticket ({@code domina.ticket.ancho-mm}): 80 (por defecto) o 58 mm. */
@ConfigurationProperties(prefix = "domina.ticket")
public record TicketProperties(@DefaultValue("80") int anchoMm) {

    public TicketProperties {
        if (anchoMm != 58 && anchoMm != 80) {
            throw new IllegalArgumentException("domina.ticket.ancho-mm debe ser 58 u 80 (valor: " + anchoMm + ")");
        }
    }
}
