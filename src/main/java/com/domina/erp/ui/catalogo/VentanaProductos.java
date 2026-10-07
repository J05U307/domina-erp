package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.controller.CategoriaController;
import com.domina.erp.catalogo.controller.ProductoController;
import com.domina.erp.catalogo.dto.CategoriaResponse;
import com.domina.erp.catalogo.dto.ProductoFiltro;
import com.domina.erp.catalogo.dto.ProductoResponse;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.inventario.controller.InsumoController;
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
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

@Lazy
@Component
public class VentanaProductos extends JPanel implements PantallaModulo {

    private static final int TAMANO_PAGINA = 10;

    private final ProductoController productoController;
    private final CategoriaController categoriaController;
    private final InsumoController insumoController;
    private final SesionUsuario sesionUsuario;

    private final ProductoTableModel productoModelo = new ProductoTableModel();
    private final JTable tablaProductos = new JTable(productoModelo);
    private final VarianteTableModel varianteModelo = new VarianteTableModel();
    private final JTable tablaVariantes = new JTable(varianteModelo);

    private final JTextField txtBuscar = new JTextField(14);
    private final JComboBox<Object> cmbEstado = new JComboBox<>(new Object[]{"Todos", Estado.ACTIVO, Estado.INACTIVO});
    private final JComboBox<Object> cmbCategoria = new JComboBox<>();
    private final JComboBox<Object> cmbTipo = new JComboBox<>(new Object[]{"Todos", TipoProducto.PREPARADO, TipoProducto.REVENTA});
    private final JLabel lblPagina = new JLabel();

    private final JButton btnNuevoProducto = boton("Nuevo producto", e -> nuevoProducto());
    private final JButton btnEditarProducto = boton("Editar producto", e -> editarProducto());
    private final JButton btnEstadoProducto = boton("Activar / Desactivar", e -> cambiarEstadoProducto());
    private final JButton btnNuevaVariante = boton("Nueva variante", e -> nuevaVariante());
    private final JButton btnEditarVariante = boton("Editar variante", e -> editarVariante());
    private final JButton btnEstadoVariante = boton("Activar / Desactivar variante", e -> cambiarEstadoVariante());

    private int paginaActual;

    private record ItemCategoriaFiltro(Long id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public VentanaProductos(ProductoController productoController,
                            CategoriaController categoriaController,
                            InsumoController insumoController,
                            SesionUsuario sesionUsuario) {
        this.productoController = productoController;
        this.categoriaController = categoriaController;
        this.insumoController = insumoController;
        this.sesionUsuario = sesionUsuario;
        initUI();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.PRODUCTOS;
    }

    @Override
    public JComponent componente() {
        return this;
    }

    @Override
    public void alMostrar() {
        boolean puedeEscribir = sesionUsuario.tieneRol(Roles.ADMINISTRADOR);
        btnNuevoProducto.setEnabled(puedeEscribir);
        btnEditarProducto.setEnabled(puedeEscribir);
        btnEstadoProducto.setEnabled(puedeEscribir);
        btnNuevaVariante.setEnabled(puedeEscribir);
        btnEditarVariante.setEnabled(puedeEscribir);
        btnEstadoVariante.setEnabled(puedeEscribir);

        cargarCategoriasFiltro();
        paginaActual = 0;
        cargarProductos();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(Colores.FONDO);
        setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_LG, Metricas.ESPACIO_LG, Metricas.ESPACIO_LG, Metricas.ESPACIO_LG));

