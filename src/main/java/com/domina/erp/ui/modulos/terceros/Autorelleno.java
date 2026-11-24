package com.domina.erp.ui.modulos.terceros;

import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.Toasts;

import java.util.HashMap;
import java.util.Map;

/**
 * Rellena campos con datos de RENIEC/SUNAT sin pisar lo que el usuario escribió a mano: un campo se
 * rellena si está vacío o si su valor vino de una consulta anterior. Si algo quedó sin cambiar se avisa
 * con un toast y la acción «Usar datos de …» que lo reemplaza todo.
 */
final class Autorelleno {

    private final Map<CampoFormulario<String>, String> deConsulta = new HashMap<>();

    /** {@code nuevos} en orden de aparición; los valores vacíos se ignoran. */
    void aplicar(String origen, Map<CampoFormulario<String>, String> nuevos) {
        boolean conflicto = false;
        for (Map.Entry<CampoFormulario<String>, String> e : nuevos.entrySet()) {
            CampoFormulario<String> c = e.getKey();
            String nuevo = e.getValue();
            if (nuevo == null || nuevo.isBlank()) {
                continue;
            }
            if (LogicaTerceros.puedeRellenar(c.getValor(), deConsulta.get(c))) {
                poner(c, nuevo);
            } else if (!nuevo.trim().equalsIgnoreCase(c.getValor().trim())) {
                conflicto = true;
            }
        }
        if (conflicto) {
            Toasts.info("Se conservó lo que escribiste a mano.")
                    .accion("Usar datos de " + origen, () -> nuevos.forEach((c, v) -> {
                        if (v != null && !v.isBlank()) {
                            poner(c, v);
                        }
                    }));
        }
    }

    private void poner(CampoFormulario<String> c, String valor) {
        c.setValor(valor.trim());
        deConsulta.put(c, valor.trim());
    }
}
