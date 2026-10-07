package com.domina.erp.ui.seguridad;

import com.domina.erp.seguridad.dto.RolResponse;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class RolTableModel extends AbstractTableModel {

    private final String[] columnas = {"ID", "Nombre", "Descripción", "Estado"};
    private List<RolResponse> roles = new ArrayList<>();

    public void setRoles(List<RolResponse> roles) {
        this.roles = roles == null ? new ArrayList<>() : roles;
        fireTableDataChanged();
    }

    public RolResponse getRol(int fila) {
        return roles.get(fila);
    }

    @Override
    public int getRowCount() {
        return roles.size();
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
        RolResponse rol = roles.get(fila);
        return switch (columna) {
            case 0 -> rol.id();
            case 1 -> rol.nombre();
            case 2 -> rol.descripcion();
            case 3 -> rol.estado();
            default -> null;
        };
    }
}
