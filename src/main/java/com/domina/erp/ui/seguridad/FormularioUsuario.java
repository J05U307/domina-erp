package com.domina.erp.ui.seguridad;

import com.domina.erp.seguridad.controller.RolController;
import com.domina.erp.seguridad.controller.UsuarioController;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.seguridad.dto.UsuarioCreateRequest;
import com.domina.erp.seguridad.dto.UsuarioResponse;
import com.domina.erp.seguridad.dto.UsuarioUpdateRequest;
import com.domina.erp.shared.enums.Estado;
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
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

public class FormularioUsuario extends JDialog {

    private final UsuarioController usuarioController;
    private final RolController rolController;
    private final UsuarioResponse usuarioExistente;

    private final JTextField txtNombres = new JTextField(22);
    private final JTextField txtApellidos = new JTextField(22);
    private final JTextField txtUsername = new JTextField(22);
    private final JPasswordField txtPassword = new JPasswordField(22);
    private final JComboBox<ItemRol> cmbRol = new JComboBox<>();
    private boolean guardado;

    private record ItemRol(Long id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public FormularioUsuario(Window owner,
                             UsuarioController usuarioController,
                             RolController rolController,
                             UsuarioResponse usuarioExistente) {
        super(owner, usuarioExistente == null ? "Nuevo usuario" : "Editar usuario",
                ModalityType.APPLICATION_MODAL);
        this.usuarioController = usuarioController;
        this.rolController = rolController;
        this.usuarioExistente = usuarioExistente;
        initUI();
        cargarRoles();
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

        agregarCampo(formulario, gbc, 0, "Nombres", txtNombres);
        agregarCampo(formulario, gbc, 1, "Apellidos", txtApellidos);
        agregarCampo(formulario, gbc, 2, "Usuario", txtUsername);
        agregarCampo(formulario, gbc, 3, "Rol", cmbRol);

        if (usuarioExistente == null) {
            agregarCampo(formulario, gbc, 4, "Contraseña", txtPassword);
        }

        add(formulario, BorderLayout.CENTER);
        add(crearBotonera(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(getOwner());
    }

    private void agregarCampo(JPanel panel, GridBagConstraints gbc, int fila, String etiqueta, java.awt.Component campo) {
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

    private void cargarRoles() {
        try {
            List<RolResponse> roles = rolController.listar();
            List<ItemRol> items = new ArrayList<>();
            for (RolResponse rol : roles) {
                if (rol.estado() == Estado.ACTIVO) {
                    items.add(new ItemRol(rol.id(), rol.nombre()));
                }
            }
            if (usuarioExistente != null && usuarioExistente.rol() != null
                    && items.stream().noneMatch(i -> i.id().equals(usuarioExistente.rol().id()))) {
                items.add(new ItemRol(usuarioExistente.rol().id(), usuarioExistente.rol().nombre()));
            }
            items.forEach(cmbRol::addItem);
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cargarDatos() {
        if (usuarioExistente == null) {
            return;
        }
        txtNombres.setText(usuarioExistente.nombres());
        txtApellidos.setText(usuarioExistente.apellidos());
        txtUsername.setText(usuarioExistente.username());
        txtUsername.setEnabled(false);

        if (usuarioExistente.rol() != null) {
            for (int i = 0; i < cmbRol.getItemCount(); i++) {
                if (cmbRol.getItemAt(i).id().equals(usuarioExistente.rol().id())) {
                    cmbRol.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void guardar() {
        ItemRol rol = (ItemRol) cmbRol.getSelectedItem();
        if (rol == null) {
            Dialogos.mostrarError(this, new com.domina.erp.shared.exception.ValidacionException(
                    "Debe seleccionar un rol"));
            return;
        }

        try {
            if (usuarioExistente == null) {
                UsuarioCreateRequest request = new UsuarioCreateRequest(
                        rol.id(),
                        txtNombres.getText().trim(),
                        txtApellidos.getText().trim(),
                        txtUsername.getText().trim(),
                        new String(txtPassword.getPassword()));
                usuarioController.crear(request);
            } else {
                UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                        rol.id(),
                        txtNombres.getText().trim(),
                        txtApellidos.getText().trim());
                usuarioController.actualizar(usuarioExistente.id(), request);
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
