package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.AjusteInventarioRequest;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.MermaRequest;
import com.domina.erp.inventario.entity.TipoMovimiento;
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

public class FormularioMovimiento extends JDialog {

    private final InsumoController insumoController;
    private final InsumoResponse insumo;
    private final boolean esAjuste;

    private final JComboBox<TipoMovimiento> cmbTipo =
            new JComboBox<>(new TipoMovimiento[]{TipoMovimiento.AJUSTE_ENTRADA, TipoMovimiento.AJUSTE_SALIDA});
    private final JTextField txtCantidad = new JTextField(18);
    private final JTextArea txtMotivo = new JTextArea(3, 18);
    private boolean guardado;

    public FormularioMovimiento(Window owner,
                                InsumoController insumoController,
                                InsumoResponse insumo,
                                boolean esAjuste) {
        super(owner, (esAjuste ? "Ajuste de inventario" : "Merma") + " - " + insumo.nombre(),
                ModalityType.APPLICATION_MODAL);
        this.insumoController = insumoController;
        this.insumo = insumo;
        this.esAjuste = esAjuste;
        initUI();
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
        agregarCampo(formulario, gbc, fila++, "Stock actual",
                new JLabel(Formato.cantidad(insumo.stockActual()) + " " + (insumo.unidadBase() == null ? "" : insumo.unidadBase().simbolo())));
        if (esAjuste) {
            agregarCampo(formulario, gbc, fila++, "Tipo", cmbTipo);
        }
        agregarCampo(formulario, gbc, fila++, "Cantidad", txtCantidad);

        JLabel lblMotivo = new JLabel("Motivo");
        lblMotivo.setFont(Fuentes.ETIQUETA);
        lblMotivo.setForeground(Colores.TEXTO_SECUNDARIO);
        gbc.gridx = 0;
        gbc.gridy = fila;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        formulario.add(lblMotivo, gbc);

        txtMotivo.setLineWrap(true);
        txtMotivo.setWrapStyleWord(true);
        txtMotivo.setFont(Fuentes.CUERPO);
        gbc.gridx = 1;
        formulario.add(new JScrollPane(txtMotivo), gbc);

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
        gbc.anchor = GridBagConstraints.WEST;
        panel.add(label, gbc);

        gbc.gridx = 1;
        panel.add(campo, gbc);
    }

    private JPanel crearBotonera() {
        JPanel botonera = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM));
        botonera.setBackground(Colores.SUPERFICIE);

        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.setFont(Fuentes.BOTON);
        btnCancelar.addActionListener(e -> dispose());

        JButton btnGuardar = new JButton("Registrar");
        btnGuardar.setFont(Fuentes.BOTON);
        btnGuardar.setPreferredSize(new Dimension(110, 34));
        btnGuardar.addActionListener(e -> registrar());

        botonera.add(btnCancelar);
        botonera.add(btnGuardar);
        return botonera;
    }

    private void registrar() {
        try {
            BigDecimal cantidad;
            try {
                cantidad = new BigDecimal(txtCantidad.getText().trim());
            } catch (NumberFormatException ex) {
                throw new ValidacionException("La cantidad debe ser un número válido");
            }
            String motivo = txtMotivo.getText().trim();

            if (esAjuste) {
                insumoController.registrarAjuste(insumo.id(), new AjusteInventarioRequest(
                        (TipoMovimiento) cmbTipo.getSelectedItem(), cantidad, motivo));
            } else {
                insumoController.registrarMerma(insumo.id(), new MermaRequest(cantidad, motivo));
            }
            guardado = true;
            dispose();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }
}
