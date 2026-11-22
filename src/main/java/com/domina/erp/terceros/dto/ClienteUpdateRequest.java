package com.domina.erp.terceros.dto;

import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Las reglas condicionales (PERSONA exige nombres y apellidos; EMPRESA exige
 * razón social; número de documento exige tipo; documento único) las valida
 * ClienteService.
 */
public record ClienteUpdateRequest(
        @NotNull(message = "El tipo de cliente es obligatorio")
        TipoCliente tipoCliente,

        TipoDocumento tipoDocumento,

        @Size(max = 20, message = "El número de documento no debe superar 20 caracteres")
        String numeroDocumento,

        @Size(max = 100, message = "Los nombres no deben superar 100 caracteres")
        String nombres,

        @Size(max = 100, message = "Los apellidos no deben superar 100 caracteres")
        String apellidos,

        @Size(max = 150, message = "La razón social no debe superar 150 caracteres")
        String razonSocial,

        @Size(max = 20, message = "El teléfono no debe superar 20 caracteres")
        String telefono,

        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 150, message = "El correo no debe superar 150 caracteres")
        String correo) {
}
