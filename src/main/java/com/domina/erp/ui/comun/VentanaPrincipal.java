package com.domina.erp.ui.comun;

import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.seguridad.service.AuthService;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import com.domina.erp.ui.comun.theme.Colores;
import com.domina.erp.ui.comun.theme.Fuentes;
import com.domina.erp.ui.comun.theme.Metricas;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Lazy
@Component
public class VentanaPrincipal extends JFrame {

    private final SesionUsuario sesionUsuario;
    private final AuthService authService;
    private final Map<String, PantallaModulo> pantallas = new LinkedHashMap<>();

    private final Map<String, JButton> botonesPorPagina = new LinkedHashMap<>();
    private JPanel menuContainer;
    private JPanel contentPanel;
    private CardLayout cardLayout;
    private JLabel lblTituloPagina;
    private JLabel lblNombreUsuario;
    private JLabel lblRolUsuario;
    private JLabel lblAvatar;
    private JButton botonActivo;

    private Runnable alCerrarSesion = () -> {
    };

    public VentanaPrincipal(SesionUsuario sesionUsuario,
                            AuthService authService,
                            List<PantallaModulo> pantallasDisponibles) {
        this.sesionUsuario = sesionUsuario;
        this.authService = authService;
        for (PantallaModulo pantalla : pantallasDisponibles) {
            this.pantallas.put(pantalla.pagina().name(), pantalla);
        }
        initUI();
    }

    public void setAlCerrarSesion(Runnable alCerrarSesion) {
        this.alCerrarSesion = alCerrarSesion;
    }

    private void initUI() {
        setTitle("Domina ERP - Café de Especialidad");
        setSize(1280, 720);
        setMinimumSize(new Dimension(1024, 600));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(crearSidebar(), BorderLayout.WEST);

        JPanel areaPrincipal = new JPanel(new BorderLayout());
        areaPrincipal.add(crearTopbar(), BorderLayout.NORTH);

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(Colores.FONDO);
        areaPrincipal.add(contentPanel, BorderLayout.CENTER);

        add(areaPrincipal, BorderLayout.CENTER);
    }

    public void abrir() {
        sesionUsuario.requerirSesion();
        UsuarioSesionResponse usuario = sesionUsuario.getUsuario();

        lblNombreUsuario.setText(usuario.nombres() + " " + usuario.apellidos());
        lblRolUsuario.setText(usuario.rol());
        lblAvatar.setText(iniciales(usuario));

        construirMenu(usuario.rol());
        setVisible(true);
    }

    private void construirMenu(String rol) {
        menuContainer.removeAll();
        contentPanel.removeAll();
        botonesPorPagina.clear();
        botonActivo = null;

        Map<String, List<PaginaMenu>> porModulo = new LinkedHashMap<>();
        for (PaginaMenu pagina : PaginaMenu.values()) {
            if (pagina.visiblePara(rol)) {
                porModulo.computeIfAbsent(pagina.modulo(), k -> new ArrayList<>()).add(pagina);
            }
        }

        boolean primero = true;
        for (Map.Entry<String, List<PaginaMenu>> entrada : porModulo.entrySet()) {
            JPanel submenu = new JPanel();
            submenu.setLayout(new BoxLayout(submenu, BoxLayout.Y_AXIS));
            submenu.setOpaque(false);

            for (PaginaMenu pagina : entrada.getValue()) {
                JButton boton = crearBotonPagina(pagina);
                botonesPorPagina.put(pagina.name(), boton);
                submenu.add(boton);
                submenu.add(Box.createRigidArea(new Dimension(0, Metricas.ESPACIO_XS)));

                PantallaModulo pantalla = pantallas.get(pagina.name());
                if (pantalla != null) {
                    contentPanel.add(pantalla.componente(), pagina.name());
                } else {
                    contentPanel.add(crearPlaceholder(pagina.titulo()), pagina.name());
                }
            }

            menuContainer.add(crearGrupoAcordeon(entrada.getKey(), submenu, primero));
            menuContainer.add(Box.createRigidArea(new Dimension(0, Metricas.ESPACIO_SM)));
            primero = false;
        }

        menuContainer.revalidate();
        menuContainer.repaint();
        contentPanel.revalidate();
        contentPanel.repaint();

        PaginaMenu inicial = porModulo.values().stream()
                .findFirst()
                .map(lista -> lista.get(0))
                .orElse(null);
        if (inicial != null) {
            seleccionar(inicial);
        }
    }

    private void seleccionar(PaginaMenu pagina) {
        botonActivo = botonesPorPagina.get(pagina.name());
        lblTituloPagina.setText(pagina.titulo());
        cardLayout.show(contentPanel, pagina.name());
        botonesPorPagina.values().forEach(JComponent::repaint);

        PantallaModulo pantalla = pantallas.get(pagina.name());
        if (pantalla != null) {
            pantalla.alMostrar();
        }
    }

