package com.domina.erp.ui.seguridad;

import com.domina.erp.seguridad.dto.UsuarioResponse;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class UsuarioTableModel extends AbstractTableModel {

    private final String[] columnas = {"ID", "Nombres", "Apellidos", "Usuario", "Rol", "Estado"};
    private List<UsuarioResponse> usuarios = new ArrayList<>();

    public void setUsuarios(List<UsuarioResponse> usuarios) {
        this.usuarios = usuarios == null ? new ArrayList<>() : usuarios;
        fireTableDataChanged();
    }

    public UsuarioResponse getUsuario(int fila) {
        return usuarios.get(fila);
    }

    @Override
    public int getRowCount() {
        return usuarios.size();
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
        UsuarioResponse usuario = usuarios.get(fila);
        return switch (columna) {
            case 0 -> usuario.id();
            case 1 -> usuario.nombres();
            case 2 -> usuario.apellidos();
            case 3 -> usuario.username();
            case 4 -> usuario.rol() == null ? "" : usuario.rol().nombre();
            case 5 -> usuario.estado();
            default -> null;
        };
    }
}
