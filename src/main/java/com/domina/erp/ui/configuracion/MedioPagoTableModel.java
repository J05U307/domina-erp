package com.domina.erp.ui.configuracion;

import com.domina.erp.configuracion.dto.MedioPagoResponse;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class MedioPagoTableModel extends AbstractTableModel {

    private final String[] columnas = {"ID", "Nombre", "Tipo", "Estado"};
    private List<MedioPagoResponse> mediosPago = new ArrayList<>();

    public void setMediosPago(List<MedioPagoResponse> mediosPago) {
        this.mediosPago = mediosPago == null ? new ArrayList<>() : mediosPago;
        fireTableDataChanged();
    }

    public MedioPagoResponse getMedioPago(int fila) {
        return mediosPago.get(fila);
    }

    @Override
    public int getRowCount() {
        return mediosPago.size();
    }

    @Override
    public int getColumnCount() {
        return columnas.length;
    }

    @Override
    public String getColumnName(int columna) {
        return columnas[columna];
    }

    @Override
    public Object getValueAt(int fila, int columna) {
        MedioPagoResponse medioPago = mediosPago.get(fila);
        return switch (columna) {
            case 0 -> medioPago.id();
            case 1 -> medioPago.nombre();
            case 2 -> medioPago.tipo();
            case 3 -> medioPago.estado();
            default -> null;
        };
    }
}
