package com.domina.erp.ui.comun;

import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.NegocioException;

import javax.swing.JOptionPane;
import java.awt.Component;

public final class Dialogos {

    private Dialogos() {
    }

    public static void mostrarError(Component padre, NegocioException ex) {
        JOptionPane.showMessageDialog(
                padre,
                construirMensaje(ex),
                "No se pudo completar",
                JOptionPane.WARNING_MESSAGE);
    }

    public static String construirMensaje(NegocioException ex) {
        StringBuilder sb = new StringBuilder(
                ex.getMessage() == null ? "Error de negocio" : ex.getMessage());
        for (DetalleError detalle : ex.getDetalles()) {
            sb.append('\n').append("- ").append(detalle.campo())
                    .append(": ").append(detalle.mensaje());
        }
        return sb.toString();
    }
}
