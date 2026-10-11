package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.inventario.dto.MovimientoFiltro;
import com.domina.erp.inventario.dto.MovimientoInventarioResponse;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.exception.ValidacionException;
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
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Lazy
@Component
public class VentanaMovimientos extends JPanel implements PantallaModulo {

    private static final int TAMANO_PAGINA = 15;

    private final InsumoController insumoController;
    private final MovimientoTableModel modelo = new MovimientoTableModel();
    private final JTable tabla = new JTable(modelo);

    private final JComboBox<Object> cmbInsumo = new JComboBox<>();
    private final JComboBox<Object> cmbTipo = new JComboBox<>();
    private final JTextField txtDesde = new JTextField(10);
    private final JTextField txtHasta = new JTextField(10);
    private final JLabel lblPagina = new JLabel();

    private int paginaActual;

    private record ItemInsumo(Long id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public VentanaMovimientos(InsumoController insumoController) {
        this.insumoController = insumoController;
        initUI();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.MOVIMIENTOS;
    }

    @Override
    public JComponent componente() {
        return this;
    }

    @Override
    public void alMostrar() {
        cargarInsumos();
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

        JPanel paginacion = new JPanel(new FlowLayout(FlowLayout.CENTER, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM));
        paginacion.setOpaque(false);
        lblPagina.setFont(Fuentes.CUERPO);
        lblPagina.setForeground(Colores.TEXTO_SECUNDARIO);
        paginacion.add(boton("Anterior", e -> cambiarPagina(-1)));
        paginacion.add(lblPagina);
        paginacion.add(boton("Siguiente", e -> cambiarPagina(1)));
        add(paginacion, BorderLayout.SOUTH);
    }

    private JPanel crearEncabezado() {
        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);
        encabezado.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_MD, 0));

        JLabel titulo = new JLabel("Movimientos de Inventario");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);

        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, Metricas.ESPACIO_SM, 0));
        filtros.setOpaque(false);
        filtros.add(new JLabel("Insumo:"));
        filtros.add(cmbInsumo);
        filtros.add(new JLabel("Desde (aaaa-mm-dd):"));
        filtros.add(txtDesde);
        filtros.add(new JLabel("Hasta:"));
        filtros.add(txtHasta);
        filtros.add(new JLabel("Tipo:"));
        filtros.add(cmbTipo);
        filtros.add(boton("Buscar", e -> {
            paginaActual = 0;
            cargar();
        }));

        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setOpaque(false);
        contenedor.add(titulo, BorderLayout.NORTH);
        contenedor.add(filtros, BorderLayout.WEST);
        encabezado.add(contenedor, BorderLayout.CENTER);
        return encabezado;
    }

    private void cargarInsumos() {
        cmbInsumo.removeAllItems();
        cmbInsumo.addItem("Todos");
        cmbTipo.removeAllItems();
        cmbTipo.addItem("Todos");
        for (TipoMovimiento tipo : TipoMovimiento.values()) {
            cmbTipo.addItem(tipo);
        }
        try {
            for (InsumoResponse insumo : insumoController.listar(null,
                    PageRequest.of(0, 500, Sort.by("nombre").ascending())).getContent()) {
                cmbInsumo.addItem(new ItemInsumo(insumo.id(), insumo.nombre()));
            }
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cargar() {
        try {
            Object insumoSeleccionado = cmbInsumo.getSelectedItem();
            Long idInsumo = insumoSeleccionado instanceof ItemInsumo item ? item.id() : null;
            Object tipoSeleccionado = cmbTipo.getSelectedItem();
            TipoMovimiento tipo = tipoSeleccionado instanceof TipoMovimiento t ? t : null;

            MovimientoFiltro filtro = new MovimientoFiltro(
                    parsearFecha(txtDesde.getText()), parsearFecha(txtHasta.getText()), tipo);
            Pageable pageable = PageRequest.of(paginaActual, TAMANO_PAGINA,
                    Sort.by(Sort.Direction.DESC, "fecha"));
            Page<MovimientoInventarioResponse> pagina =
                    insumoController.listarMovimientos(idInsumo, filtro, pageable);

            modelo.setMovimientos(pagina.getContent());
            int total = pagina.getTotalPages();
            lblPagina.setText("Página " + (total == 0 ? 0 : paginaActual + 1) + " de " + total);
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void cambiarPagina(int delta) {
        paginaActual += delta;
        cargar();
    }

    private LocalDate parsearFecha(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException ex) {
            throw new ValidacionException("Fecha inválida: use el formato aaaa-mm-dd");
        }
    }

    private static JButton boton(String texto, java.awt.event.ActionListener listener) {
        JButton boton = new JButton(texto);
        boton.setFont(Fuentes.CUERPO_BOLD);
        boton.setFocusPainted(false);
        boton.addActionListener(listener);
        return boton;
    }
}
