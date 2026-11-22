package com.domina.erp.ui.galeria.ejemplos;

import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.complejos.VistaMaestroDetalle;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.OrigenLocal;
import com.domina.erp.ui.componentes.tabla.TablaDatos;
import com.domina.erp.ui.comun.menu.PaginaMenu;
import com.domina.erp.ui.plantillas.PantallaMaestroDetalle;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

/** {@code PantallaMaestroDetalle} al estilo de Productos y variantes, con datos en memoria. */
public class EjemploMaestroDetalle extends PantallaMaestroDetalle<EjemploMaestroDetalle.Producto> {

    public record Variante(String nombre, BigDecimal precio, Estado estado) { }

    public record Producto(Long id, String nombre, String categoria, Estado estado, List<Variante> variantes) { }

    private static final List<Producto> PRODUCTOS = List.of(
            new Producto(1L, "Capuccino", "Bebidas calientes", Estado.ACTIVO, List.of(
                    new Variante("Chico", new BigDecimal("8.00"), Estado.ACTIVO),
                    new Variante("Grande", new BigDecimal("10.00"), Estado.ACTIVO))),
            new Producto(2L, "Latte", "Bebidas calientes", Estado.ACTIVO, List.of(
                    new Variante("Único", new BigDecimal("9.50"), Estado.ACTIVO))),
            new Producto(3L, "Cheesecake", "Postres", Estado.INACTIVO, List.of(
                    new Variante("Porción", new BigDecimal("12.00"), Estado.INACTIVO))));

    @Override
    public PaginaMenu pagina() {
        return PaginaMenu.PRODUCTOS;
    }

    @Override
    protected void configurar(VistaMaestroDetalle<Producto> v, EncabezadoPagina e) {
        v.celda(this::celda).id(Producto::id)
         .busquedaPor(Producto::nombre, Producto::categoria).placeholderBusqueda("Buscar producto…")
         .origenLocal(() -> PRODUCTOS)
         .detalle(this::detalle)
         .sinSeleccion("Elige un producto", "Verás sus variantes y su receta.");
        botonNuevo(e, "Nuevo producto", () -> Toasts.info("En la pantalla real abre el drawer"), Roles.ADMINISTRADOR);
    }

    private Node celda(Producto p) {
        Label sub = new Label(p.categoria());
        sub.getStyleClass().addAll("texto-muted", "texto-pequeno");
        return new VBox(2, new Label(p.nombre()), sub);
    }

    private Node detalle(Producto p) {
        Label titulo = new Label(p.nombre());
        titulo.getStyleClass().add("texto-titulo");
        HBox.setHgrow(titulo, Priority.ALWAYS);
        HBox cabecera = new HBox(Tokens.ESPACIO_MD, titulo, EstadoBadge.de(p.estado()));
        TablaDatos<Variante> variantes = TablaDatos.<Variante>nueva()
                .columnas(c -> c.texto("Variante", Variante::nombre).principal()
                        .moneda("Precio", Variante::precio)
                        .estado("Estado", Variante::estado))
                .origen(OrigenLocal.de(p::variantes))
                .sustantivo("variante", "variantes")
                .conectar();
        VBox.setVgrow(variantes.nodo(), Priority.ALWAYS);
        VBox caja = new VBox(Tokens.ESPACIO_LG, cabecera, new Label(p.categoria()), variantes.nodo());
        caja.setPadding(new Insets(Tokens.ESPACIO_XL));
        return caja;
    }
}
