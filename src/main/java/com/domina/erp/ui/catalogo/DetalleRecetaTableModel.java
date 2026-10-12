package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.dto.DetalleRecetaResponse;
import com.domina.erp.ui.comun.Formato;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DetalleRecetaTableModel extends AbstractTableModel {

    public record Fila(Long idInsumo, String insumo, String unidad, BigDecimal cantidad) {
    }

    private final String[] columnas = {"Insumo", "Unidad", "Cantidad"};
    private List<Fila> filas = new ArrayList<>();

    public void setFilas(List<Fila> filas) {
        this.filas = filas == null ? new ArrayList<>() : filas;
        fireTableDataChanged();
    }

    public void setDesdeRespuesta(List<DetalleRecetaResponse> detalles) {
        List<Fila> nuevas = new ArrayList<>();
        if (detalles != null) {
            for (DetalleRecetaResponse detalle : detalles) {
                nuevas.add(new Fila(detalle.idInsumo(), detalle.nombre(), detalle.unidad(), detalle.cantidad()));
            }
        }
        setFilas(nuevas);
    }

    public void agregar(Fila fila) {
        filas.add(fila);
        fireTableDataChanged();
    }

    public void quitar(int fila) {
        filas.remove(fila);
        fireTableDataChanged();
    }

    public Fila getFila(int fila) {
        return filas.get(fila);
    }

    public List<Fila> getFilas() {
        return filas;
    }

    public boolean contiene(Long idInsumo) {
        return filas.stream().anyMatch(f -> f.idInsumo().equals(idInsumo));
    }

    @Override
    public int getRowCount() {
        return filas.size();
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
        Fila item = filas.get(fila);
        return switch (columna) {
            case 0 -> item.insumo();
            case 1 -> item.unidad();
            case 2 -> Formato.cantidad(item.cantidad());
            default -> null;
        };
    }
}
