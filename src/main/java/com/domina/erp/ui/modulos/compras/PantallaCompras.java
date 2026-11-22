package com.domina.erp.ui.modulos.compras;

import com.domina.erp.compras.controller.CompraController;
import com.domina.erp.compras.dto.CompraResumenResponse;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.terceros.controller.ProveedorController;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.terceros.ComboProveedores;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.ConParametro;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Compras (doc 12 · 09-5 tarea 4.2; CU-12). Lista paginada en el servidor con filtros de
 * fechas (por defecto "Últimos 30 días"), proveedor, estado y búsqueda por nº de documento
 * o proveedor. "Editar" (borrador) / "Ver" (confirmada) y "Nueva compra" abren el documento
 * ({@link #abrirDocumento}); "Eliminar borrador" pide confirmación. Acceso: ADMINISTRADOR y COMPRAS.
 *
 * <p>{@link ConParametro}: {@code FiltroInicial.comprasBorrador()} (tarjeta de Inicio) elige
 * el estado Borrador y quita el límite de fechas.</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.COMPRAS)
public class PantallaCompras extends PantallaLista<CompraResumenResponse> implements ConParametro<FiltroInicial> {

    private final CompraController compras;
    private final ProveedorController proveedores;

    public PantallaCompras(CompraController compras, ProveedorController proveedores) {
        this.compras = compras;
        this.proveedores = proveedores;
    }

    @Override
    protected void configurar(ConfigLista<CompraResumenResponse> c) {
        c.pagina(PaginaMenu.COMPRAS).icono(Iconos.COMPRA)
         .escritura(Roles.ADMINISTRADOR, Roles.COMPRAS)
         .origenServidor((f, p) -> compras.listar(LogicaCompras.aFiltro(f), LogicaCompras.conOrdenPorDefecto(p)))
         .placeholderBusqueda("Buscar por nº de documento o proveedor")
         .filtros(b -> b
             .rango(LogicaCompras.CLAVE_FECHAS, new RangoFechas(RangoFechas.Atajo.ULTIMOS_30_DIAS))
             .combo(LogicaCompras.CLAVE_PROVEEDOR, "Proveedor",
                     ComboProveedores.con(proveedores).permitirVacio().placeholder("Todos los proveedores"))
             .combo(LogicaCompras.CLAVE_ESTADO, "Estado", ComboEnum.de(EstadoCompra.class).opcionTodos("Todos")))
         .columnas(t -> t
             .fecha("Fecha", CompraResumenResponse::fecha).ordenServidor("fecha")
             .texto("Proveedor", CompraResumenResponse::proveedor).principal().ordenServidor("proveedor.nombreRazonSocial")
             .personalizada("Comprobante", PantallaCompras::celdaComprobante).prioridad(2).anchoPreferido(190)
             .moneda("Total", CompraResumenResponse::total).ordenServidor("total")
             .estado("Estado", CompraResumenResponse::estado)
             .texto("Usuario", CompraResumenResponse::usuario).secundaria().prioridad(3))
         .accionPrincipal(AccionFila.<CompraResumenResponse>nueva("Editar", Iconos.EDITAR)
                 .segunFila(LogicaCompras::textoAccionPrincipal, x -> LogicaCompras.esBorrador(x) ? Iconos.EDITAR : Iconos.OJO)
                 .ejecutar(x -> abrirDocumento(x.id())))
         .acciones(AccionFila.<CompraResumenResponse>nueva("Eliminar borrador", Iconos.ELIMINAR)
                 .tipo(TipoAccion.PELIGRO).requiereEscritura()
                 .visibleSi(LogicaCompras::puedeEliminar)
                 .confirmar(x -> new Confirmacion.Pregunta("Eliminar borrador",
                         "Se eliminará " + LogicaCompras.descripcion(x) + ". Esta acción no se puede deshacer.",
                         "Eliminar"))
                 .ejecutarCon((x, ctx) -> Tareas.ejecutar(() -> {
                     compras.eliminar(x.id());
                     return x.id();
                 }, id -> {
                     ctx.recargar();
                     Toasts.exito("Borrador eliminado");
                 })))
         .nuevo("Nueva compra", () -> abrirDocumento(null))
         .vacio("Aún no hay compras", "Registra la primera para sumar stock a tus insumos.")
         .sustantivo("compra", "compras").id(CompraResumenResponse::id);
    }

    @Override
    public void aplicarParametro(FiltroInicial parametro) {
        if (parametro != null && parametro.soloBorradores() && filtros() != null) {
            filtros().aplicar(LogicaCompras.CLAVE_FECHAS, null);
            filtros().aplicar(LogicaCompras.CLAVE_ESTADO, EstadoCompra.EN_PROCESO);
        }
    }

    /** Comprobante ("Factura F001-123" o "—") con un clip si tiene el archivo adjunto. */
    private static Node celdaComprobante(CompraResumenResponse x) {
        Label texto = new Label(LogicaCompras.textoComprobante(x.tipoDocumento(), x.numeroDocumento()));
        HBox caja = new HBox(Tokens.ESPACIO_XS, texto);
        caja.setAlignment(Pos.CENTER_LEFT);
        if (x.tieneComprobante()) {
            Node clip = Iconos.crear(Iconos.ADJUNTO, Tokens.ICONO_SM);
            clip.getStyleClass().add("texto-muted");
            caja.getChildren().add(clip);
        }
        return caja;
    }

    /** Abre el documento de compra ({@code null} = nueva). */
    private void abrirDocumento(Long idCompraONull) {
        // 4.2 parte 3: aquí se abre DocumentoCompra (nueva o la compra con ese id).
        Toasts.info("El documento de compra se habilita en la siguiente parte");
    }
}
