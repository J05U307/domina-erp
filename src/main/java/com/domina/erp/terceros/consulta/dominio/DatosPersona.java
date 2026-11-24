package com.domina.erp.terceros.consulta.dominio;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Datos de una persona natural según RENIEC (independiente del proveedor de la consulta). */
public record DatosPersona(String dni, String nombres, String apellidoPaterno, String apellidoMaterno) {

    /** Apellido paterno y materno separados por un espacio, omitiendo los que falten. */
    public String apellidos() {
        return Stream.of(apellidoPaterno, apellidoMaterno)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(" "));
    }
}
