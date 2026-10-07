package com.domina.erp.ui.configuracion;

import com.domina.erp.configuracion.controller.MedioPagoController;
import com.domina.erp.configuracion.dto.MedioPagoRequest;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.shared.exception.NegocioException;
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
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

public class FormularioMedioPago extends JDialog {

    private final MedioPagoController medioPagoController;
    private final MedioPagoResponse medioPagoExistente;

    private final JTextField txtNombre = new JTextField(22);
    private final JComboBox<TipoMedioPago> cmbTipo = new JComboBox<>(TipoMedioPago.values());
    private boolean guardado;

    public FormularioMedioPago(Window owner,
                               MedioPagoController medioPagoController,
                               MedioPagoResponse medioPagoExistente) {
        super(owner, medioPagoExistente == null ? "Nuevo medio de pago" : "Editar medio de pago",
                ModalityType.APPLICATION_MODAL);
        this.medioPagoController = medioPagoController;
        this.medioPagoExistente = medioPagoExistente;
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
        agregarCampo(formulario, gbc, 1, "Tipo", cmbTipo);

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
        if (medioPagoExistente != null) {
            txtNombre.setText(medioPagoExistente.nombre());
            cmbTipo.setSelectedItem(medioPagoExistente.tipo());
        }
    }

    private void guardar() {
        try {
            MedioPagoRequest request = new MedioPagoRequest(
                    txtNombre.getText().trim(),
                    (TipoMedioPago) cmbTipo.getSelectedItem());

            if (medioPagoExistente == null) {
                medioPagoController.crear(request);
            } else {
                medioPagoController.actualizar(medioPagoExistente.id(), request);
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
