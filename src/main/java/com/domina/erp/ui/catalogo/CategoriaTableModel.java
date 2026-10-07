package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.dto.CategoriaResponse;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class CategoriaTableModel extends AbstractTableModel {

    private final String[] columnas = {"ID", "Nombre", "Descripción", "Estado"};
    private List<CategoriaResponse> categorias = new ArrayList<>();

    public void setCategorias(List<CategoriaResponse> categorias) {
        this.categorias = categorias == null ? new ArrayList<>() : categorias;
        fireTableDataChanged();
    }

    public CategoriaResponse getCategoria(int fila) {
        return categorias.get(fila);
    }

    @Override
    public int getRowCount() {
        return categorias.size();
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
        CategoriaResponse categoria = categorias.get(fila);
        return switch (columna) {
            case 0 -> categoria.id();
            case 1 -> categoria.nombre();
            case 2 -> categoria.descripcion();
            case 3 -> categoria.estado();
            default -> null;
        };
    }
}
