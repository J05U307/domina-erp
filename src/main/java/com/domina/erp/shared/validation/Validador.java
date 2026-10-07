package com.domina.erp.shared.validation;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.ValidacionException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class Validador {

    private final Validator validator;

    public Validador(Validator validator) {
        this.validator = validator;
    }

    public <T> void validar(T request) {
        validar(request, new Class<?>[0]);
    }

    public <T> void validar(T request, Class<?>... grupos) {
        if (request == null) {
            throw new ValidacionException("La solicitud es obligatoria");
        }
        Set<ConstraintViolation<T>> violaciones = validator.validate(request, grupos);
        if (!violaciones.isEmpty()) {
            List<DetalleError> detalles = violaciones.stream()
                    .map(v -> new DetalleError(v.getPropertyPath().toString(), v.getMessage()))
                    .toList();
            throw new ValidacionException("Datos de entrada inválidos", detalles);
        }
    }
}
