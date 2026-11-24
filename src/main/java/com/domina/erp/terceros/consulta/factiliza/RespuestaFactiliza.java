package com.domina.erp.terceros.consulta.factiliza;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Envoltorio común de las respuestas de Factiliza. */
@JsonIgnoreProperties(ignoreUnknown = true)
record RespuestaFactiliza<T>(Integer status, Boolean success, String message, T data) {
}
