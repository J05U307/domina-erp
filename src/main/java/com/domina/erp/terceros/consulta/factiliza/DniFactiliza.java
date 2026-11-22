package com.domina.erp.terceros.consulta.factiliza;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Campos de {@code GET /dni/info/{dni}} que usa el sistema. */
@JsonIgnoreProperties(ignoreUnknown = true)
record DniFactiliza(String numero,
                    String nombres,
                    @JsonProperty("apellido_paterno") String apellidoPaterno,
                    @JsonProperty("apellido_materno") String apellidoMaterno) {
}
