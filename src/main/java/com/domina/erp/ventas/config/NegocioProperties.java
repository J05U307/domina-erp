package com.domina.erp.ventas.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Datos del negocio para la cabecera del ticket ({@code domina.negocio.*}). Se reemplazan en
 * {@code config/local.properties}; no requieren migración.
 */
@ConfigurationProperties(prefix = "domina.negocio")
public record NegocioProperties(
        @DefaultValue("Domina Café de Especialidad") String nombre,
        @DefaultValue("") String ruc,
        @DefaultValue("") String direccion,
        @DefaultValue("") String telefono,
        @DefaultValue("¡Gracias por tu visita!") String mensajePie) {
}
