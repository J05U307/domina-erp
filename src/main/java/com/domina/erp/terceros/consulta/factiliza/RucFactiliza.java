package com.domina.erp.terceros.consulta.factiliza;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Campos de {@code GET /ruc/info/{ruc}} que usa el sistema. */
@JsonIgnoreProperties(ignoreUnknown = true)
record RucFactiliza(String numero,
                    @JsonProperty("nombre_o_razon_social") String nombreORazonSocial,
                    String estado,
                    String condicion,
                    String direccion,
                    @JsonProperty("direccion_completa") String direccionCompleta) {
}
