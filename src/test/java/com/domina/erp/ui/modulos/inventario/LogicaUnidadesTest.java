package com.domina.erp.ui.modulos.inventario;

import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.entity.Magnitud;
import com.domina.erp.shared.enums.Estado;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogicaUnidadesTest {

    private static UnidadMedidaResponse u(long id, String s, Magnitud m, String f) {
        return new UnidadMedidaResponse(id, s, s, m, new BigDecimal(f), Estado.ACTIVO);
    }

    @Test
    void equivalenciaYBase() {
        var base = LogicaUnidades.simbolosBase(List.of(u(1, "g", Magnitud.MASA, "1"), u(2, "kg", Magnitud.MASA, "1000")));
        assertEquals("g", base.get(Magnitud.MASA));
        assertEquals("1 kg = 1,000 g", LogicaUnidades.equivalencia("kg", new BigDecimal("1000"), "g"));
        assertEquals("Unidad base", LogicaUnidades.equivalencia("g", BigDecimal.ONE, "g"));
        assertEquals("1 kg = 1,000 (unidad base)", LogicaUnidades.equivalencia("kg", new BigDecimal("1000"), null));
    }

    @Test
    void vistaPreviaExigeFactorPositivo() {
        assertEquals("Escribe el símbolo y el factor para ver la equivalencia.",
                LogicaUnidades.vistaPrevia("kg", BigDecimal.ZERO, "g"));
        assertEquals("1 L = 1,000 mL", LogicaUnidades.vistaPrevia(" L ", new BigDecimal("1000"), "mL"));
    }
}
