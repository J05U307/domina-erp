package com.domina.erp.ui.seguridad;

import com.domina.erp.seguridad.controller.RolController;
import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.comun.Dialogos;
import com.domina.erp.ui.comun.PantallaModulo;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import com.domina.erp.ui.comun.theme.Colores;
import com.domina.erp.ui.comun.theme.Fuentes;
import com.domina.erp.ui.comun.theme.Metricas;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

@Lazy
@Component
public class VentanaRoles extends JPanel implements PantallaModulo {

    private final RolController rolController;
    private final RolTableModel modelo = new RolTableModel();
    private final JTable tabla = new JTable(modelo);

    public VentanaRoles(RolController rolController) {
        this.rolController = rolController;
        initUI();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.ROLES;
    }

    @Override
    public JComponent componente() {
        return this;
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(Colores.FONDO);
        setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_LG, Metricas.ESPACIO_LG, Metricas.ESPACIO_LG, Metricas.ESPACIO_LG));

        add(crearEncabezado(), BorderLayout.NORTH);

        tabla.setRowHeight(26);
        tabla.setFont(Fuentes.CUERPO);
        tabla.getTableHeader().setFont(Fuentes.CUERPO_BOLD);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(Colores.BORDE));
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel crearEncabezado() {
        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);

        JLabel titulo = new JLabel("Gestión de Roles");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);
        titulo.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_MD, 0));

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);

        acciones.add(boton("Nuevo", e -> nuevo()));
        acciones.add(boton("Editar", e -> editar()));
        acciones.add(boton("Activar / Desactivar", e -> cambiarEstado()));
        acciones.add(boton("Refrescar", e -> cargar()));

        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);
        return encabezado;
    }

    private JButton boton(String texto, java.awt.event.ActionListener listener) {
        JButton boton = new JButton(texto);
        boton.setFont(Fuentes.CUERPO_BOLD);
        boton.setFocusPainted(false);
        boton.addActionListener(listener);
        return boton;
    }

    private void cargar() {
        try {
            modelo.setRoles(rolController.listar());
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void nuevo() {
        FormularioRol formulario = new FormularioRol(
                SwingUtilities.getWindowAncestor(this), rolController, null);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
        }
    }

    private void editar() {
        RolResponse rol = rolSeleccionado();
        if (rol == null) {
            return;
        }
        FormularioRol formulario = new FormularioRol(
                SwingUtilities.getWindowAncestor(this), rolController, rol);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
        }
    }

    private void cambiarEstado() {
        RolResponse rol = rolSeleccionado();
        if (rol == null) {
            return;
        }
        Estado nuevo = rol.estado() == Estado.ACTIVO ? Estado.INACTIVO : Estado.ACTIVO;
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Cambiar el rol \"" + rol.nombre() + "\" a " + nuevo + "?",
                "Confirmar", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            rolController.cambiarEstado(rol.id(), new EstadoRequest(nuevo));
            cargar();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private RolResponse rolSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un rol.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return modelo.getRol(tabla.convertRowIndexToModel(fila));
    }
}
