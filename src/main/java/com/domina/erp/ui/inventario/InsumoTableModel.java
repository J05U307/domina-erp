package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.ui.comun.Formato;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class InsumoTableModel extends AbstractTableModel {

    private final String[] columnas = {"ID", "Nombre", "Unidad", "Stock actual", "Stock mínimo", "Estado"};
    private List<InsumoResponse> insumos = new ArrayList<>();

    public void setInsumos(List<InsumoResponse> insumos) {
        this.insumos = insumos == null ? new ArrayList<>() : insumos;
        fireTableDataChanged();
    }

    public InsumoResponse getInsumo(int fila) {
        return insumos.get(fila);
    }

    @Override
    public int getRowCount() {
        return insumos.size();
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
        InsumoResponse insumo = insumos.get(fila);
        return switch (columna) {
            case 0 -> insumo.id();
            case 1 -> insumo.nombre();
            case 2 -> insumo.unidadBase() == null ? "" : insumo.unidadBase().simbolo();
            case 3 -> Formato.cantidad(insumo.stockActual());
            case 4 -> Formato.cantidad(insumo.stockMinimo());
            case 5 -> insumo.estado();
            default -> null;
        };
    }
}
