package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.controller.UnidadMedidaController;
import com.domina.erp.inventario.dto.UnidadMedidaResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.dto.EstadoRequest;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.session.SesionUsuario;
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
public class VentanaUnidadesMedida extends JPanel implements PantallaModulo {

    private final UnidadMedidaController unidadMedidaController;
    private final SesionUsuario sesionUsuario;
    private final UnidadMedidaTableModel modelo = new UnidadMedidaTableModel();
    private final JTable tabla = new JTable(modelo);

    private final JButton btnNuevo = boton("Nuevo", e -> nuevo());
    private final JButton btnEditar = boton("Editar", e -> editar());
    private final JButton btnEstado = boton("Activar / Desactivar", e -> cambiarEstado());

    public VentanaUnidadesMedida(UnidadMedidaController unidadMedidaController, SesionUsuario sesionUsuario) {
        this.unidadMedidaController = unidadMedidaController;
        this.sesionUsuario = sesionUsuario;
        initUI();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.UNIDADES;
    }

    @Override
    public JComponent componente() {
        return this;
    }

    @Override
    public void alMostrar() {
        boolean puedeEscribir = sesionUsuario.tieneRol(Roles.ADMINISTRADOR);
        btnNuevo.setEnabled(puedeEscribir);
        btnEditar.setEnabled(puedeEscribir);
        btnEstado.setEnabled(puedeEscribir);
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

        JLabel titulo = new JLabel("Unidades de Medida");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);
        titulo.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_MD, 0));

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);
        acciones.add(btnNuevo);
        acciones.add(btnEditar);
        acciones.add(btnEstado);
        acciones.add(boton("Refrescar", e -> cargar()));

        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);
        return encabezado;
    }

    private void cargar() {
        try {
            modelo.setUnidades(unidadMedidaController.listar());
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void nuevo() {
        FormularioUnidadMedida formulario = new FormularioUnidadMedida(
                SwingUtilities.getWindowAncestor(this), unidadMedidaController, null);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
        }
    }

    private void editar() {
        UnidadMedidaResponse unidad = unidadSeleccionada();
        if (unidad == null) {
            return;
        }
        FormularioUnidadMedida formulario = new FormularioUnidadMedida(
                SwingUtilities.getWindowAncestor(this), unidadMedidaController, unidad);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
        }
    }

    private void cambiarEstado() {
        UnidadMedidaResponse unidad = unidadSeleccionada();
        if (unidad == null) {
            return;
        }
        Estado nuevo = unidad.estado() == Estado.ACTIVO ? Estado.INACTIVO : Estado.ACTIVO;
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Cambiar la unidad \"" + unidad.nombre() + "\" a " + nuevo + "?",
                "Confirmar", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            unidadMedidaController.cambiarEstado(unidad.id(), new EstadoRequest(nuevo));
            cargar();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private UnidadMedidaResponse unidadSeleccionada() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione una unidad de medida.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return modelo.getUnidad(tabla.convertRowIndexToModel(fila));
    }

    private static JButton boton(String texto, java.awt.event.ActionListener listener) {
        JButton boton = new JButton(texto);
        boton.setFont(Fuentes.CUERPO_BOLD);
        boton.setFocusPainted(false);
        boton.addActionListener(listener);
        return boton;
    }
}
