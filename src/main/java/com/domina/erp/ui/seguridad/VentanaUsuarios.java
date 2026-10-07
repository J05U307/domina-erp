package com.domina.erp.ui.seguridad;

import com.domina.erp.seguridad.controller.RolController;
import com.domina.erp.seguridad.controller.UsuarioController;
import com.domina.erp.seguridad.dto.CambioPasswordRequest;
import com.domina.erp.seguridad.dto.UsuarioFiltro;
import com.domina.erp.seguridad.dto.UsuarioResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

@Lazy
@Component
public class VentanaUsuarios extends JPanel implements PantallaModulo {

    private static final int TAMANO_PAGINA = 10;

    private final UsuarioController usuarioController;
    private final RolController rolController;
    private final UsuarioTableModel modelo = new UsuarioTableModel();
    private final JTable tabla = new JTable(modelo);

    private final JTextField txtBuscar = new JTextField(18);
    private final JComboBox<Object> cmbEstado = new JComboBox<>(new Object[]{"Todos", Estado.ACTIVO, Estado.INACTIVO});
    private final JLabel lblPagina = new JLabel();
    private final JButton btnAnterior = boton("Anterior", e -> cambiarPagina(-1));
    private final JButton btnSiguiente = boton("Siguiente", e -> cambiarPagina(1));

    private int paginaActual;

    public VentanaUsuarios(UsuarioController usuarioController, RolController rolController) {
        this.usuarioController = usuarioController;
        this.rolController = rolController;
        initUI();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.USUARIOS;
    }

    @Override
    public JComponent componente() {
        return this;
    }

    @Override
    public void alMostrar() {
        paginaActual = 0;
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

        add(crearPaginacion(), BorderLayout.SOUTH);
    }

    private JPanel crearEncabezado() {
        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setOpaque(false);

        JLabel titulo = new JLabel("Gestión de Usuarios");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);
        acciones.add(boton("Nuevo", e -> nuevo()));
        acciones.add(boton("Editar", e -> editar()));
        acciones.add(boton("Activar / Desactivar", e -> cambiarEstado()));
        acciones.add(boton("Cambiar contraseña", e -> cambiarPassword()));

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, Metricas.ESPACIO_SM, 0));
        filtros.setOpaque(false);
        filtros.add(new JLabel("Buscar:"));
        filtros.add(txtBuscar);
        filtros.add(cmbEstado);
        filtros.add(boton("Buscar", e -> {
            paginaActual = 0;
            cargar();
        }));

        JPanel superior = new JPanel(new BorderLayout());
        superior.setOpaque(false);
        superior.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_MD, 0));
        superior.add(titulo, BorderLayout.NORTH);
        superior.add(filtros, BorderLayout.WEST);
        superior.add(acciones, BorderLayout.EAST);

        contenedor.add(superior, BorderLayout.CENTER);
        return contenedor;
    }

    private JPanel crearPaginacion() {
        JPanel paginacion = new JPanel(new FlowLayout(FlowLayout.CENTER, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM));
        paginacion.setOpaque(false);

        lblPagina.setFont(Fuentes.CUERPO);
        lblPagina.setForeground(Colores.TEXTO_SECUNDARIO);

        paginacion.add(btnAnterior);
        paginacion.add(lblPagina);
        paginacion.add(btnSiguiente);
        return paginacion;
    }

    private void cargar() {
        try {
            UsuarioFiltro filtro = new UsuarioFiltro(textoBuscar(), estadoSeleccionado());
            Pageable pageable = PageRequest.of(paginaActual, TAMANO_PAGINA,
                    Sort.by(Sort.Direction.ASC, "apellidos"));
            Page<UsuarioResponse> pagina = usuarioController.listar(filtro, pageable);

            modelo.setUsuarios(pagina.getContent());
            int total = pagina.getTotalPages();
            lblPagina.setText("Página " + (total == 0 ? 0 : paginaActual + 1) + " de " + total);
            btnAnterior.setEnabled(paginaActual > 0);
            btnSiguiente.setEnabled(paginaActual + 1 < total);
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cambiarPagina(int delta) {
        paginaActual += delta;
        cargar();
    }

    private String textoBuscar() {
        String texto = txtBuscar.getText().trim();
        return texto.isEmpty() ? null : texto;
    }

    private Estado estadoSeleccionado() {
        Object seleccion = cmbEstado.getSelectedItem();
        return seleccion instanceof Estado estado ? estado : null;
    }

    private void nuevo() {
        FormularioUsuario formulario = new FormularioUsuario(
                SwingUtilities.getWindowAncestor(this), usuarioController, rolController, null);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
        }
    }

    private void editar() {
        UsuarioResponse usuario = usuarioSeleccionado();
        if (usuario == null) {
            return;
        }
        FormularioUsuario formulario = new FormularioUsuario(
                SwingUtilities.getWindowAncestor(this), usuarioController, rolController, usuario);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
        }
    }

    private void cambiarEstado() {
        UsuarioResponse usuario = usuarioSeleccionado();
        if (usuario == null) {
            return;
        }
        Estado nuevo = usuario.estado() == Estado.ACTIVO ? Estado.INACTIVO : Estado.ACTIVO;
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Cambiar el usuario \"" + usuario.username() + "\" a " + nuevo + "?",
                "Confirmar", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            usuarioController.cambiarEstado(usuario.id(), new EstadoRequest(nuevo));
            cargar();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cambiarPassword() {
        UsuarioResponse usuario = usuarioSeleccionado();
        if (usuario == null) {
            return;
        }
        JPasswordField campo = new JPasswordField();
        int opcion = JOptionPane.showConfirmDialog(this, campo,
                "Nueva contraseña para " + usuario.username(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            usuarioController.cambiarPassword(usuario.id(),
                    new CambioPasswordRequest(new String(campo.getPassword())));
            JOptionPane.showMessageDialog(this, "Contraseña actualizada.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private UsuarioResponse usuarioSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return modelo.getUsuario(tabla.convertRowIndexToModel(fila));
    }

    private static JButton boton(String texto, java.awt.event.ActionListener listener) {
        JButton boton = new JButton(texto);
        boton.setFont(Fuentes.CUERPO_BOLD);
        boton.setFocusPainted(false);
        boton.addActionListener(listener);
        return boton;
    }
}
