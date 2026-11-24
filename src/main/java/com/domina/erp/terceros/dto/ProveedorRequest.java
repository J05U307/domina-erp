package com.domina.erp.terceros.dto;

import com.domina.erp.terceros.entity.TipoDocumento;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Sirve para crear y actualizar. Documento único y "número exige tipo" los valida ProveedorService. */
public record ProveedorRequest(
        TipoDocumento tipoDocumento,

        @Size(max = 20, message = "El número de documento no debe superar 20 caracteres")
        String numeroDocumento,

        @NotBlank(message = "El nombre o razón social es obligatorio")
        @Size(max = 150, message = "El nombre o razón social no debe superar 150 caracteres")
        String nombreRazonSocial,

        @Size(max = 20, message = "El teléfono no debe superar 20 caracteres")
        String telefono,

        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 150, message = "El correo no debe superar 150 caracteres")
        String correo) {
}
