package com.domina.erp;

import com.domina.erp.ui.comun.VentanaLogin;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import javax.swing.SwingUtilities;

@SpringBootApplication
public class DominaErpApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext ctx =
                new SpringApplicationBuilder(DominaErpApplication.class)
                        .web(WebApplicationType.NONE)
                        .headless(false)
                        .run(args);

        SwingUtilities.invokeLater(() ->
                ctx.getBean(VentanaLogin.class).setVisible(true));
    }
}
