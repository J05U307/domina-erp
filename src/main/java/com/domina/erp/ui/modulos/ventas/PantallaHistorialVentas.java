package com.domina.erp.ui.modulos.ventas;

import com.domina.erp.caja.controller.CajaController;
import com.domina.erp.caja.dto.CajaResponse;
import com.domina.erp.configuracion.controller.MedioPagoController;
import com.domina.erp.configuracion.dto.MedioPagoResponse;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.terceros.controller.ClienteController;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.infra.Errores;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Permisos;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.modulos.terceros.ComboClientes;
import com.domina.erp.ui.modulos.ventas.ticket.MapeoTicket;
import com.domina.erp.ui.modulos.ventas.ticket.ModalTicket;
import com.domina.erp.ui.plantillas.ConfigLista;
import com.domina.erp.ui.plantillas.PantallaLista;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.shell.Pantalla;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ventas.controller.VentaController;
import com.domina.erp.ventas.dto.CajeroResumen;
import com.domina.erp.ventas.dto.ResumenHistorialResponse;
import com.domina.erp.ventas.dto.VentaFiltro;
import com.domina.erp.ventas.dto.VentaResumenResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Supplier;

import static com.domina.erp.ui.modulos.ventas.LogicaHistorialVentas.*;

/**
 * Historial de ventas (doc 12 · 09-5 tarea 4.5; doc 06 §4.2; CU-08). Lista paginada en el
 * servidor, por defecto "Hoy", con búsqueda por N.º de venta ("128" o "000128") y filtros de
 * cliente, medio de pago, caja y —solo ADMINISTRADOR— cajero ({@code cajerosConVentas()}).
 * El CAJERO solo ve sus ventas (lo fuerza el backend) y no tiene la columna ni el filtro "Cajero".
 *
 * <p>Acción principal <b>Ver detalle</b> (ojo o doble clic en la fila): abre el
 * {@link ModalDetalleVenta} con ← / → por las ventas de la página actual. Acción <b>Ver ticket</b>:
 * pide {@code obtenerTicket} y lo abre en un {@code Drawer} lateral con la vista del ticket,
 * <b>Guardar PDF</b> y Cerrar ({@link ModalTicket#abrirEnDrawer}). No hay "Anular" ni "Continuar": las ventas se registran
 * ya confirmadas y no se anulan.</p>
 *
 * <p>El contador de la barra de filtros muestra el total del filtro actual ("12 ventas · S/ 540.20",
 * con {@code VentaController.totalesHistorial}, mismos filtros y permisos que la lista). Se
 * consulta al cambiar los filtros; al cambiar de página se reutiliza, y F5 / volver a la página
 * lo recalcula.</p>
 */
@Component
@Lazy
@Pantalla(PaginaMenu.HISTORIAL_VENTAS)
public class PantallaHistorialVentas extends PantallaLista<VentaResumenResponse> {

    private static final Logger log = LoggerFactory.getLogger(PantallaHistorialVentas.class);

    private final VentaController ventas;
    private final ClienteController clientes;
    private final MedioPagoController medios;
    private final CajaController cajas;
    private final Navegador navegador;

    private ComboBuscable<MedioPagoResponse> comboMedios;
    private ComboBuscable<CajaResponse> comboCajas;
    private ComboBuscable<CajeroResumen> comboCajeros;
    private boolean abriendoTicket;
    private Tarea<?> cargaDetalle;
    private Tarea<?> cargaTotales;
    private VentaFiltro filtroTotales;
    private ResumenHistorialResponse totales;

    public PantallaHistorialVentas(VentaController ventas, ClienteController clientes, MedioPagoController medios,
                                   CajaController cajas, @Lazy Navegador navegador) {
        this.ventas = ventas;
        this.clientes = clientes;
        this.medios = medios;
        this.cajas = cajas;
        this.navegador = navegador;
    }

    private static boolean esAdministrador() {
        return Permisos.permite(Roles.ADMINISTRADOR);
    }

