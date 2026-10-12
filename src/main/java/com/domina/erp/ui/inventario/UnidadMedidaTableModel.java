package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.ui.comun.Formato;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class UnidadMedidaTableModel extends AbstractTableModel {

    private final String[] columnas = {"ID", "Nombre", "Símbolo", "Magnitud", "Factor base", "Estado"};
    private List<UnidadMedidaResponse> unidades = new ArrayList<>();

    public void setUnidades(List<UnidadMedidaResponse> unidades) {
        this.unidades = unidades == null ? new ArrayList<>() : unidades;
        fireTableDataChanged();
    }

    public UnidadMedidaResponse getUnidad(int fila) {
        return unidades.get(fila);
    }

    @Override
    public int getRowCount() {
        return unidades.size();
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
        UnidadMedidaResponse unidad = unidades.get(fila);
        return switch (columna) {
            case 0 -> unidad.id();
            case 1 -> unidad.nombre();
            case 2 -> unidad.simbolo();
            case 3 -> unidad.magnitud();
            case 4 -> Formato.cantidad(unidad.factorBase());
            case 5 -> unidad.estado();
            default -> null;
        };
    }
}
