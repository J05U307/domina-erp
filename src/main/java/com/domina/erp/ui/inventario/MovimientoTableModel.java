package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.ui.comun.Formato;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class MovimientoTableModel extends AbstractTableModel {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String[] columnas = {"Fecha", "Insumo", "Tipo", "Cantidad", "Motivo", "Usuario"};
    private List<MovimientoInventarioResponse> movimientos = new ArrayList<>();

    public void setMovimientos(List<MovimientoInventarioResponse> movimientos) {
        this.movimientos = movimientos == null ? new ArrayList<>() : movimientos;
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return movimientos.size();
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
        MovimientoInventarioResponse movimiento = movimientos.get(fila);
        return switch (columna) {
            case 0 -> movimiento.fecha() == null ? "" : FORMATO.format(movimiento.fecha());
            case 1 -> movimiento.insumo();
            case 2 -> movimiento.tipo();
            case 3 -> Formato.cantidad(movimiento.cantidad()) + (movimiento.unidad() == null ? "" : " " + movimiento.unidad());
            case 4 -> movimiento.motivo();
            case 5 -> movimiento.usuario();
            default -> null;
        };
    }
}
