package com.domina.erp.ui.inventario;

import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.dto.InsumoResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.comun.Dialogos;
import com.domina.erp.ui.comun.PantallaModulo;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import com.domina.erp.ui.comun.theme.Colores;
import com.domina.erp.ui.comun.theme.Fuentes;
import com.domina.erp.ui.comun.theme.Metricas;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
public class VentanaMermasAjustes extends JPanel implements PantallaModulo {

    private final InsumoController insumoController;
    private final SesionUsuario sesionUsuario;
    private final InsumoTableModel modelo = new InsumoTableModel();
    private final JTable tabla = new JTable(modelo);

    private final JButton btnMerma = boton("Registrar merma", e -> registrar(false));
    private final JButton btnAjuste = boton("Registrar ajuste", e -> registrar(true));

    public VentanaMermasAjustes(InsumoController insumoController, SesionUsuario sesionUsuario) {
        this.insumoController = insumoController;
        this.sesionUsuario = sesionUsuario;
        initUI();
    }

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.MERMAS_AJUSTES;
    }

    @Override
    public JComponent componente() {
        return this;
    }

    @Override
    public void alMostrar() {
        boolean puedeRegistrar = sesionUsuario.tieneRol(Roles.ADMINISTRADOR, Roles.ALMACEN);
        btnMerma.setEnabled(puedeRegistrar);
        btnAjuste.setEnabled(puedeRegistrar);
        cargar();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(Colores.FONDO);
        setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_LG, Metricas.ESPACIO_LG, Metricas.ESPACIO_LG, Metricas.ESPACIO_LG));

        JLabel titulo = new JLabel("Mermas y Ajustes de Inventario");
        titulo.setFont(Fuentes.SUBTITULO);
        titulo.setForeground(Colores.TEXTO_PRINCIPAL);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_SM, 0));
        acciones.setOpaque(false);
        acciones.add(btnMerma);
        acciones.add(btnAjuste);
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
            modelo.setInsumos(insumoController.listar(null,
                    PageRequest.of(0, 500, Sort.by("nombre").ascending())).getContent());
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void registrar(boolean esAjuste) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un insumo.",
                    "Domina ERP", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        InsumoResponse insumo = modelo.getInsumo(tabla.convertRowIndexToModel(fila));
        FormularioMovimiento formulario = new FormularioMovimiento(
                SwingUtilities.getWindowAncestor(this), insumoController, insumo, esAjuste);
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