    private JPanel crearSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(Metricas.ANCHO_SIDEBAR, getHeight()));
        sidebar.setBackground(Colores.SIDEBAR);
        sidebar.add(crearHeaderMarca(), BorderLayout.NORTH);

        menuContainer = new JPanel();
        menuContainer.setLayout(new BoxLayout(menuContainer, BoxLayout.Y_AXIS));
        menuContainer.setOpaque(false);
        menuContainer.setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_SM, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM, Metricas.ESPACIO_SM));

        JScrollPane scroll = new JScrollPane(menuContainer);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        sidebar.add(scroll, BorderLayout.CENTER);

        sidebar.add(crearFooterEstado(), BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel crearHeaderMarca() {
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_LG, Metricas.ESPACIO_MD, Metricas.ESPACIO_MD, Metricas.ESPACIO_MD));

        JLabel lblLogo = new JLabel("DOMINA ERP");
        lblLogo.setFont(Fuentes.SUBTITULO);
        lblLogo.setForeground(Colores.TEXTO_SOBRE_OSCURO);

        JLabel lblSub = new JLabel("Café de Especialidad");
        lblSub.setFont(Fuentes.PEQUENA);
        lblSub.setForeground(Colores.TEXTO_SIDEBAR_MUTED);

        header.add(lblLogo);
        header.add(lblSub);
        return header;
    }

    private JPanel crearFooterEstado() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, Metricas.ESPACIO_SM, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_MD, Metricas.ESPACIO_LG, Metricas.ESPACIO_MD, Metricas.ESPACIO_LG));

        JLabel punto = new JLabel("\u25CF");
        punto.setFont(new Font(Fuentes.FAMILIA, Font.BOLD, 14));
        punto.setForeground(Colores.EXITO);

        JLabel texto = new JLabel("Sistema operativo");
        texto.setFont(Fuentes.PEQUENA);
        texto.setForeground(Colores.TEXTO_SIDEBAR_MUTED);

        footer.add(punto);
        footer.add(texto);
        return footer;
    }

    private JPanel crearTopbar() {
        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setPreferredSize(new Dimension(getWidth(), Metricas.ALTURA_TOPBAR));
        topbar.setBackground(Colores.SUPERFICIE);
        topbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Colores.BORDE));

        lblTituloPagina = new JLabel("");
        lblTituloPagina.setFont(Fuentes.SUBTITULO);
        lblTituloPagina.setForeground(Colores.TEXTO_PRINCIPAL);
        lblTituloPagina.setBorder(BorderFactory.createEmptyBorder(0, Metricas.ESPACIO_LG, 0, 0));

        JPanel panelUsuario = new JPanel(new FlowLayout(FlowLayout.RIGHT, Metricas.ESPACIO_MD, 10));
        panelUsuario.setOpaque(false);
        panelUsuario.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, Metricas.ESPACIO_MD));

        lblAvatar = new JLabel("", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Colores.PRIMARIO);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lblAvatar.setPreferredSize(new Dimension(36, 36));
        lblAvatar.setFont(Fuentes.CUERPO_BOLD);
        lblAvatar.setForeground(Color.WHITE);

        JPanel infoUsuario = new JPanel(new GridLayout(2, 1));
        infoUsuario.setOpaque(false);

        lblNombreUsuario = new JLabel("");
        lblNombreUsuario.setFont(Fuentes.CUERPO_BOLD);
        lblNombreUsuario.setForeground(Colores.TEXTO_PRINCIPAL);

        lblRolUsuario = new JLabel("");
        lblRolUsuario.setFont(Fuentes.PEQUENA);
        lblRolUsuario.setForeground(Colores.TEXTO_MUTED);

        infoUsuario.add(lblNombreUsuario);
        infoUsuario.add(lblRolUsuario);

        JButton btnOpciones = new JButton("\u25BC");
        btnOpciones.setFont(new Font(Fuentes.FAMILIA, Font.PLAIN, 10));
        btnOpciones.setForeground(Colores.TEXTO_MUTED);
        btnOpciones.setFocusPainted(false);
        btnOpciones.setContentAreaFilled(false);
        btnOpciones.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        btnOpciones.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPopupMenu menuUsuario = new JPopupMenu();
        JMenuItem itemCerrarSesion = new JMenuItem("Cerrar sesión");
        itemCerrarSesion.addActionListener(e -> cerrarSesion());
        menuUsuario.add(itemCerrarSesion);

        btnOpciones.addActionListener(e ->
                menuUsuario.show(btnOpciones, 0, btnOpciones.getHeight()));

        panelUsuario.add(lblAvatar);
        panelUsuario.add(infoUsuario);
        panelUsuario.add(btnOpciones);

        topbar.add(lblTituloPagina, BorderLayout.WEST);
        topbar.add(panelUsuario, BorderLayout.EAST);
        return topbar;
    }

    private void cerrarSesion() {
        authService.cerrarSesion();
        setVisible(false);
        alCerrarSesion.run();
    }

    private JPanel crearGrupoAcordeon(String titulo, JPanel submenu, boolean expandido) {
        JPanel grupo = new JPanel();
        grupo.setLayout(new BoxLayout(grupo, BoxLayout.Y_AXIS));
        grupo.setOpaque(false);

        JButton cabecera = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Colores.HOVER : Colores.CATEGORIA);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                        Metricas.RADIO_MENU, Metricas.RADIO_MENU));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        cabecera.setLayout(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.setContentAreaFilled(false);
        cabecera.setFocusPainted(false);
        cabecera.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        cabecera.setMaximumSize(new Dimension(Metricas.ANCHO_SIDEBAR - 20, 40));
        cabecera.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cabecera.setAlignmentX(JComponent.LEFT_ALIGNMENT);

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(Fuentes.CUERPO_BOLD);
        lblTitulo.setForeground(Colores.TEXTO_SOBRE_OSCURO);

        JLabel lblFlecha = new JLabel(expandido ? "\u25BC" : "\u25B6");
        lblFlecha.setFont(new Font(Fuentes.FAMILIA, Font.PLAIN, 10));
        lblFlecha.setForeground(Colores.TEXTO_SIDEBAR_MUTED);

        cabecera.add(lblTitulo, BorderLayout.WEST);
        cabecera.add(lblFlecha, BorderLayout.EAST);

        submenu.setVisible(expandido);
        submenu.setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_XS, Metricas.ESPACIO_MD, 0, 0));

        cabecera.addActionListener(e -> {
            boolean visible = submenu.isVisible();
            submenu.setVisible(!visible);
            lblFlecha.setText(!visible ? "\u25BC" : "\u25B6");
            grupo.revalidate();
            grupo.repaint();
        });

        grupo.add(cabecera);
        grupo.add(submenu);
        return grupo;
    }

    private JButton crearBotonPagina(PaginaMenu pagina) {
        JButton boton = new JButton(pagina.titulo()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (this == botonActivo) {
                    g2.setColor(Colores.PRIMARIO);
                } else if (getModel().isRollover()) {
                    g2.setColor(Colores.HOVER);
                } else {
                    g2.setColor(Colores.SIDEBAR);
                }

                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                        Metricas.RADIO_MENU, Metricas.RADIO_MENU));
                g2.dispose();
                super.paintComponent(g);
            }
        };

        boton.setFont(Fuentes.CUERPO);
        boton.setForeground(Colores.TEXTO_SIDEBAR);
        boton.setHorizontalAlignment(SwingConstants.LEFT);
        boton.setOpaque(false);
        boton.setContentAreaFilled(false);
        boton.setFocusPainted(false);
        boton.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        boton.setMaximumSize(new Dimension(Metricas.ANCHO_SIDEBAR - 40, 32));
        boton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        boton.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        boton.addActionListener(e -> seleccionar(pagina));
        return boton;
    }

    private JPanel crearPlaceholder(String titulo) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Colores.FONDO);
        panel.setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_XL, Metricas.ESPACIO_XL, Metricas.ESPACIO_XL, Metricas.ESPACIO_XL));

        JLabel etiqueta = new JLabel("Módulo: " + titulo);
        etiqueta.setFont(Fuentes.TITULO);
        etiqueta.setForeground(Colores.TEXTO_PRINCIPAL);

        JLabel pendiente = new JLabel("Pantalla pendiente de implementación");
        pendiente.setFont(Fuentes.CUERPO);
        pendiente.setForeground(Colores.TEXTO_MUTED);

        JPanel contenedor = new JPanel(new GridLayout(2, 1, 0, Metricas.ESPACIO_SM));
        contenedor.setOpaque(false);
        contenedor.add(etiqueta);
        contenedor.add(pendiente);

        panel.add(contenedor, BorderLayout.NORTH);
        return panel;
    }

    private String iniciales(UsuarioSesionResponse usuario) {
        String nombres = usuario.nombres() == null ? "" : usuario.nombres().trim();
        String apellidos = usuario.apellidos() == null ? "" : usuario.apellidos().trim();
        String inicialNombre = nombres.isEmpty() ? "" : nombres.substring(0, 1);
        String inicialApellido = apellidos.isEmpty() ? "" : apellidos.substring(0, 1);
        return (inicialNombre + inicialApellido).toUpperCase();
    }
}
