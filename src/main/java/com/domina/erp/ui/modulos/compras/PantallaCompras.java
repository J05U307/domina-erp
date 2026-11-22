package com.domina.erp.ui.modulos.compras;

import com.domina.erp.compras.controller.CompraController;
import com.domina.erp.compras.dto.CompraResumenResponse;
import com.domina.erp.compras.entity.EstadoCompra;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.inventario.controller.InsumoController;
import com.domina.erp.inventario.controller.UnidadMedidaController;
import com.domina.erp.shared.archivos.AlmacenArchivos;
import com.domina.erp.terceros.controller.ProveedorController;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.terceros.ComboProveedores;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.ConParametro;
import com.domina.erp.ui.shell.FiltroInicial;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.shell.Shell;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

/**
 * Compras (doc 12 · 09-5 tarea 4.2; CU-12). Lista paginada en el servidor con filtros de
 * fechas (por defecto "Últimos 30 días"), proveedor, estado y búsqueda por nº de documento
 * o proveedor. "Editar" (borrador) / "Ver" (confirmada) y "Nueva compra" abren el documento
 * ({@link #abrirDocumento}); "Eliminar borrador" pide confirmación. Acceso: ADMINISTRADOR y COMPRAS.
 *
 * <p>{@link ConParametro}: {@code FiltroInicial.comprasBorrador()} (tarjeta de Inicio) elige
 * el estado Borrador y quita el límite de fechas; {@link AbrirCompra} abre directamente el
 * documento (nuevo, existente o nuevo con un insumo ya agregado).</p>
 *
 * <p><b>Documento.</b> {@link DocumentoCompra} se muestra dentro de esta misma página del
 * menú: reemplaza a la lista en el Shell y la flecha "volver" la trae de vuelta (recargada).
 * Mientras está abierto, esta pantalla le delega la pregunta de cambios sin guardar del
 * {@code Navegador}; al salir de la página se cierra (tras preguntar).</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.COMPRAS)
public class PantallaCompras extends PantallaLista<CompraResumenResponse> implements ConParametro<Object> {

    private static final Logger log = LoggerFactory.getLogger(PantallaCompras.class);

    private final CompraController compras;
    private final ProveedorController proveedores;
    private final InsumoController insumos;
    private final UnidadMedidaController unidades;
    private final AlmacenArchivos almacen;
    private final Navegador navegador;

    private DocumentoCompra documento;
    private boolean enDocumento;
    private AbrirCompra pendiente;

    public PantallaCompras(CompraController compras, ProveedorController proveedores, InsumoController insumos,
                           UnidadMedidaController unidades, AlmacenArchivos almacen, @Lazy Navegador navegador) {
        this.compras = compras;
        this.proveedores = proveedores;
        this.insumos = insumos;
        this.unidades = unidades;
        this.almacen = almacen;
        this.navegador = navegador;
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
         .nuevo("Nueva compra", () -> abrirDocumento(AbrirCompra.nueva()))
         .vacio("Aún no hay compras", "Registra la primera para sumar stock a tus insumos.")
         .sustantivo("compra", "compras").id(CompraResumenResponse::id);
    }

    @Override
    public void aplicarParametro(Object parametro) {
        if (parametro instanceof AbrirCompra a) {
            if (estaVisible()) {
                abrirDocumento(a);
            } else {
                pendiente = a;   // el Navegador muestra la lista después; se abre en alMostrar
            }
            return;
        }
        if (parametro instanceof FiltroInicial f && f.soloBorradores() && filtros() != null) {
            Runnable aplicar = () -> {
                filtros().aplicar(LogicaCompras.CLAVE_FECHAS, null);
                filtros().aplicar(LogicaCompras.CLAVE_ESTADO, EstadoCompra.EN_PROCESO);
            };
            if (enDocumento && documento != null) {
                documento.confirmarSalida(() -> {
                    cerrarDocumento();
                    aplicar.run();
                });
            } else {
                aplicar.run();
            }
        }
    }

    // ================================================================ ciclo con el documento

    @Override
    public void alMostrar() {
        enDocumento = false;   // el Navegador acaba de poner la lista
        super.alMostrar();
        if (pendiente != null) {
            AbrirCompra a = pendiente;
            pendiente = null;
            abrirDocumento(a);
        }
    }

    @Override
    public void alOcultar() {
        if (enDocumento && documento != null) {
            documento.alOcultar();
            enDocumento = false;
        }
        super.alOcultar();
    }

    @Override
    public boolean tieneCambiosSinGuardar() {
        return enDocumento && documento != null && documento.tieneCambiosSinGuardar();
    }

    @Override
    public boolean puedeGuardarCambios() {
        return enDocumento && documento != null && documento.puedeGuardarCambios();
    }

    @Override
    public void guardarCambios(Runnable siGuarda) {
        if (enDocumento && documento != null) {
            documento.guardarCambios(siGuarda);
        } else if (siGuarda != null) {
            siGuarda.run();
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
        abrirDocumento(idCompraONull == null ? AbrirCompra.nueva() : AbrirCompra.existente(idCompraONull));
    }

    /** Pone el documento en lugar de la lista (si ya estaba abierto, pregunta por sus cambios). */
    private void abrirDocumento(AbrirCompra a) {
        Consumer<DocumentoCompra> abrir = d -> {
            if (a.idCompra() != null) {
                d.abrir(a.idCompra());
            } else {
                d.abrirNuevaCon(a.insumo());
            }
        };
        if (enDocumento && documento != null) {
            documento.confirmarSalida(() -> abrir.accept(documento));
            return;
        }
        DocumentoCompra d = documento();
        Node vista;
        try {
            vista = d.vista();
        } catch (RuntimeException ex) {
            log.error("No se pudo construir el documento de compra", ex);
            Toasts.error("No se pudo abrir el documento de compra");
            return;
        }
        super.alOcultar();   // la lista deja de escuchar atajos y cancela sus tareas
        enDocumento = true;
        mostrarEnPagina(vista);
        d.entrar(() -> abrir.accept(d));
    }

    /** Vuelve del documento a la lista (recargada). La pregunta por cambios ya la hizo el documento. */
    private void cerrarDocumento() {
        if (!enDocumento) {
            return;
        }
        documento.alOcultar();
        enDocumento = false;
        mostrarEnPagina(vista());
        super.alMostrar();
    }

    private DocumentoCompra documento() {
        if (documento == null) {
            documento = new DocumentoCompra(compras, insumos, unidades, proveedores, almacen, this::cerrarDocumento);
        }
        return documento;
    }

    private void mostrarEnPagina(Node vista) {
        Shell shell = navegador == null ? null : navegador.shell();
        if (shell != null) {
            shell.mostrarPagina(vista);
        } else {
            log.warn("Sin Shell para mostrar el documento de compra");
        }
    }
}
