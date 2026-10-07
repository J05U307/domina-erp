package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.controller.CategoriaController;
import com.domina.erp.catalogo.dto.CategoriaRequest;
import com.domina.erp.catalogo.dto.CategoriaResponse;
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

public class FormularioCategoria extends JDialog {

    private final CategoriaController categoriaController;
    private final CategoriaResponse categoriaExistente;

    private final JTextField txtNombre = new JTextField(22);
    private final JTextArea txtDescripcion = new JTextArea(3, 22);
    private boolean guardado;

    public FormularioCategoria(Window owner,
                               CategoriaController categoriaController,
                               CategoriaResponse categoriaExistente) {
        super(owner, categoriaExistente == null ? "Nueva categoría" : "Editar categoría",
                ModalityType.APPLICATION_MODAL);
        this.categoriaController = categoriaController;
        this.categoriaExistente = categoriaExistente;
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
        if (categoriaExistente != null) {
            txtNombre.setText(categoriaExistente.nombre());
            txtDescripcion.setText(categoriaExistente.descripcion());
        }
    }

    private void guardar() {
        try {
            String descripcion = txtDescripcion.getText().isBlank() ? null : txtDescripcion.getText().trim();
            CategoriaRequest request = new CategoriaRequest(txtNombre.getText().trim(), descripcion);

            if (categoriaExistente == null) {
                categoriaController.crear(request);
            } else {
                categoriaController.actualizar(categoriaExistente.id(), request);
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
