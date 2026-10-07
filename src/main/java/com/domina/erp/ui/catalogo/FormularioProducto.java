package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.controller.CategoriaController;
import com.domina.erp.catalogo.controller.ProductoController;
import com.domina.erp.catalogo.dto.CategoriaResponse;
import com.domina.erp.catalogo.dto.ProductoCreateRequest;
import com.domina.erp.catalogo.dto.ProductoResponse;
import com.domina.erp.catalogo.dto.ProductoUpdateRequest;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.ui.comun.Dialogos;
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
import java.util.ArrayList;
import java.util.List;

public class FormularioProducto extends JDialog {

    private final ProductoController productoController;
    private final CategoriaController categoriaController;
    private final ProductoResponse productoExistente;

    private final JComboBox<ItemCategoria> cmbCategoria = new JComboBox<>();
    private final JTextField txtNombre = new JTextField(22);
    private final JTextArea txtDescripcion = new JTextArea(3, 22);
    private final JComboBox<TipoProducto> cmbTipo = new JComboBox<>(TipoProducto.values());
    private boolean guardado;

    private record ItemCategoria(Long id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public FormularioProducto(Window owner,
                              ProductoController productoController,
                              CategoriaController categoriaController,
                              ProductoResponse productoExistente) {
        super(owner, productoExistente == null ? "Nuevo producto" : "Editar producto",
                ModalityType.APPLICATION_MODAL);
        this.productoController = productoController;
        this.categoriaController = categoriaController;
        this.productoExistente = productoExistente;
        initUI();
        cargarCategorias();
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

        agregarCampo(formulario, gbc, 0, "Nombre", txtNombre);
        agregarCampo(formulario, gbc, 1, "Categoría", cmbCategoria);
        agregarCampo(formulario, gbc, 2, "Tipo", cmbTipo);

        JLabel lblDescripcion = new JLabel("Descripción");
        lblDescripcion.setFont(Fuentes.ETIQUETA);
        lblDescripcion.setForeground(Colores.TEXTO_SECUNDARIO);
        gbc.gridx = 0;
        gbc.gridy = 3;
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

    private void cargarCategorias() {
        try {
            List<ItemCategoria> items = new ArrayList<>();
            for (CategoriaResponse categoria : categoriaController.listar()) {
                if (categoria.estado() == Estado.ACTIVO) {
                    items.add(new ItemCategoria(categoria.id(), categoria.nombre()));
                }
            }
            if (productoExistente != null && productoExistente.categoria() != null
                    && items.stream().noneMatch(i -> i.id().equals(productoExistente.categoria().id()))) {
                items.add(new ItemCategoria(productoExistente.categoria().id(),
                        productoExistente.categoria().nombre()));
            }
            items.forEach(cmbCategoria::addItem);
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cargarDatos() {
        if (productoExistente == null) {
            return;
        }
        txtNombre.setText(productoExistente.nombre());
        txtDescripcion.setText(productoExistente.descripcion());
        cmbTipo.setSelectedItem(productoExistente.tipoProducto());
        cmbTipo.setEnabled(false);

        if (productoExistente.categoria() != null) {
            for (int i = 0; i < cmbCategoria.getItemCount(); i++) {
                if (cmbCategoria.getItemAt(i).id().equals(productoExistente.categoria().id())) {
                    cmbCategoria.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void guardar() {
        ItemCategoria categoria = (ItemCategoria) cmbCategoria.getSelectedItem();
        if (categoria == null) {
            Dialogos.mostrarError(this, new ValidacionException("Debe seleccionar una categoría"));
            return;
        }

        try {
            String descripcion = txtDescripcion.getText().isBlank() ? null : txtDescripcion.getText().trim();
            if (productoExistente == null) {
                productoController.crear(new ProductoCreateRequest(
                        categoria.id(), txtNombre.getText().trim(), descripcion,
                        (TipoProducto) cmbTipo.getSelectedItem()));
            } else {
                productoController.actualizar(productoExistente.id(), new ProductoUpdateRequest(
                        categoria.id(), txtNombre.getText().trim(), descripcion));
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