        JLabel titulo = new JLabel("Productos y Variantes");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);
        titulo.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_MD, 0));
        add(titulo, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, crearSeccionProductos(), crearSeccionVariantes());
        split.setResizeWeight(0.55);
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        tablaProductos.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cargarVariantes();
            }
        });
    }

    private JPanel crearSeccionProductos() {
        JPanel seccion = new JPanel(new BorderLayout());
        seccion.setOpaque(false);

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, Metricas.ESPACIO_SM, 0));
        filtros.setOpaque(false);
        filtros.add(new JLabel("Buscar:"));
        filtros.add(txtBuscar);
        filtros.add(cmbEstado);
        filtros.add(cmbCategoria);
        filtros.add(cmbTipo);
        filtros.add(boton("Buscar", e -> {
            paginaActual = 0;
            cargarProductos();
        }));

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);
        acciones.add(btnNuevoProducto);
        acciones.add(btnEditarProducto);
        acciones.add(btnEstadoProducto);
        acciones.add(boton("Refrescar", e -> cargarProductos()));

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);
        encabezado.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_SM, 0));
        encabezado.add(filtros, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);

        configurarTabla(tablaProductos);
        JScrollPane scroll = new JScrollPane(tablaProductos);
        scroll.setBorder(BorderFactory.createLineBorder(Colores.BORDE));

        JPanel paginacion = new JPanel(new FlowLayout(FlowLayout.CENTER, Metricas.ESPACIO_SM, Metricas.ESPACIO_XS));
        paginacion.setOpaque(false);
        lblPagina.setFont(Fuentes.CUERPO);
        lblPagina.setForeground(Colores.TEXTO_SECUNDARIO);
        paginacion.add(boton("Anterior", e -> cambiarPagina(-1)));
        paginacion.add(lblPagina);
        paginacion.add(boton("Siguiente", e -> cambiarPagina(1)));

        seccion.add(encabezado, BorderLayout.NORTH);
        seccion.add(scroll, BorderLayout.CENTER);
        seccion.add(paginacion, BorderLayout.SOUTH);
        return seccion;
    }

    private JPanel crearSeccionVariantes() {
        JPanel seccion = new JPanel(new BorderLayout());
        seccion.setOpaque(false);
        seccion.setBorder(BorderFactory.createEmptyBorder(Metricas.ESPACIO_SM, 0, 0, 0));

        JLabel titulo = new JLabel("Variantes del producto seleccionado");
        titulo.setFont(Fuentes.CUERPO_BOLD);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);
        acciones.add(btnNuevaVariante);
        acciones.add(btnEditarVariante);
        acciones.add(btnEstadoVariante);

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);
        encabezado.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_SM, 0));
        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);

        configurarTabla(tablaVariantes);
        JScrollPane scroll = new JScrollPane(tablaVariantes);
        scroll.setBorder(BorderFactory.createLineBorder(Colores.BORDE));

        seccion.add(encabezado, BorderLayout.NORTH);
        seccion.add(scroll, BorderLayout.CENTER);
        return seccion;
    }

    private void configurarTabla(JTable tabla) {
        tabla.setRowHeight(26);
        tabla.setFont(Fuentes.CUERPO);
        tabla.getTableHeader().setFont(Fuentes.CUERPO_BOLD);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
    }

    private void cargarCategoriasFiltro() {
        cmbCategoria.removeAllItems();
        cmbCategoria.addItem(new ItemCategoriaFiltro(null, "Todas"));
        try {
            for (CategoriaResponse categoria : categoriaController.listar()) {
                cmbCategoria.addItem(new ItemCategoriaFiltro(categoria.id(), categoria.nombre()));
            }
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cargarProductos() {
        try {
            ItemCategoriaFiltro categoria = (ItemCategoriaFiltro) cmbCategoria.getSelectedItem();
            Object tipoSeleccionado = cmbTipo.getSelectedItem();
            TipoProducto tipo = tipoSeleccionado instanceof TipoProducto t ? t : null;

            ProductoFiltro filtro = new ProductoFiltro(
                    textoBuscar(), estadoSeleccionado(), categoria == null ? null : categoria.id(), tipo);
            Pageable pageable = PageRequest.of(paginaActual, TAMANO_PAGINA, Sort.by("nombre").ascending());
            Page<ProductoResponse> pagina = productoController.listar(filtro, pageable);

            productoModelo.setProductos(pagina.getContent());
            int total = pagina.getTotalPages();
            lblPagina.setText("Página " + (total == 0 ? 0 : paginaActual + 1) + " de " + total);

            if (!pagina.getContent().isEmpty()) {
                tablaProductos.setRowSelectionInterval(0, 0);
            } else {
                varianteModelo.setVariantes(null);
            }
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cargarVariantes() {
        ProductoResponse producto = productoSeleccionado();
        if (producto == null) {
            varianteModelo.setVariantes(null);
            return;
        }
        try {
            varianteModelo.setVariantes(productoController.listarVariantes(producto.id()));
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cambiarPagina(int delta) {
        paginaActual += delta;
        cargarProductos();
    }

    private String textoBuscar() {
        String texto = txtBuscar.getText().trim();
        return texto.isEmpty() ? null : texto;
    }

    private Estado estadoSeleccionado() {
        Object seleccion = cmbEstado.getSelectedItem();
        return seleccion instanceof Estado estado ? estado : null;
    }

    private ProductoResponse productoSeleccionado() {
        int fila = tablaProductos.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        return productoModelo.getProducto(tablaProductos.convertRowIndexToModel(fila));
    }

    private VarianteResponse varianteSeleccionada() {
        int fila = tablaVariantes.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        return varianteModelo.getVariante(tablaVariantes.convertRowIndexToModel(fila));
    }

    private void nuevoProducto() {
        FormularioProducto formulario = new FormularioProducto(
                SwingUtilities.getWindowAncestor(this), productoController, categoriaController, null);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargarProductos();
        }
    }

    private void editarProducto() {
        ProductoResponse producto = productoSeleccionado();
        if (producto == null) {
            aviso("Seleccione un producto.");
            return;
        }
        FormularioProducto formulario = new FormularioProducto(
                SwingUtilities.getWindowAncestor(this), productoController, categoriaController, producto);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargarProductos();
        }
    }

    private void cambiarEstadoProducto() {
        ProductoResponse producto = productoSeleccionado();
        if (producto == null) {
            aviso("Seleccione un producto.");
            return;
        }
        Estado nuevo = producto.estado() == Estado.ACTIVO ? Estado.INACTIVO : Estado.ACTIVO;
        if (!confirmar("¿Cambiar el producto \"" + producto.nombre() + "\" a " + nuevo + "?")) {
            return;
        }
        try {
            productoController.cambiarEstado(producto.id(), new EstadoRequest(nuevo));
            cargarProductos();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void nuevaVariante() {
        ProductoResponse producto = productoSeleccionado();
        if (producto == null) {
            aviso("Seleccione un producto para agregar variantes.");
            return;
        }
        FormularioVariante formulario = new FormularioVariante(
                SwingUtilities.getWindowAncestor(this), productoController, insumoController, producto, null);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargarVariantes();
        }
    }

    private void editarVariante() {
        ProductoResponse producto = productoSeleccionado();
        VarianteResponse variante = varianteSeleccionada();
        if (producto == null || variante == null) {
            aviso("Seleccione una variante.");
            return;
        }
        FormularioVariante formulario = new FormularioVariante(
                SwingUtilities.getWindowAncestor(this), productoController, insumoController, producto, variante);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargarVariantes();
        }
    }

    private void cambiarEstadoVariante() {
        VarianteResponse variante = varianteSeleccionada();
        if (variante == null) {
            aviso("Seleccione una variante.");
            return;
        }
        Estado nuevo = variante.estado() == Estado.ACTIVO ? Estado.INACTIVO : Estado.ACTIVO;
        if (!confirmar("¿Cambiar la variante \"" + variante.nombre() + "\" a " + nuevo + "?")) {
            return;
        }
        try {
            productoController.cambiarEstadoVariante(variante.id(), new EstadoRequest(nuevo));
            cargarVariantes();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private boolean confirmar(String mensaje) {
        return JOptionPane.showConfirmDialog(this, mensaje, "Confirmar",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private void aviso(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
    }

    private static JButton boton(String texto, java.awt.event.ActionListener listener) {
        JButton boton = new JButton(texto);
        boton.setFont(Fuentes.CUERPO_BOLD);
        boton.setFocusPainted(false);
        boton.addActionListener(listener);
        return boton;
    }
}
