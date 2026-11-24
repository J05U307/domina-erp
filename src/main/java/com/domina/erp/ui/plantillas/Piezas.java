package com.domina.erp.ui.plantillas;

import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;

/** Piezas que comparten las plantillas (encabezado, barra de filtros, raíz). */
final class Piezas {

    private Piezas() {
    }

    /** Columna raíz de la página: padding XL y separación LG. */
    static VBox raiz(Node... hijos) {
        VBox v = new VBox(Tokens.ESPACIO_LG, hijos);
        v.setPadding(new Insets(Tokens.ESPACIO_XL));
        v.setFillWidth(true);
        return v;
    }

    /** Raíz con scroll vertical (operación, tablero). */
    static ScrollPane raizConScroll(VBox contenido) {
        ScrollPane s = new ScrollPane(contenido);
        s.setFitToWidth(true);
        s.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        s.getStyleClass().add("dm-pagina__scroll");
        return s;
    }

    static EncabezadoPagina encabezado(String titulo, String subtitulo, Ikon icono) {
        EncabezadoPagina e = new EncabezadoPagina(titulo);
        e.setSubtitulo(subtitulo);
        if (icono != null) {
            StackPane caja = new StackPane(Iconos.crear(icono, Tokens.ICONO_MD));
            caja.getStyleClass().add("dm-pagina__icono");
            caja.setMinSize(40, 40);
            caja.setMaxSize(40, 40);
            e.setInicio(caja);
        }
        return e;
    }

    /** Búsqueda + combo Estado + filtros propios, recordados por página. */
    static <T> BarraFiltros barra(ConfigColeccion<T, ?> c, Class<?> pantalla) {
        BarraFiltros b = BarraFiltros.nueva();
        if (c.conBusqueda()) {
            b.busqueda(c.placeholderEfectivo());
        }
        if (c.estado() != null) {
            b.combo(ConfigColeccion.CLAVE_ESTADO, "Estado", ComboEnum.de(Estado.class).opcionTodos("Todos"))
             .porDefecto(ConfigColeccion.CLAVE_ESTADO, Estado.ACTIVO);
        }
        if (c.filtros() != null) {
            c.filtros().accept(b);
        }
        b.recordarComo(c.idRecordar(pantalla));
        return b;
    }

    /** Segundo botón "Nuevo" para el estado vacío ({@code null} sin permiso o sin acción). */
    static Boton botonVacio(ConfigColeccion<?, ?> c) {
        if (c.accionNuevo() == null || !Permisos.permite(c.rolesNuevo())) {
            return null;
        }
        return Boton.primario(c.textoNuevo(), Iconos.MAS).alPulsar(c.accionNuevo());
    }
}
