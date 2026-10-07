package com.domina.erp.ui.comun;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogosTest {

    @Test
    void construirMensajeIncluyeMensajeYDetalles() {
        NegocioException ex = new ValidacionException(
                "Datos inválidos",
                List.of(new DetalleError("nombre", "obligatorio"),
                        new DetalleError("precio", "debe ser positivo")));

        String mensaje = Dialogos.construirMensaje(ex);

        assertTrue(mensaje.contains("Datos inválidos"));
        assertTrue(mensaje.contains("nombre"));
        assertTrue(mensaje.contains("obligatorio"));
        assertTrue(mensaje.contains("precio"));
        assertTrue(mensaje.contains("debe ser positivo"));
    }
}
