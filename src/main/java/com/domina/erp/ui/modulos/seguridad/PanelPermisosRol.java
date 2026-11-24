package com.domina.erp.ui.modulos.seguridad;

import com.domina.erp.seguridad.dto.RolResponse;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.bloques.Seccion;
import com.domina.erp.ui.modulos.seguridad.PermisosRol.Nivel;
import com.domina.erp.ui.modulos.seguridad.PermisosRol.Permiso;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;

/**
 * Contenido del {@code Drawer} de un rol: descripción, usuarios activos y permisos por módulo
 * (de {@link PermisosRol}), con las páginas sin acceso en un bloque atenuado y colapsable.
 */
final class PanelPermisosRol {

    private final VBox raiz = new VBox(Tokens.ESPACIO_XL);
    private final Label descripcion = new Label();
    private final Label usuarios = new Label("Cargando…");

    PanelPermisosRol(RolResponse rol) {
        raiz.setPadding(new Insets(Tokens.ESPACIO_XS, 0, Tokens.ESPACIO_XS, 0));
        raiz.getChildren().add(resumen());
        descripcion(rol.descripcion());
        if (PermisosRol.accesoTotal(rol.nombre())) {
            Alerta total = Alerta.de(Tono.INFO);
            total.mostrar("Acceso total: ve todas las páginas y gestiona cada módulo, incluidos usuarios, "
                    + "roles, recetas, cajas y la contraseña de otros usuarios.");
            raiz.getChildren().add(total);
        }
        PermisosRol.porModulo(rol.nombre()).forEach((modulo, lista) -> raiz.getChildren().add(
                new Seccion(modulo, PermisosRol.accesoTotal(rol.nombre()) ? resumenAdmin(lista) : filas(lista))));
        Map<String, List<PaginaMenu>> sin = PermisosRol.sinAccesoPorModulo(rol.nombre());
        if (!sin.isEmpty()) {
            raiz.getChildren().add(sinAcceso(sin));
        }
    }

    Node nodo() {
        return raiz;
    }

    void descripcion(String texto) {
        boolean vacia = texto == null || texto.isBlank();
        descripcion.setText(vacia ? "Sin descripción." : texto);
        descripcion.getStyleClass().remove("texto-muted");
        if (vacia) {
            descripcion.getStyleClass().add("texto-muted");
        }
    }

    void usuariosActivos(long cantidad) {
        usuarios.setText(cantidad == 1 ? "1 usuario activo" : cantidad + " usuarios activos");
    }

    void usuariosNoDisponible() {
        usuarios.setText("—");
    }

    private Node resumen() {
        descripcion.setWrapText(true);
        descripcion.setMaxWidth(Double.MAX_VALUE);
        Label etiqueta = new Label("Usuarios con este rol");
        etiqueta.getStyleClass().addAll("texto-muted", "texto-pequeno");
        usuarios.getStyleClass().add("semi-negrita");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox fila = new HBox(Tokens.ESPACIO_SM, etiqueta, espacio, usuarios);
        fila.setAlignment(Pos.CENTER_LEFT);
        VBox caja = new VBox(Tokens.ESPACIO_MD, descripcion, fila);
        caja.getStyleClass().add("tarjeta");
        return caja;
    }

    /** Para el ADMINISTRADOR basta listar las páginas: todas son de gestión. */
    private Node resumenAdmin(List<Permiso> permisos) {
        Label l = new Label(String.join(" · ", permisos.stream().map(p -> p.pagina().titulo()).toList()));
        l.setWrapText(true);
        l.setMaxWidth(Double.MAX_VALUE);
        l.getStyleClass().addAll("texto-muted", "texto-pequeno");
        return l;
    }

    private Node filas(List<Permiso> permisos) {
        VBox caja = new VBox(Tokens.ESPACIO_SM);
        for (int i = 0; i < permisos.size(); i++) {
            if (i > 0) {
                caja.getChildren().add(new Separator());
            }
            caja.getChildren().add(fila(permisos.get(i)));
        }
        return caja;
    }

    private Node fila(Permiso p) {
        Label titulo = new Label(p.pagina().titulo());
        titulo.getStyleClass().add("semi-negrita");
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        Badge nivel = Badge.de(p.nivel().texto(), p.nivel() == Nivel.GESTION ? Tono.EXITO : Tono.NEUTRO);
        HBox cabecera = new HBox(Tokens.ESPACIO_SM, Iconos.crear(p.pagina().icono()), titulo, espacio, nivel);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        Label acciones = new Label(String.join(" · ", p.acciones()));
        acciones.setWrapText(true);
        acciones.setMaxWidth(Double.MAX_VALUE);
        acciones.getStyleClass().addAll("texto-muted", "texto-pequeno");
        return new VBox(2, cabecera, acciones);
    }

    private Node sinAcceso(Map<String, List<PaginaMenu>> sin) {
        int total = sin.values().stream().mapToInt(List::size).sum();
        VBox detalle = new VBox(Tokens.ESPACIO_XS);
        sin.forEach((modulo, paginas) -> {
            Label l = new Label(modulo + ": " + String.join(", ", paginas.stream().map(PaginaMenu::titulo).toList()));
            l.setWrapText(true);
            l.setMaxWidth(Double.MAX_VALUE);
            l.getStyleClass().addAll("texto-muted", "texto-pequeno");
            detalle.getChildren().add(l);
        });
        detalle.setOpacity(0.75);
        detalle.setVisible(false);
        detalle.setManaged(false);
        Boton alternar = Boton.fantasma("Sin acceso a " + total + (total == 1 ? " página" : " páginas"),
                Iconos.CHEVRON_ABAJO);
        alternar.alPulsar(() -> {
            boolean mostrar = !detalle.isVisible();
            detalle.setVisible(mostrar);
            detalle.setManaged(mostrar);
            alternar.setGraphic(Iconos.crear(mostrar ? Iconos.CHEVRON_ARRIBA : Iconos.CHEVRON_ABAJO));
        });
        VBox caja = new VBox(Tokens.ESPACIO_SM, alternar, detalle);
        caja.setAlignment(Pos.TOP_LEFT);
        return caja;
    }
}
