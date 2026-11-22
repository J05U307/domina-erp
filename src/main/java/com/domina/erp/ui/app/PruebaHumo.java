package com.domina.erp.ui.app;

import com.domina.erp.catalogo.controller.CategoriaController;
import com.domina.erp.seguridad.controller.AuthController;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/** Login mínimo temporal para probar JavaFX + Spring + Tareas. Se borra en la tarea 2.2. */
@Component
@Lazy
public class PruebaHumo {

    private final AuthController authController;
    private final CategoriaController categoriaController;

    public PruebaHumo(AuthController authController, CategoriaController categoriaController) {
        this.authController = authController;
        this.categoriaController = categoriaController;
    }

    public Node vista() {
        TextField usuario = new TextField();
        usuario.setPromptText("Usuario");
        PasswordField password = new PasswordField();
        password.setPromptText("Contraseña");
        Button ingresar = new Button("Ingresar");
        ingresar.setDefaultButton(true);
        Label resultado = new Label("Prueba de humo: JavaFX + Spring");
        resultado.getStyleClass().add("texto-titulo");

        ingresar.setOnAction(e -> {
            Tarea<String> t = Tareas.ejecutar(() -> {
                var sesion = authController.iniciarSesion(new LoginRequest(usuario.getText(), password.getText()));
                int total = categoriaController.listar().size();
                return "Hola, " + sesion.nombres() + ". Hay " + total + " categorías";
            }, resultado::setText);
            ingresar.disableProperty().bind(t.enCursoProperty());
        });

        VBox caja = new VBox(12, resultado, usuario, password, ingresar);
        caja.setAlignment(Pos.CENTER);
        caja.setMaxWidth(320);
        return caja;
    }
}
