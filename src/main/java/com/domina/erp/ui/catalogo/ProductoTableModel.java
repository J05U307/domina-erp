package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.dto.ProductoResponse;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class ProductoTableModel extends AbstractTableModel {

    private final String[] columnas = {"ID", "Nombre", "Categoría", "Tipo", "Estado"};
    private List<ProductoResponse> productos = new ArrayList<>();

    public void setProductos(List<ProductoResponse> productos) {
        this.productos = productos == null ? new ArrayList<>() : productos;
        fireTableDataChanged();
    }

    public ProductoResponse getProducto(int fila) {
        return productos.get(fila);
    }

    @Override
    public int getRowCount() {
        return productos.size();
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
        ProductoResponse producto = productos.get(fila);
        return switch (columna) {
            case 0 -> producto.id();
            case 1 -> producto.nombre();
            case 2 -> producto.categoria() == null ? "" : producto.categoria().nombre();
            case 3 -> producto.tipoProducto();
            case 4 -> producto.estado();
            default -> null;
        };
    }
}
