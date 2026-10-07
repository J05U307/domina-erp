package com.domina.erp.ui.comun;

import com.domina.erp.seguridad.controller.AuthController;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.comun.theme.Colores;
import com.domina.erp.ui.comun.theme.Fuentes;
import com.domina.erp.ui.comun.theme.Metricas;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

@Lazy
@Component
public class VentanaLogin extends JFrame {

    private final AuthController authController;
    private final VentanaPrincipal ventanaPrincipal;

    private JTextField txtUsuario;
    private JPasswordField txtPassword;
    private JButton btnIngresar;

    public VentanaLogin(AuthController authController, VentanaPrincipal ventanaPrincipal) {
        this.authController = authController;
        this.ventanaPrincipal = ventanaPrincipal;
        initUI();
    }

    private void initUI() {
        setTitle("Domina ERP - Iniciar Sesión");
        setSize(840, 520);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        setLayout(new GridLayout(1, 2));

        add(crearPanelMarca());
        add(crearPanelFormulario());
    }

    private JPanel crearPanelMarca() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setPaint(new GradientPaint(
                        0, 0, Colores.GRADIENTE_INICIO,
                        getWidth(), getHeight(), Colores.GRADIENTE_FIN));
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.dispose();
            }
        };
        panel.setLayout(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(
                Metricas.ESPACIO_XL, Metricas.ESPACIO_XL, Metricas.ESPACIO_XL, Metricas.ESPACIO_XL));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.CENTER;

        JLabel lblLogo = new JLabel("DOMINA");
        lblLogo.setFont(Fuentes.LOGO);
        lblLogo.setForeground(Colores.TEXTO_SOBRE_OSCURO);
        panel.add(lblLogo, gbc);

        gbc.gridy = 1;
        gbc.insets = new Insets(Metricas.ESPACIO_SM, 0, 0, 0);
        JLabel lblSubtitulo = new JLabel("Café de Especialidad");
        lblSubtitulo.setFont(Fuentes.CUERPO);
        lblSubtitulo.setForeground(Colores.TEXTO_SIDEBAR_MUTED);
        panel.add(lblSubtitulo, gbc);

        return panel;
    }

    private JPanel crearPanelFormulario() {
        JPanel panel = new JPanel(null);
        panel.setBackground(Colores.SUPERFICIE);

        JLabel lblBienvenido = new JLabel("Bienvenido");
        lblBienvenido.setFont(Fuentes.TITULO);
        lblBienvenido.setForeground(Colores.TEXTO_PRINCIPAL);
        lblBienvenido.setBounds(50, 60, 320, 34);
        panel.add(lblBienvenido);

        JLabel lblInstrucciones = new JLabel("Ingresa tus credenciales para acceder");
        lblInstrucciones.setFont(Fuentes.CUERPO);
        lblInstrucciones.setForeground(Colores.TEXTO_MUTED);
        lblInstrucciones.setBounds(50, 96, 320, 20);
        panel.add(lblInstrucciones);

        JLabel lblUsuario = new JLabel("Usuario");
        lblUsuario.setFont(Fuentes.ETIQUETA);
        lblUsuario.setForeground(Colores.TEXTO_SECUNDARIO);
        lblUsuario.setBounds(50, 150, 320, 18);
        panel.add(lblUsuario);

        txtUsuario = crearCampoTexto();
        txtUsuario.setBounds(50, 172, 300, Metricas.ALTURA_CAMPO);
        panel.add(txtUsuario);

        JLabel lblPassword = new JLabel("Contraseña");
        lblPassword.setFont(Fuentes.ETIQUETA);
        lblPassword.setForeground(Colores.TEXTO_SECUNDARIO);
        lblPassword.setBounds(50, 228, 320, 18);
        panel.add(lblPassword);

        txtPassword = crearCampoPassword();
        txtPassword.setBounds(50, 250, 300, Metricas.ALTURA_CAMPO);
        panel.add(txtPassword);

        btnIngresar = crearBoton("Iniciar Sesión");
        btnIngresar.setBounds(50, 320, 300, Metricas.ALTURA_BOTON);
        btnIngresar.addActionListener(e -> autenticar());
        txtPassword.addActionListener(e -> autenticar());
        panel.add(btnIngresar);

        return panel;
    }

    private void autenticar() {
        try {
            String usuario = txtUsuario.getText().trim();
            String password = new String(txtPassword.getPassword());
            authController.iniciarSesion(new LoginRequest(usuario, password));

            ventanaPrincipal.setAlCerrarSesion(this::volverAMostrar);
            setVisible(false);
            ventanaPrincipal.abrir();
        } catch (NegocioException ex) {
            Dialogos.mostrarError(this, ex);
        }
    }

    private void volverAMostrar() {
        txtUsuario.setText("");
        txtPassword.setText("");
        setVisible(true);
        txtUsuario.requestFocusInWindow();
    }

    private JTextField crearCampoTexto() {
        JTextField campo = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Colores.CAMPO_FONDO);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                        Metricas.RADIO_BORDE, Metricas.RADIO_BORDE));
                g2.setColor(Colores.BORDE);
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1,
                        Metricas.RADIO_BORDE, Metricas.RADIO_BORDE));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        estiloCampo(campo);
        return campo;
    }

    private JPasswordField crearCampoPassword() {
        JPasswordField campo = new JPasswordField() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Colores.CAMPO_FONDO);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                        Metricas.RADIO_BORDE, Metricas.RADIO_BORDE));
                g2.setColor(Colores.BORDE);
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1,
                        Metricas.RADIO_BORDE, Metricas.RADIO_BORDE));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        estiloCampo(campo);
        return campo;
    }

    private void estiloCampo(JTextField campo) {
        campo.setOpaque(false);
        campo.setFont(Fuentes.CUERPO);
        campo.setForeground(Colores.TEXTO_PRINCIPAL);
        campo.setCaretColor(Colores.PRIMARIO);
        campo.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
    }

    private JButton crearBoton(String texto) {
        JButton boton = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (getModel().isPressed()) {
                    g2.setColor(Colores.PRIMARIO_PRESIONADO);
                } else if (getModel().isRollover()) {
                    g2.setColor(Colores.PRIMARIO_HOVER);
                } else {
                    g2.setColor(Colores.PRIMARIO);
                }

                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                        Metricas.RADIO_BOTON, Metricas.RADIO_BOTON));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        boton.setOpaque(false);
        boton.setContentAreaFilled(false);
        boton.setFocusPainted(false);
        boton.setBorderPainted(false);
        boton.setForeground(Color.WHITE);
        boton.setFont(Fuentes.BOTON);
        boton.setHorizontalAlignment(SwingConstants.CENTER);
        boton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return boton;
    }
}
