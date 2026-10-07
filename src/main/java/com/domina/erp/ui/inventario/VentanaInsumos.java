package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.controller.UnidadMedidaController;
import com.domina.erp.inventario.dto.InsumoFiltro;
import com.domina.erp.inventario.dto.InsumoResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

@Lazy
@Component
public class VentanaInsumos extends JPanel implements PantallaModulo {

    private static final int TAMANO_PAGINA = 10;

    private final InsumoController insumoController;
    private final UnidadMedidaController unidadMedidaController;
    private final SesionUsuario sesionUsuario;
    private final InsumoTableModel modelo = new InsumoTableModel();
    private final JTable tabla = new JTable(modelo);

    private final JTextField txtBuscar = new JTextField(16);
    private final JComboBox<Object> cmbEstado = new JComboBox<>(new Object[]{"Todos", Estado.ACTIVO, Estado.INACTIVO});
    private final JCheckBox chkBajoStock = new JCheckBox("Solo bajo stock");
    private final JLabel lblPagina = new JLabel();
    private final JButton btnAnterior = boton("Anterior", e -> cambiarPagina(-1));
    private final JButton btnSiguiente = boton("Siguiente", e -> cambiarPagina(1));
    private final JButton btnNuevo = boton("Nuevo", e -> nuevo());
    private final JButton btnEditar = boton("Editar", e -> editar());
    private final JButton btnEstado = boton("Activar / Desactivar", e -> cambiarEstado());

    private int paginaActual;

    public VentanaInsumos(InsumoController insumoController,
                          UnidadMedidaController unidadMedidaController,
                          SesionUsuario sesionUsuario) {
        this.insumoController = insumoController;
        this.unidadMedidaController = unidadMedidaController;
        this.sesionUsuario = sesionUsuario;
        initUI();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.INSUMOS;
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
        JPanel superior = new JPanel(new BorderLayout());
        superior.setOpaque(false);
        superior.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_MD, 0));

        JLabel titulo = new JLabel("Insumos");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, Metricas.ESPACIO_SM, 0));
        filtros.setOpaque(false);
        filtros.add(new JLabel("Buscar:"));
        filtros.add(txtBuscar);
        filtros.add(cmbEstado);
        filtros.add(chkBajoStock);
        filtros.add(boton("Buscar", e -> {
            paginaActual = 0;
            cargar();
        }));

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);
        acciones.add(btnNuevo);
        acciones.add(btnEditar);
        acciones.add(btnEstado);
        acciones.add(boton("Refrescar", e -> cargar()));

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);
        encabezado.add(titulo, BorderLayout.NORTH);
        encabezado.add(filtros, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);

        superior.add(encabezado, BorderLayout.CENTER);
        return superior;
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
            InsumoFiltro filtro = new InsumoFiltro(textoBuscar(), estadoSeleccionado(), chkBajoStock.isSelected());
            Pageable pageable = PageRequest.of(paginaActual, TAMANO_PAGINA, Sort.by("nombre").ascending());
            Page<InsumoResponse> pagina = insumoController.listar(filtro, pageable);

            modelo.setInsumos(pagina.getContent());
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
        FormularioInsumo formulario = new FormularioInsumo(
                SwingUtilities.getWindowAncestor(this), insumoController, unidadMedidaController, null);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
        }
    }

    private void editar() {
        InsumoResponse insumo = insumoSeleccionado();
        if (insumo == null) {
            return;
        }
        FormularioInsumo formulario = new FormularioInsumo(
                SwingUtilities.getWindowAncestor(this), insumoController, unidadMedidaController, insumo);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
        }
    }

    private void cambiarEstado() {
        InsumoResponse insumo = insumoSeleccionado();
        if (insumo == null) {
            return;
        }
        Estado nuevo = insumo.estado() == Estado.ACTIVO ? Estado.INACTIVO : Estado.ACTIVO;
        int opcion = JOptionPane.showConfirmDialog(this,
                "¿Cambiar el insumo \"" + insumo.nombre() + "\" a " + nuevo + "?",
                "Confirmar", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            insumoController.cambiarEstado(insumo.id(), new EstadoRequest(nuevo));
            cargar();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private InsumoResponse insumoSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un insumo.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return modelo.getInsumo(tabla.convertRowIndexToModel(fila));
    }

    private static JButton boton(String texto, java.awt.event.ActionListener listener) {
        JButton boton = new JButton(texto);
        boton.setFont(Fuentes.CUERPO_BOLD);
        boton.setFocusPainted(false);
        boton.addActionListener(listener);
        return boton;
    }
}
