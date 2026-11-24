package com.domina.erp.ventas.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({NegocioProperties.class, TicketProperties.class})
public class VentasConfig {
}
