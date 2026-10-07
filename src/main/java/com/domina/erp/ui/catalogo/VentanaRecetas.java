package com.domina.erp.ui.catalogo;

import com.domina.erp.catalogo.controller.ProductoController;
import com.domina.erp.catalogo.controller.RecetaController;
import com.domina.erp.catalogo.dto.DetalleRecetaResponse;
import com.domina.erp.catalogo.dto.RecetaResponse;
import com.domina.erp.catalogo.dto.VarianteResponse;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.shared.exception.NoEncontradoException;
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
import java.util.List;

@Lazy
@Component
public class VentanaRecetas extends JPanel implements PantallaModulo {

    private final ProductoController productoController;
    private final RecetaController recetaController;
    private final InsumoController insumoController;
    private final VarianteRecetaTableModel modelo = new VarianteRecetaTableModel();
    private final JTable tabla = new JTable(modelo);

    public VentanaRecetas(ProductoController productoController,
                          RecetaController recetaController,
                          InsumoController insumoController) {
        this.productoController = productoController;
        this.recetaController = recetaController;
        this.insumoController = insumoController;
        initUI();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.RECETAS;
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

        JLabel titulo = new JLabel("Recetas de productos preparados");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);
        acciones.add(boton("Editar receta", e -> editarReceta()));
        acciones.add(boton("Refrescar", e -> cargar()));

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setOpaque(false);
        encabezado.setBorder(BorderFactory.createEmptyBorder(0, 0, Metricas.ESPACIO_MD, 0));
        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(acciones, BorderLayout.EAST);

        tabla.setRowHeight(26);
        tabla.setFont(Fuentes.CUERPO);
        tabla.getTableHeader().setFont(Fuentes.CUERPO_BOLD);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(Colores.BORDE));

        add(encabezado, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    private void cargar() {
        try {
            modelo.setVariantes(productoController.listarVariantesPreparadas());
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void editarReceta() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione una variante preparada.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        VarianteResponse variante = modelo.getVariante(tabla.convertRowIndexToModel(fila));

        List<DetalleRecetaResponse> detalles = null;
        try {
            RecetaResponse receta = recetaController.obtenerPorVariante(variante.id());
            detalles = receta.insumos();
        } catch (NoEncontradoException ex) {
            detalles = null;
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
            return;
        }

        FormularioReceta formulario = new FormularioReceta(
                SwingUtilities.getWindowAncestor(this), recetaController, insumoController, variante, detalles);
        formulario.setVisible(true);
        if (formulario.isGuardado()) {
            cargar();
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
