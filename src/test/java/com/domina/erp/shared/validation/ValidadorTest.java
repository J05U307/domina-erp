package com.domina.erp.shared.validation;

import com.domina.erp.shared.exception.ValidacionException;
import jakarta.validation.Validation;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorTest {

    private final Validador validador =
            new Validador(Validation.buildDefaultValidatorFactory().getValidator());

    record Solicitud(@NotBlank(message = "El nombre es obligatorio") String nombre) {
    }

    @Test
    void lanzaValidacionExceptionConDetallePorCampo() {
        ValidacionException ex = assertThrows(ValidacionException.class,
                () -> validador.validar(new Solicitud("")));

        assertEquals("VALIDACION", ex.getCodigo());
        assertEquals(1, ex.getDetalles().size());
        assertEquals("nombre", ex.getDetalles().get(0).campo());
        assertEquals("El nombre es obligatorio", ex.getDetalles().get(0).mensaje());
    }

    @Test
    void noLanzaCuandoLaSolicitudEsValida() {
        assertDoesNotThrow(() -> validador.validar(new Solicitud("Domina")));
    }

    @Test
    void lanzaCuandoLaSolicitudEsNula() {
        assertThrows(ValidacionException.class, () -> validador.validar(null));
    }
}
