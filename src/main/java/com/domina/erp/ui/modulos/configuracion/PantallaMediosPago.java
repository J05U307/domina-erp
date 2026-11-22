package com.domina.erp.ui.modulos.configuracion;

import com.domina.erp.configuracion.controller.MedioPagoController;
import com.domina.erp.configuracion.dto.MedioPagoRequest;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Estados;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/**
 * Medios de pago (doc 12 · 09-4 tarea 3.2). Tarjetas con ícono según el tipo,
 * badge de tipo y de estado; clic = editar en modal; activar/desactivar con deshacer.
 * Lectura: ADMINISTRADOR y CAJERO; escritura: ADMINISTRADOR.
 */
@Component
@Lazy
@Pantalla(PaginaMenu.MEDIOS_PAGO)
public class PantallaMediosPago extends PantallaTarjetas<MedioPagoResponse> {

    private final MedioPagoController medios;

    public PantallaMediosPago(MedioPagoController medios) {
        this.medios = medios;
    }

    @Override
    protected void configurar(ConfigTarjetas<MedioPagoResponse> c) {
        c.pagina(PaginaMenu.MEDIOS_PAGO).icono(Iconos.MEDIO_PAGO)
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(medios::listar)
         .busquedaPor(MedioPagoResponse::nombre, m -> Estados.texto(m.tipo()))
         .filtroEstado(MedioPagoResponse::estado)
         .tarjeta(PantallaMediosPago::tarjeta)
         .inactivaSi(m -> m.estado() == Estado.INACTIVO)
         .ordenarPor(Comparator.comparing(MedioPagoResponse::nombre, String.CASE_INSENSITIVE_ORDER))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .acciones(AccionFila.cambiarEstadoPorId(MedioPagoResponse::estado, MedioPagoResponse::id,
                 medios::cambiarEstado).nombrando(MedioPagoResponse::nombre))
         .nuevo("Nuevo medio de pago", () -> abrirFormulario(null))
         .vacio("Aún no hay medios de pago", "Crea el primero para poder cobrar en caja.")
         .sustantivo("medio de pago", "medios de pago").id(MedioPagoResponse::id);
    }

    /** Ícono del tipo en círculo, nombre, y badges de tipo y estado en una sola fila. */
    private static Node tarjeta(MedioPagoResponse m) {
        StackPane circulo = new StackPane(Iconos.crear(icono(m.tipo()), Tokens.ICONO_MD));
        circulo.getStyleClass().add("dm-tarjeta-por-defecto__icono");
        circulo.setMinSize(40, 40);
        circulo.setMaxSize(40, 40);
        Label nombre = new Label(m.nombre());
        nombre.getStyleClass().add("dm-tarjeta-por-defecto__titulo");
        HBox badges = new HBox(Tokens.ESPACIO_SM,
                Badge.de(Estados.texto(m.tipo()), Estados.presentacion(m.tipo()).tono()), EstadoBadge.de(m.estado()));
        badges.setAlignment(Pos.CENTER_LEFT);
        return new VBox(Tokens.ESPACIO_SM, circulo, nombre, badges);
    }

    static Ikon icono(TipoMedioPago tipo) {
        return switch (tipo) {
            case EFECTIVO -> Iconos.EFECTIVO;
            case TARJETA -> Iconos.TARJETA;
            case DIGITAL -> Iconos.DIGITAL;
            case OTRO -> Iconos.OTRO_PAGO;
        };
    }

    /** Crear ({@code x == null}), editar o ver (rol de solo lectura). */
    private void abrirFormulario(MedioPagoResponse x) {
        boolean escribe = puedeEscribir();
        String titulo = x == null ? "Nuevo medio de pago" : escribe ? "Editar medio de pago" : "Medio de pago";
        CampoFormulario<TipoMedioPago> tipo = CampoFormulario.segmentado("tipo", "Tipo", TipoMedioPago.class)
                .obligatorio().valor(x == null ? TipoMedioPago.EFECTIVO : x.tipo());
        ModalFormulario.<MedioPagoRequest, MedioPagoResponse>nuevo(titulo)
            .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().max(50)
                        .placeholder("Ej. Yape, Visa, Efectivo").valor(x, MedioPagoResponse::nombre),
                   tipo)
            .construir(v -> new MedioPagoRequest(v.texto("nombre"), v.enumeracion("tipo")))
            .guardar(req -> x == null ? medios.crear(req) : medios.actualizar(x.id(), req))
            .guardarYCrearOtro(x == null, "Guardar y crear otro")
            .soloLectura(!escribe)
            .exito(r -> "Medio de pago guardado: " + r.nombre())
            .alGuardar(r -> recargarYResaltar(r.id()))
            .abrir();
    }
}
