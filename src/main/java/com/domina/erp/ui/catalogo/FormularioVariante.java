package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.controller.ProductoController;
import com.domina.erp.catalogo.dto.ProductoResponse;
import com.domina.erp.catalogo.dto.VarianteCreateRequest;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.dto.VarianteUpdateRequest;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.ui.comun.Dialogos;
import com.domina.erp.ui.comun.Formato;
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
import javax.swing.JPanel;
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

public class FormularioVariante extends JDialog {

    private final ProductoController productoController;
    private final InsumoController insumoController;
    private final ProductoResponse producto;
    private final VarianteResponse varianteExistente;

    private final JTextField txtNombre = new JTextField(22);
    private final JTextField txtPrecio = new JTextField(22);
    private final JComboBox<ItemInsumo> cmbInsumo = new JComboBox<>();
    private boolean guardado;

    private record ItemInsumo(Long id, String etiqueta) {
        @Override
        public String toString() {
            return etiqueta;
        }
    }

    public FormularioVariante(Window owner,
                              ProductoController productoController,
                              InsumoController insumoController,
                              ProductoResponse producto,
                              VarianteResponse varianteExistente) {
        super(owner, varianteExistente == null ? "Nueva variante" : "Editar variante",
                ModalityType.APPLICATION_MODAL);
        this.productoController = productoController;
        this.insumoController = insumoController;
        this.producto = producto;
        this.varianteExistente = varianteExistente;
        initUI();
        cargarInsumos();
        cargarDatos();
    }

    public boolean isGuardado() {
        return guardado;
    }

    private boolean esReventa() {
        return producto.tipoProducto() == TipoProducto.REVENTA;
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
        agregarCampo(formulario, gbc, 1, "Precio", txtPrecio);

        if (esReventa()) {
            agregarCampo(formulario, gbc, 2, "Insumo de reventa", cmbInsumo);
        }

        JLabel lblProducto = new JLabel("Producto: " + producto.nombre() + " (" + producto.tipoProducto() + ")");
        lblProducto.setFont(Fuentes.PEQUENA);
        lblProducto.setForeground(Colores.TEXTO_MUTED);
        gbc.gridx = 0;
        gbc.gridy = 10;
        gbc.gridwidth = 2;
        formulario.add(lblProducto, gbc);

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
        gbc.gridwidth = 1;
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

    private void cargarInsumos() {
        if (!esReventa()) {
            return;
        }
        try {
            List<ItemInsumo> items = new ArrayList<>();
            for (InsumoResponse insumo : insumoController.listar(
                    new InsumoFiltro(null, Estado.ACTIVO, null),
                    PageRequest.of(0, 500, Sort.by("nombre").ascending())).getContent()) {
                items.add(new ItemInsumo(insumo.id(), insumo.nombre() + " (" + insumo.unidadBase().simbolo() + ")"));
            }
            if (varianteExistente != null && varianteExistente.insumoReventa() != null
                    && items.stream().noneMatch(i -> i.id().equals(varianteExistente.insumoReventa().id()))) {
                items.add(new ItemInsumo(varianteExistente.insumoReventa().id(),
                        varianteExistente.insumoReventa().nombre()));
            }
            items.forEach(cmbInsumo::addItem);
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cargarDatos() {
        if (varianteExistente == null) {
            return;
        }
        txtNombre.setText(varianteExistente.nombre());
        txtPrecio.setText(Formato.moneda(varianteExistente.precio()));

        if (esReventa() && varianteExistente.insumoReventa() != null) {
            for (int i = 0; i < cmbInsumo.getItemCount(); i++) {
                if (cmbInsumo.getItemAt(i).id().equals(varianteExistente.insumoReventa().id())) {
                    cmbInsumo.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void guardar() {
        Long idInsumoReventa = null;
        if (esReventa()) {
            ItemInsumo insumo = (ItemInsumo) cmbInsumo.getSelectedItem();
            if (insumo == null) {
                Dialogos.mostrarError(this, new ValidacionException("Debe seleccionar el insumo de reventa"));
                return;
            }
            idInsumoReventa = insumo.id();
        }

        try {
            BigDecimal precio;
            try {
                precio = new BigDecimal(txtPrecio.getText().trim());
            } catch (NumberFormatException ex) {
                throw new ValidacionException("El precio debe ser un número válido");
            }

            if (varianteExistente == null) {
                productoController.crearVariante(producto.id(), new VarianteCreateRequest(
                        txtNombre.getText().trim(), precio, idInsumoReventa));
            } else {
                productoController.actualizarVariante(varianteExistente.id(), new VarianteUpdateRequest(
                        txtNombre.getText().trim(), precio, idInsumoReventa));
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
