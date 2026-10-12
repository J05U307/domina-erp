package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.controller.UnidadMedidaController;
import com.domina.erp.inventario.dto.InsumoCreateRequest;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.InsumoUpdateRequest;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.ui.comun.Dialogos;
import com.domina.erp.ui.comun.Formato;
import com.domina.erp.ui.comun.theme.Colores;
import com.domina.erp.ui.comun.theme.Fuentes;
import com.domina.erp.ui.comun.theme.Metricas;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class FormularioInsumo extends JDialog {

    private final InsumoController insumoController;
    private final UnidadMedidaController unidadMedidaController;
    private final InsumoResponse insumoExistente;

    private final JTextField txtNombre = new JTextField(22);
    private final JTextArea txtDescripcion = new JTextArea(3, 22);
    private final JComboBox<ItemUnidad> cmbUnidad = new JComboBox<>();
    private final JTextField txtStockMinimo = new JTextField(22);
    private final JTextField txtStockActual = new JTextField(22);
    private boolean guardado;

    private record ItemUnidad(Long id, String etiqueta) {
        @Override
        public String toString() {
            return etiqueta;
        }
    }

    public FormularioInsumo(Window owner,
                            InsumoController insumoController,
                            UnidadMedidaController unidadMedidaController,
                            InsumoResponse insumoExistente) {
        super(owner, insumoExistente == null ? "Nuevo insumo" : "Editar insumo",
                ModalityType.APPLICATION_MODAL);
        this.insumoController = insumoController;
        this.unidadMedidaController = unidadMedidaController;
        this.insumoExistente = insumoExistente;
        initUI();
        cargarUnidades();
        cargarDatos();
    }

    public boolean isGuardado() {
        return guardado;
    }

    private void initUI() {
        setLayout(new BorderLayout());
        getContentPane().setBackground(Colores.SUPERFICIE);

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(Colores.SUPERFICIE);
        formulario.setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_LG, Metricas.ESPACIO_LG, Metricas.ESPACIO_MD, Metricas.ESPACIO_LG));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(Metricas.ESPACIO_XS, Metricas.ESPACIO_XS, Metricas.ESPACIO_XS, Metricas.ESPACIO_XS);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int fila = 0;
        agregarCampo(formulario, gbc, fila++, "Nombre", txtNombre);
        agregarCampo(formulario, gbc, fila++, "Unidad base", cmbUnidad);
        agregarCampo(formulario, gbc, fila++, "Stock mínimo", txtStockMinimo);

        if (insumoExistente != null) {
            txtStockActual.setEnabled(false);
            agregarCampo(formulario, gbc, fila++, "Stock actual", txtStockActual);
        }

        JLabel lblDescripcion = new JLabel("Descripción");
        lblDescripcion.setFont(Fuentes.ETIQUETA);
        lblDescripcion.setForeground(Colores.TEXTO_SECUNDARIO);
        gbc.gridx = 0;
        gbc.gridy = fila;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formulario.add(lblDescripcion, gbc);

        txtDescripcion.setLineWrap(true);
        txtDescripcion.setWrapStyleWord(true);
        txtDescripcion.setFont(Fuentes.CUERPO);
        gbc.gridx = 1;
        gbc.weightx = 1;
        formulario.add(new JScrollPane(txtDescripcion), gbc);

        add(formulario, BorderLayout.CENTER);
        add(crearBotonera(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(getOwner());
    }

    private void agregarCampo(JPanel panel, GridBagConstraints gbc, int fila, String etiqueta, Component campo) {
        JLabel label = new JLabel(etiqueta);
        label.setFont(Fuentes.ETIQUETA);
        label.setForeground(Colores.TEXTO_SECUNDARIO);

        gbc.gridx = 0;
        gbc.gridy = fila;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(campo, gbc);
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

    private void cargarUnidades() {
        try {
            List<ItemUnidad> items = new ArrayList<>();
            for (UnidadMedidaResponse unidad : unidadMedidaController.listar()) {
                if (unidad.estado() == Estado.ACTIVO) {
                    items.add(new ItemUnidad(unidad.id(), unidad.nombre() + " (" + unidad.simbolo() + ")"));
                }
            }
            if (insumoExistente != null && insumoExistente.unidadBase() != null
                    && items.stream().noneMatch(i -> i.id().equals(insumoExistente.unidadBase().id()))) {
                items.add(new ItemUnidad(insumoExistente.unidadBase().id(),
                        insumoExistente.unidadBase().nombre() + " (" + insumoExistente.unidadBase().simbolo() + ")"));
            }
            items.forEach(cmbUnidad::addItem);
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cargarDatos() {
        if (insumoExistente == null) {
            return;
        }
        txtNombre.setText(insumoExistente.nombre());
        txtDescripcion.setText(insumoExistente.descripcion());
        txtStockMinimo.setText(Formato.cantidad(insumoExistente.stockMinimo()));
        txtStockActual.setText(Formato.cantidad(insumoExistente.stockActual()));

        if (insumoExistente.unidadBase() != null) {
            for (int i = 0; i < cmbUnidad.getItemCount(); i++) {
                if (cmbUnidad.getItemAt(i).id().equals(insumoExistente.unidadBase().id())) {
                    cmbUnidad.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void guardar() {
        ItemUnidad unidad = (ItemUnidad) cmbUnidad.getSelectedItem();
        if (unidad == null) {
            Dialogos.mostrarError(this, new ValidacionException("Debe seleccionar una unidad base"));
            return;
        }

        try {
            BigDecimal stockMinimo;
            try {
                stockMinimo = new BigDecimal(txtStockMinimo.getText().trim());
            } catch (NumberFormatException ex) {
                throw new ValidacionException("El stock mínimo debe ser un número válido");
            }

            String descripcion = txtDescripcion.getText().isBlank() ? null : txtDescripcion.getText().trim();

            if (insumoExistente == null) {
                insumoController.crear(new InsumoCreateRequest(
                        unidad.id(), txtNombre.getText().trim(), descripcion, stockMinimo));
            } else {
                insumoController.actualizar(insumoExistente.id(), new InsumoUpdateRequest(
                        unidad.id(), txtNombre.getText().trim(), descripcion, stockMinimo));
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
