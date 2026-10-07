package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.controller.RecetaController;
import com.domina.erp.catalogo.dto.DetalleRecetaRequest;
import com.domina.erp.catalogo.dto.DetalleRecetaResponse;
import com.domina.erp.catalogo.dto.RecetaRequest;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.ui.comun.Dialogos;
import com.domina.erp.ui.comun.theme.Colores;
import com.domina.erp.ui.comun.theme.Fuentes;
import com.domina.erp.ui.comun.theme.Metricas;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class FormularioReceta extends JDialog {

    private final RecetaController recetaController;
    private final InsumoController insumoController;
    private final VarianteResponse variante;
    private final DetalleRecetaTableModel modelo = new DetalleRecetaTableModel();
    private final JTable tabla = new JTable(modelo);
    private boolean guardado;

    private record ItemInsumo(Long id, String etiqueta) {
        @Override
        public String toString() {
            return etiqueta;
        }
    }

    public FormularioReceta(Window owner,
                            RecetaController recetaController,
                            InsumoController insumoController,
                            VarianteResponse variante,
                            List<DetalleRecetaResponse> detallesExistentes) {
        super(owner, "Receta - " + variante.productoNombre() + " / " + variante.nombre(),
                ModalityType.APPLICATION_MODAL);
        this.recetaController = recetaController;
        this.insumoController = insumoController;
        this.variante = variante;
        this.modelo.setDesdeRespuesta(detallesExistentes);
        initUI();
    }

    public boolean isGuardado() {
        return guardado;
    }

    private void initUI() {
        setLayout(new BorderLayout());
        getContentPane().setBackground(Colores.SUPERFICIE);

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setBackground(Colores.SUPERFICIE);
        encabezado.setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_MD, Metricas.ESPACIO_MD, Metricas.ESPACIO_SM, Metricas.ESPACIO_MD));

        JLabel titulo = new JLabel("Insumos de la receta");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);
        acciones.add(boton("Agregar insumo", e -> agregar()));
        acciones.add(boton("Quitar", e -> quitar()));

        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);

        tabla.setRowHeight(26);
        tabla.setFont(Fuentes.CUERPO);
        tabla.getTableHeader().setFont(Fuentes.CUERPO_BOLD);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setPreferredSize(new Dimension(520, 260));
        scroll.setBorder(BorderFactory.createLineBorder(Colores.BORDE));

        add(encabezado, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(crearBotonera(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(getOwner());
    }

    private JButton boton(String texto, java.awt.event.ActionListener listener) {
        JButton boton = new JButton(texto);
        boton.setFont(Fuentes.CUERPO_BOLD);
        boton.setFocusPainted(false);
        boton.addActionListener(listener);
        return boton;
    }

    private JPanel crearBotonera() {
        JPanel botonera = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM));
        botonera.setBackground(Colores.SUPERFICIE);

        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.setFont(Fuentes.BOTON);
        btnCancelar.addActionListener(e -> dispose());

        JButton btnGuardar = new JButton("Guardar");
        btnGuardar.setFont(Fuentes.BOTON);
        btnGuardar.setPreferredSize(new Dimension(110, 34));
        btnGuardar.addActionListener(e -> guardar());

        botonera.add(btnCancelar);
        botonera.add(btnGuardar);
        return botonera;
    }

    private void agregar() {
        List<InsumoResponse> insumos = insumosActivos();
        if (insumos.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay insumos activos disponibles.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<ItemInsumo> cmbInsumo = new JComboBox<>();
        insumos.forEach(i -> cmbInsumo.addItem(new ItemInsumo(
                i.id(), i.nombre() + " (" + i.unidadBase().simbolo() + ")")));
        JTextField txtCantidad = new JTextField(10);

        JPanel panel = new JPanel(new GridLayout(2, 2, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM));
        panel.add(new JLabel("Insumo"));
        panel.add(cmbInsumo);
        panel.add(new JLabel("Cantidad"));
        panel.add(txtCantidad);

        int opcion = JOptionPane.showConfirmDialog(this, panel, "Agregar insumo",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }

        ItemInsumo seleccionado = (ItemInsumo) cmbInsumo.getSelectedItem();
        if (seleccionado == null) {
            return;
        }
        if (modelo.contiene(seleccionado.id())) {
            Dialogos.mostrarError(this, new ValidacionException("Ese insumo ya está en la receta"));
            return;
        }

        BigDecimal cantidad;
        try {
            cantidad = new BigDecimal(txtCantidad.getText().trim());
        } catch (NumberFormatException ex) {
            Dialogos.mostrarError(this, new ValidacionException("La cantidad debe ser un número válido"));
            return;
        }
        if (cantidad.signum() <= 0) {
            Dialogos.mostrarError(this, new ValidacionException("La cantidad debe ser mayor que cero"));
            return;
        }

        String unidad = seleccionado.etiqueta().replaceAll(".*\\((.*)\\)$", "$1");
        String nombre = seleccionado.etiqueta().replaceAll("\\s*\\(.*\\)$", "");
        modelo.agregar(new DetalleRecetaTableModel.Fila(seleccionado.id(), nombre, unidad, cantidad));
    }

    private void quitar() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un insumo de la receta.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        modelo.quitar(tabla.convertRowIndexToModel(fila));
    }

    private List<InsumoResponse> insumosActivos() {
        try {
            return insumoController.listar(
                    new InsumoFiltro(null, Estado.ACTIVO, null),
                    PageRequest.of(0, 500, Sort.by("nombre").ascending())).getContent();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
            return new ArrayList<>();
        }
    }

    private void guardar() {
        if (modelo.getFilas().isEmpty()) {
            Dialogos.mostrarError(this, new ValidacionException("La receta debe tener al menos un insumo"));
            return;
        }
        List<DetalleRecetaRequest> detalles = modelo.getFilas().stream()
                .map(fila -> new DetalleRecetaRequest(fila.idInsumo(), fila.cantidad()))
                .toList();
        try {
            recetaController.guardar(variante.id(), new RecetaRequest(detalles));
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