    @Override
    protected void configurar(ConfigLista<VentaResumenResponse> c) {
        boolean admin = esAdministrador();
        c.pagina(PaginaMenu.HISTORIAL_VENTAS).icono(Iconos.HISTORIAL)
         .subtitulo(subtitulo(admin))
         .escritura(Roles.ADMINISTRADOR, Roles.CAJERO)
         .origenServidor((f, p) -> ventas.listar(aFiltro(f, esAdministrador()), conOrdenPorDefecto(p)))
         .placeholderBusqueda("Buscar por N.º de venta (p. ej. 128)")
         .filtros(b -> {
             b.rango(CLAVE_FECHAS, new RangoFechas(RangoFechas.Atajo.HOY));
             if (muestraCajero(admin)) {
                 comboCajeros = new ComboBuscable<CajeroResumen>().texto(CajeroResumen::nombre)
                         .placeholder("Todos los cajeros").permitirVacio("Todos los cajeros");
                 b.combo(CLAVE_CAJERO, COL_CAJERO, comboCajeros);
             }
             b.combo(CLAVE_CLIENTE, COL_CLIENTE,
                     ComboClientes.con(clientes).permitirVacio("Todos los clientes").placeholder("Todos los clientes"));
             comboMedios = new ComboBuscable<MedioPagoResponse>().texto(MedioPagoResponse::nombre)
                     .placeholder("Todos los medios").permitirVacio("Todos los medios");
             b.combo(CLAVE_MEDIO, "Medio de pago", comboMedios);
             comboCajas = new ComboBuscable<CajaResponse>().texto(CajaResponse::nombre)
                     .placeholder("Todas las cajas").permitirVacio("Todas las cajas");
             b.combo(CLAVE_CAJA, COL_CAJA, comboCajas);
         })
         .columnas(t -> {
             // Anchos: el cliente se lleva el espacio (mínimo amplio, sin "…" a 1280 px); Cajero y
             // Caja se ocultan antes (prioridad 3, con menos de 900 px) que cortar al cliente.
             // Si aun así se corta un nombre, la celda muestra el texto completo en un tooltip.
             t.texto(COL_NUMERO, v -> textoNumero(v.id())).ordenServidor("id").ancho(84);
             t.fechaHora(COL_FECHA, VentaResumenResponse::fecha).ordenServidor("fecha").anchoPreferido(150);
             t.texto(COL_CLIENTE, v -> textoCliente(v.cliente())).principal().anchoMinimo(220).anchoPreferido(320);
             if (muestraCajero(admin)) {
                 t.texto(COL_CAJERO, VentaResumenResponse::usuario).secundaria().prioridad(3)
                         .anchoMinimo(130).anchoPreferido(160);
             }
             t.texto(COL_CAJA, VentaResumenResponse::caja).secundaria().prioridad(3).anchoMinimo(110).anchoPreferido(125);
             t.texto(COL_MEDIOS, v -> textoMedios(v.medios())).prioridad(2).anchoMinimo(130).anchoPreferido(150);
             t.moneda(COL_TOTAL, VentaResumenResponse::total).ordenServidor("total");
         })
         .accionPrincipal(AccionFila.<VentaResumenResponse>nueva("Ver detalle", Iconos.OJO).ejecutar(this::verDetalle))
         .acciones(AccionFila.<VentaResumenResponse>nueva("Ver ticket", Iconos.TICKET).ejecutar(this::verTicket))
         .nuevo("Nueva venta", () -> navegador.ir(PaginaMenu.POS_VENTAS))
         .vacio("Sin ventas en este periodo", textoVacio(admin))
         .sustantivo("venta", "ventas").id(VentaResumenResponse::id)
         .alCargar(datos -> actualizarTotales());
    }

    /**
     * Pone "N ventas · S/ X" en el contador tras cada carga de la tabla (que acaba de escribir
     * "N ventas"). Con el mismo filtro (cambio de página) reutiliza el último total.
     */
    private void actualizarTotales() {
        VentaFiltro filtro = aFiltro(filtros().valores(), esAdministrador());
        if (filtro.equals(filtroTotales) && totales != null) {
            pintarTotales(totales);
            return;
        }
        if (cargaTotales != null) {
            cargaTotales.cancelar();
        }
        cargaTotales = tarea(Tareas.ejecutar(() -> ventas.totalesHistorial(filtro), r -> {
            filtroTotales = filtro;
            totales = r;
            if (filtro.equals(aFiltro(filtros().valores(), esAdministrador()))) {
                pintarTotales(r);
            }
        }, e -> log.warn("No se pudo calcular el total del historial de ventas", e)));
    }

    private void pintarTotales(ResumenHistorialResponse r) {
        if (r.cantidad() > 0) {
            filtros().setContador(textoTotales(r));
        }
    }

    /** F5: también recalcula el total (pudo haber ventas nuevas con el mismo filtro). */
    @Override
    protected void refrescar() {
        totales = null;
        super.refrescar();
    }

    @Override
    public void alMostrar() {
        abriendoTicket = false;   // una carga cancelada al ocultar no debe bloquear "Ver ticket"
        totales = null;           // al volver, el total se recalcula con la recarga
        super.alMostrar();
        cargarOpciones();
    }

    /** Opciones de los combos fijos (medios, cajas y, para el ADMINISTRADOR, cajeros). */
    private void cargarOpciones() {
        if (comboMedios != null) {
            cargar(comboMedios, medios::listar, "medios de pago");
        }
        if (comboCajas != null) {
            cargar(comboCajas, cajas::cajas, "cajas");
        }
        if (comboCajeros != null && esAdministrador()) {
            cargar(comboCajeros, ventas::cajerosConVentas, "cajeros");
        }
    }

    private <T> void cargar(ComboBuscable<T> combo, Supplier<List<T>> fuente, String que) {
        tarea(Tareas.ejecutar(fuente::get, combo::setItems,
                e -> log.warn("No se pudieron cargar los {} del historial de ventas", que, e)));
    }

    /** "Ver detalle" (ojo o doble clic): modal grande con ← / → por la página actual. */
    private void verDetalle(VentaResumenResponse v) {
        if (cargaDetalle != null && cargaDetalle.enCurso()) {
            return;
        }
        List<Long> ids = tabla().elementos().stream().map(VentaResumenResponse::id).toList();
        cargaDetalle = tarea(ModalDetalleVenta.abrir(ventas, v.id(), ids));
    }

    /** "Ver ticket": pide el ticket y lo abre en el drawer lateral. */
    private void verTicket(VentaResumenResponse v) {
        if (abriendoTicket) {
            return;
        }
        abriendoTicket = true;
        tarea(Tareas.ejecutar(() -> MapeoTicket.desde(ventas.obtenerTicket(v.id())), t -> {
            abriendoTicket = false;
            ModalTicket.abrirEnDrawer(t);
        }, e -> {
            abriendoTicket = false;
            log.warn("No se pudo obtener el ticket de la venta {}", v.id(), e);
            Errores.mostrar(e);
        }));
    }
}
