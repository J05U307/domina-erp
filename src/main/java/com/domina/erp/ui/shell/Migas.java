package com.domina.erp.ui.shell;

import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.util.List;
import java.util.function.Consumer;

/**
 * Breadcrumb del shell, arriba del área de contenido (doc 12 · 04 §7):
 * ícono del módulo en una pastilla, módulo en texto tenue (pulsable: abre un
 * {@link GloboMenu} con las páginas del módulo), chevron y la página actual
 * en semibold. Inicio va solo ("⌂ Inicio").
 *
 * <p>Mide su contenido: no se estira a lo ancho.</p>
 */
public final class Migas extends HBox {

    private final String rol;
    private final Consumer<PaginaMenu> alElegir;
    private final StackPane pastilla = new StackPane();
    private final Button modulo = new Button();
    private final Label actual = new Label();
    private ControlGlobos globos;
    private PaginaMenu pagina;

    public Migas(String rol, Consumer<PaginaMenu> alElegir) {
        this.rol = rol;
        this.alElegir = alElegir;
        getStyleClass().add("dm-migas");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(Tokens.ESPACIO_XS);
        setMaxWidth(Region.USE_PREF_SIZE);
        setMaxHeight(Region.USE_PREF_SIZE);

        pastilla.getStyleClass().add("dm-migas__icono");
        pastilla.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        pastilla.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        modulo.getStyleClass().add("dm-migas__modulo");
        modulo.setMnemonicParsing(false);
        


        modulo.setOnAction(e -> abrirLista());
        modulo.setOnMouseEntered(e -> {
            if (globos != null && globos.ancla() == modulo) {
                globos.cancelarCierre();
            }
        });
        modulo.setOnMouseExited(e -> {
            if (globos != null && globos.ancla() == modulo) {
                globos.programarCierre();
            }
        });

        StackPane sep = new StackPane(Iconos.crear(Iconos.FLECHA_DER, 14));
        sep.getStyleClass().add("dm-migas__separador");

        actual.getStyleClass().add("dm-migas__actual");
        actual.setMinWidth(Region.USE_PREF_SIZE);

        getChildren().addAll(pastilla, modulo, sep, actual);
        sep.visibleProperty().bind(modulo.visibleProperty());
        sep.managedProperty().bind(modulo.managedProperty());
        setAccessibleText("Ubicación");
    }

    /** Usa la capa flotante del shell para la lista de páginas del módulo. */
    public void usarGlobos(ControlGlobos control) {
        this.globos = control;
    }

    /** Muestra la ubicación de la página ("Inicio" va sola). */
    public void mostrar(PaginaMenu nueva) {
        this.pagina = nueva;
        if (globos != null && globos.ancla() == modulo) {
            globos.cerrar();
        }
        boolean conModulo = nueva != null && !PaginaMenu.GENERAL.equals(nueva.modulo());
        pastilla.getChildren().setAll(Iconos.crear(
                EstructuraMenu.iconoModulo(nueva == null ? PaginaMenu.GENERAL : nueva.modulo()), Tokens.ICONO_SM));
        modulo.setText(conModulo ? nueva.modulo() : "");
        modulo.setVisible(conModulo);
        modulo.setManaged(conModulo);
        modulo.setAccessibleText(conModulo ? "Páginas de " + nueva.modulo() : null);
        actual.setText(nueva == null ? "" : nueva.titulo());
        setAccessibleText(EstructuraMenu.migas(nueva));
        Movimiento.entrar(this);
    }

    /** Abre (o cierra) el globo con las páginas visibles del módulo actual. */
    private void abrirLista() {
        EstructuraMenu.Grupo grupo = EstructuraMenu.grupoDe(rol, pagina);
        if (grupo == null) {
            return;
        }
        if (globos == null) {
            alElegir.accept(grupo.primera());
            return;
        }
        if (globos.ancla() == modulo) {
            globos.cerrar();
            return;
        }
        List<PaginaMenu> paginas = grupo.paginas();
        globos.mostrar(modulo, new GloboMenu(grupo.modulo(), paginas, pagina, GloboMenu.Lado.ABAJO, p -> {
            globos.cerrar();
            alElegir.accept(p);
        }));
    }

    /** Solo para pruebas: texto del módulo ("" en Inicio) y de la página actual. */
    String textoModulo() {
        return modulo.getText();
    }

    String textoActual() {
        return actual.getText();
    }
}
