package com.domina.erp.terceros.consulta;

import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;

import java.util.Optional;

/**
 * Puerto de consulta de documentos de identidad. {@link Optional#empty()} indica
 * que el documento no existe; los fallos técnicos lanzan {@link ConsultaNoDisponibleException}.
 */
public interface ConsultaIdentidad {

    Optional<DatosPersona> porDni(String dni);

    Optional<DatosEmpresa> porRuc(String ruc);

    boolean disponible();
}
