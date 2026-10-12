package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.controller.UnidadMedidaController;
import com.domina.erp.inventario.dto.UnidadMedidaRequest;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.inventario.entity.Magnitud;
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

public class FormularioUnidadMedida extends JDialog {

    private final UnidadMedidaController unidadMedidaController;
    private final UnidadMedidaResponse unidadExistente;

    private final JTextField txtNombre = new JTextField(22);
    private final JTextField txtSimbolo = new JTextField(22);
    private final JComboBox<Magnitud> cmbMagnitud = new JComboBox<>(Magnitud.values());
    private final JTextField txtFactorBase = new JTextField(22);
    private boolean guardado;

    public FormularioUnidadMedida(Window owner,
                                  UnidadMedidaController unidadMedidaController,
                                  UnidadMedidaResponse unidadExistente) {
        super(owner, unidadExistente == null ? "Nueva unidad de medida" : "Editar unidad de medida",
                ModalityType.APPLICATION_MODAL);
        this.unidadMedidaController = unidadMedidaController;
        this.unidadExistente = unidadExistente;
        initUI();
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
        agregarCampo(formulario, gbc, 1, "Símbolo", txtSimbolo);
        agregarCampo(formulario, gbc, 2, "Magnitud", cmbMagnitud);
        agregarCampo(formulario, gbc, 3, "Factor base", txtFactorBase);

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

    private void cargarDatos() {
        if (unidadExistente == null) {
            return;
        }
        txtNombre.setText(unidadExistente.nombre());
        txtSimbolo.setText(unidadExistente.simbolo());
        cmbMagnitud.setSelectedItem(unidadExistente.magnitud());
        txtFactorBase.setText(Formato.cantidad(unidadExistente.factorBase()));
    }

    private void guardar() {
        try {
            BigDecimal factorBase;
            try {
                factorBase = new BigDecimal(txtFactorBase.getText().trim());
            } catch (NumberFormatException ex) {
                throw new ValidacionException("El factor base debe ser un número válido");
            }

            UnidadMedidaRequest request = new UnidadMedidaRequest(
                    txtNombre.getText().trim(),
                    txtSimbolo.getText().trim(),
                    (Magnitud) cmbMagnitud.getSelectedItem(),
                    factorBase);

            if (unidadExistente == null) {
                unidadMedidaController.crear(request);
            } else {
                unidadMedidaController.actualizar(unidadExistente.id(), request);
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
