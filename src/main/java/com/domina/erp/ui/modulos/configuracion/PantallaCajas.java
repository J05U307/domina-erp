package com.domina.erp.ui.modulos.configuracion;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.CajaRequest;
import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.plantillas.ConfigTarjetas;
import com.domina.erp.ui.plantillas.PantallaTarjetas;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/**
 * Cajas (puntos de venta) de Configuración (doc 12 · 09-5 tarea 4.3).
 * Tarjetas con nombre, estado, "Abierta ahora" si tiene sesión abierta y la
 * marca "Esta PC" en la caja que usa este equipo. Crear, renombrar (modal) y
 * activar/desactivar con deshacer; el servidor rechaza desactivar una caja con
 * sesión abierta ({@code CAJA_CON_SESION_ABIERTA}) y el error se muestra tal cual.
 * Solo ADMINISTRADOR.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.CAJAS)
public class PantallaCajas extends PantallaTarjetas<CajaResponse> {

    private final CajaController caja;
    /** Caja de este equipo; se actualiza en cada carga (hilo de fondo). */
    private volatile Long idEstaPc;

    public PantallaCajas(CajaController caja) {
        this.caja = caja;
    }

    @Override
    protected void configurar(ConfigTarjetas<CajaResponse> c) {
        c.pagina(PaginaMenu.CAJAS).icono(Iconos.CAJA)
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(() -> {
             idEstaPc = caja.cajaDeEstaPc().map(CajaResponse::id).orElse(null);
             return caja.cajas();
         })
         .busquedaPor(CajaResponse::nombre)
         .filtroEstado(CajaResponse::estado)
         .tarjeta(this::tarjeta)
         .inactivaSi(x -> x.estado() == Estado.INACTIVO)
         .ordenarPor(Comparator.comparing(CajaResponse::nombre, String.CASE_INSENSITIVE_ORDER))
         .accionPrincipal(AccionFila.<CajaResponse>nueva("Renombrar", Iconos.EDITAR)
                 .ejecutar(this::abrirFormulario).requiereEscritura())
         .acciones(AccionFila.cambiarEstadoPorId(CajaResponse::estado, CajaResponse::id,
                 caja::cambiarEstadoCaja).nombrando(CajaResponse::nombre))
         .nuevo("Nueva caja", () -> abrirFormulario(null))
         .vacio("Aún no hay cajas", "Crea la primera para poder abrir turnos de venta.")
         .sustantivo("caja", "cajas").id(CajaResponse::id);
    }

    private Node tarjeta(CajaResponse x) {
        StackPane circulo = new StackPane(Iconos.crear(Iconos.CAJA, Tokens.ICONO_MD));
        circulo.getStyleClass().add("dm-tarjeta-por-defecto__icono");
        circulo.setMinSize(40, 40);
        circulo.setMaxSize(40, 40);
        Label nombre = new Label(x.nombre());
        nombre.getStyleClass().add("dm-tarjeta-por-defecto__titulo");
        FlowPane badges = new FlowPane(Tokens.ESPACIO_SM, Tokens.ESPACIO_XS);
        badges.setAlignment(Pos.CENTER_LEFT);
        badges.getChildren().add(EstadoBadge.de(x.estado()));
        badges.getChildren().add(x.abierta() ? Badge.de("Abierta ahora", Tono.EXITO) : Badge.de("Cerrada", Tono.NEUTRO));
        if (x.id() != null && x.id().equals(idEstaPc)) {
            badges.getChildren().add(Badge.de("Esta PC", Tono.PRIMARIO));
        }
        return new VBox(Tokens.ESPACIO_SM, circulo, nombre, badges);
    }

    /** Crear ({@code x == null}) o renombrar. */
    private void abrirFormulario(CajaResponse x) {
        ModalFormulario.<CajaRequest, CajaResponse>nuevo(x == null ? "Nueva caja" : "Renombrar caja")
            .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().max(80)
                        .placeholder("Ej. Caja principal, Barra").valor(x, CajaResponse::nombre))
            .construir(v -> new CajaRequest(v.texto("nombre")))
            .guardar(req -> x == null ? caja.crearCaja(req) : caja.renombrarCaja(x.id(), req))
            .guardarYCrearOtro(x == null, "Guardar y crear otra")
            .soloLectura(!puedeEscribir())
            .exito(r -> "Caja guardada: " + r.nombre())
            .alGuardar(r -> recargarYResaltar(r.id()))
            .abrir();
    }
}
