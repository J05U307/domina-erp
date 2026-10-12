package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.ui.comun.Formato;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class VarianteTableModel extends AbstractTableModel {

    private final String[] columnas = {"ID", "Nombre", "Precio", "Insumo reventa", "Vendible", "Estado"};
    private List<VarianteResponse> variantes = new ArrayList<>();

    public void setVariantes(List<VarianteResponse> variantes) {
        this.variantes = variantes == null ? new ArrayList<>() : variantes;
        fireTableDataChanged();
    }

    public VarianteResponse getVariante(int fila) {
        return variantes.get(fila);
    }

    @Override
    public int getRowCount() {
        return variantes.size();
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
        VarianteResponse variante = variantes.get(fila);
        return switch (columna) {
            case 0 -> variante.id();
            case 1 -> variante.nombre();
            case 2 -> Formato.moneda(variante.precio());
            case 3 -> variante.insumoReventa() == null ? "" : variante.insumoReventa().nombre();
            case 4 -> variante.vendible() ? "Sí" : "No";
            case 5 -> variante.estado();
            default -> null;
        };
    }
}
