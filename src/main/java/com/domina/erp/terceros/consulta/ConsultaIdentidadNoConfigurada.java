package com.domina.erp.terceros.consulta;

import com.domina.erp.terceros.consulta.dominio.DatosEmpresa;
import com.domina.erp.terceros.consulta.dominio.DatosPersona;

import java.util.Optional;

/** Null Object: sin token configurado la consulta no está disponible y la UI sigue a mano. */
public class ConsultaIdentidadNoConfigurada implements ConsultaIdentidad {

    @Override
    public Optional<DatosPersona> porDni(String dni) {
        throw new ConsultaNoDisponibleException("Consulta RENIEC/SUNAT no configurada");
    }

    @Override
    public Optional<DatosEmpresa> porRuc(String ruc) {
        throw new ConsultaNoDisponibleException("Consulta RENIEC/SUNAT no configurada");
    }

    @Override
    public boolean disponible() {
        return false;
    }
}
