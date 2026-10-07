package com.domina.erp.ui.seguridad;

import com.domina.erp.seguridad.controller.RolController;
import com.domina.erp.seguridad.dto.RolRequest;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.comun.Dialogos;
import com.domina.erp.ui.comun.theme.Colores;
import com.domina.erp.ui.comun.theme.Fuentes;
import com.domina.erp.ui.comun.theme.Metricas;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

public class FormularioRol extends JDialog {

    private final RolController rolController;
    private final RolResponse rolExistente;

    private final JTextField txtNombre = new JTextField(22);
    private final JTextArea txtDescripcion = new JTextArea(3, 22);
    private boolean guardado;

    public FormularioRol(Window owner, RolController rolController, RolResponse rolExistente) {
        super(owner, rolExistente == null ? "Nuevo rol" : "Editar rol", ModalityType.APPLICATION_MODAL);
        this.rolController = rolController;
        this.rolExistente = rolExistente;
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

        gbc.gridx = 0;
        gbc.gridy = 0;
        formulario.add(etiqueta("Nombre"), gbc);
        gbc.gridx = 1;
        formulario.add(txtNombre, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formulario.add(etiqueta("Descripción"), gbc);
        gbc.gridx = 1;
        txtDescripcion.setLineWrap(true);
        txtDescripcion.setWrapStyleWord(true);
        txtDescripcion.setFont(Fuentes.CUERPO);
        formulario.add(new JScrollPane(txtDescripcion), gbc);

        add(formulario, BorderLayout.CENTER);
        add(crearBotonera(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(getOwner());
    }

    private JLabel etiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Fuentes.ETIQUETA);
        etiqueta.setForeground(Colores.TEXTO_SECUNDARIO);
        return etiqueta;
    }

    private JPanel crearBotonera() {
        JPanel botonera = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM));
        botonera.setBackground(Colores.SUPERFICIE);
        botonera.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM));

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
        if (rolExistente != null) {
            txtNombre.setText(rolExistente.nombre());
            txtDescripcion.setText(rolExistente.descripcion());
        }
    }

    private void guardar() {
        try {
            String descripcion = txtDescripcion.getText().isBlank() ? null : txtDescripcion.getText().trim();
            RolRequest request = new RolRequest(txtNombre.getText().trim(), descripcion);

            if (rolExistente == null) {
                rolController.crear(request);
            } else {
                rolController.actualizar(rolExistente.id(), request);
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
