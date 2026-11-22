package com.domina.erp.ui.componentes.entradas;

import atlantafx.base.controls.PasswordTextField;
import com.domina.erp.ui.tema.Iconos;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Contraseña con botón mostrar/ocultar y aviso de Bloq Mayús
 * ({@link #bloqMayusProperty()}; si el sistema no permite saberlo, queda en false).
 *
 * <pre>{@code
 * CampoPassword pass = new CampoPassword().placeholder("Contraseña");
 * aviso.visibleProperty().bind(pass.bloqMayusProperty());
 * }</pre>
 */
public class CampoPassword implements Entrada<String> {

    private final PasswordTextField campo = new PasswordTextField();
    private final ObjectProperty<String> valor = new SimpleObjectProperty<>();
    private final BooleanProperty bloqMayus = new SimpleBooleanProperty(false);
    private boolean sincronizando;

    public CampoPassword() {
        campo.getStyleClass().addAll("dm-campo", "dm-campo--password");
        FontIcon ojo = Iconos.crear(Iconos.OJO);
        ojo.setCursor(Cursor.HAND);
        ojo.getStyleClass().add("dm-campo__accion");
        Tooltip.install(ojo, new Tooltip("Mostrar u ocultar"));
        ojo.setOnMouseClicked(e -> {
            boolean mostrar = !campo.getRevealPassword();
            campo.setRevealPassword(mostrar);
            ojo.setIconCode(mostrar ? Iconos.OJO_CERRADO : Iconos.OJO);
        });
        campo.setRight(ojo);
        campo.passwordProperty().addListener((o, a, b) -> {
            if (!sincronizando) {
                sincronizando = true;
                valor.set(b == null || b.isEmpty() ? null : b);
                sincronizando = false;
            }
        });
        valor.addListener((o, a, b) -> {
            if (!sincronizando) {
                sincronizando = true;
                campo.setText(b == null ? "" : b);
                sincronizando = false;
            }
        });
        campo.addEventFilter(KeyEvent.KEY_RELEASED, e -> revisarBloqMayus(e.getCode()));
        campo.focusedProperty().addListener((o, a, b) -> {
            if (b) {
                revisarBloqMayus(null);
            } else {
                bloqMayus.set(false);
            }
        });
    }

    public CampoPassword placeholder(String texto) {
        campo.setPromptText(texto);
        return this;
    }

    public BooleanProperty bloqMayusProperty() {
        return bloqMayus;
    }

    public PasswordTextField control() {
        return campo;
    }

    private void revisarBloqMayus(KeyCode tecla) {
        try {
            Platform.isKeyLocked(KeyCode.CAPS).ifPresentOrElse(bloqMayus::set, () -> bloqMayus.set(false));
        } catch (RuntimeException noSoportado) {
            bloqMayus.set(false);
        }
    }

    @Override
    public ObjectProperty<String> valorProperty() {
        return valor;
    }

    @Override
    public void setError(boolean conError) {
        campo.pseudoClassStateChanged(ERROR, conError);
    }

    @Override
    public void setDeshabilitada(boolean deshabilitada) {
        campo.setDisable(deshabilitada);
    }

    @Override
    public void enfocar() {
        campo.requestFocus();
        campo.end();
    }

    @Override
    public Node nodo() {
        return campo;
    }
}
