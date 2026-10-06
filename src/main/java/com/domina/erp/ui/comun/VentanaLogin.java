package com.domina.erp.ui.comun;

import org.springframework.stereotype.Component;

import javax.swing.JFrame;

@Component
public class VentanaLogin extends JFrame {

    public VentanaLogin() {
        setTitle("Domina ERP");
        setSize(400, 300);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }
}
