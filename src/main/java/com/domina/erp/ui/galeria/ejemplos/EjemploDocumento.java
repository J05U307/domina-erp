package com.domina.erp.ui.galeria.ejemplos;

import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Estados;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.BarraAcciones;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.Valores;
import com.domina.erp.ui.componentes.complejos.EditorLineas;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.plantillas.PantallaDocumento;
import com.domina.erp.ui.shell.PaginaMenu;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * {@code PantallaDocumento} al estilo de "Registrar compra": una compra en
 * borrador con 3 líneas y totales en vivo. "Confirmar compra" la pasa a
 * CONFIRMADA (solo lectura, badge animado); "Ver en solo lectura" alterna el
 * modo sin preguntar, para revisar los dos aspectos. Datos en memoria.
 */
public class EjemploDocumento extends PantallaDocumento<EjemploDocumento.Compra, EjemploDocumento.Linea> {

    public enum EstadoCompraEjemplo { BORRADOR, CONFIRMADA }

    static {
        Estados.registrar(EstadoCompraEjemplo.BORRADOR, new Estados.Presentacion("Borrador", Tono.ADVERTENCIA, Iconos.EDITAR));
        Estados.registrar(EstadoCompraEjemplo.CONFIRMADA, new Estados.Presentacion("Confirmada", Tono.EXITO, Iconos.CHECK));
    }

    public record Insumo(String nombre, List<String> unidades, BigDecimal costo) {
    }

    public record Linea(Insumo insumo, BigDecimal cantidad, String unidad, BigDecimal costo) {
        Linea conCantidad(BigDecimal v) { return new Linea(insumo, v, unidad, costo); }
        Linea conUnidad(String v) { return new Linea(insumo, cantidad, v, costo); }
        Linea conCosto(BigDecimal v) { return new Linea(insumo, cantidad, unidad, v); }
        BigDecimal subtotal() {
            return cantidad == null || costo == null ? BigDecimal.ZERO
                    : cantidad.multiply(costo).setScale(2, RoundingMode.HALF_UP);
        }
    }

    public record Compra(Long id, int numero, EstadoCompraEjemplo estado, String proveedor, LocalDate fecha,
                         String comprobante, List<Linea> lineas, String usuario) {
        Compra conEstado(EstadoCompraEjemplo e) {
            return new Compra(id, numero, e, proveedor, fecha, comprobante, lineas, usuario);
        }
    }

    private static final List<Insumo> INSUMOS = List.of(
            new Insumo("Leche entera", List.of("L", "ml"), new BigDecimal("4.50")),
            new Insumo("Café en grano", List.of("kg", "g"), new BigDecimal("62.00")),
            new Insumo("Azúcar rubia", List.of("kg", "g"), new BigDecimal("3.80")),
            new Insumo("Vasos 12 oz", List.of("und"), new BigDecimal("0.35")),
            new Insumo("Canela molida", List.of("kg", "g"), new BigDecimal("48.00")));
    private static final List<String> PROVEEDORES = List.of("Distribuidora Andina S.A.C.", "Lácteos del Norte",
            "Tostaduría Cusco E.I.R.L.");

    private final ComboBuscable<Insumo> buscador = new ComboBuscable<Insumo>()
            .texto(Insumo::nombre)
            .subtexto(i -> Formato.moneda(i.costo()) + " / " + i.unidades().get(0))
            .items(INSUMOS)
            .placeholder("Agregar insumo… (escribe para buscar)");
    private final ComboBuscable<String> proveedor = new ComboBuscable<String>().texto(s -> s).items(PROVEEDORES);
    private final Label comprobanteInfo = new Label();

    /** "Base de datos" del ejemplo. */
    private volatile Compra guardada = new Compra(12L, 12, EstadoCompraEjemplo.BORRADOR, PROVEEDORES.get(0),
            LocalDate.of(2026, 11, 17), "F001-000245", List.of(
                    new Linea(INSUMOS.get(0), new BigDecimal("12"), "L", new BigDecimal("4.50")),
                    new Linea(INSUMOS.get(1), new BigDecimal("2"), "kg", new BigDecimal("62.00")),
                    new Linea(INSUMOS.get(3), new BigDecimal("200"), "und", new BigDecimal("0.35"))),
            "ana");
    private boolean primeraVez = true;

    @Override public PaginaMenu pagina() { return PaginaMenu.COMPRAS; }

    @Override
    public void alMostrar() {
        if (primeraVez) {
            primeraVez = false;
            abrir(12);
        }
        super.alMostrar();
    }

    // ---------------------------------------------------------------- datos

    @Override protected Compra documentoNuevo() {
        return new Compra(null, 0, EstadoCompraEjemplo.BORRADOR, null, LocalDate.now(), null, List.of(), "ana");
    }

    @Override protected Compra cargarDocumento(long id) throws InterruptedException {
        Thread.sleep(250);   // simula la llamada al Controller
        return guardada;
    }

    @Override protected Compra guardarDocumento(Compra c, Valores v, List<Linea> lineas) throws InterruptedException {
        Thread.sleep(350);
        guardada = new Compra(12L, 12, c.estado(), v.objeto("proveedor"), v.fecha("fecha"),
                v.textoONulo("comprobante"), List.copyOf(lineas), c.usuario());
        return guardada;
    }

    @Override protected Long id(Compra c) { return c.id(); }

    @Override protected String tituloDocumento(Compra c) {
        return c.id() == null ? "Nueva compra" : "Compra N.º " + String.format("%04d", c.numero());
    }

    @Override protected Enum<?> estado(Compra c) { return c.estado(); }

    @Override protected String subtituloDocumento(Compra c) {
        return c.id() == null ? null : "Registrada por " + c.usuario() + " · " + Formato.fecha(c.fecha());
    }

    @Override protected boolean esEditable(Compra c) { return c.estado() == EstadoCompraEjemplo.BORRADOR; }

    @Override protected String mensajeGuardado(Compra c) { return "Borrador guardado"; }

    @Override protected String textoGuardar() { return "Guardar borrador"; }

    @Override protected boolean conVolver() { return true; }

    @Override protected void volver() { Toasts.info("Aquí se volvería a la lista de compras"); }

    // ---------------------------------------------------------------- cabecera y líneas

    @Override
    protected void camposCabecera(Formulario f) {
        f.agregar(CampoFormulario.combo("proveedor", "Proveedor", proveedor).obligatorio(),
                CampoFormulario.fecha("fecha", "Fecha").obligatorio(),
                CampoFormulario.texto("comprobante", "N.º de comprobante").placeholder("F001-000123"));
    }

    @Override
    protected void mostrarCabecera(Formulario f, Compra c) {
        f.<String>campo("proveedor").setValor(c.proveedor());
        f.<LocalDate>campo("fecha").setValor(c.fecha());
        f.<String>campo("comprobante").setValor(c.comprobante());
    }

    @Override
    protected void configurarLineas(EditorLineas<Linea> e) {
        e.texto("Insumo", l -> l.insumo().nombre())
         .cantidadEditable("Cantidad", Linea::cantidad, Linea::conCantidad, null)
         .comboEditablePorLinea("Unidad", Linea::unidad, Linea::conUnidad, l -> l.insumo().unidades(), s -> s)
         .monedaEditable("Costo unit.", Linea::costo, Linea::conCosto)
         .moneda("Subtotal", Linea::subtotal)
         .agregarCon(buscador, i -> new Linea(i, BigDecimal.ONE, i.unidades().get(0), i.costo()))
         .unico(l -> l.insumo().nombre())
         .vacio("La compra no tiene insumos", "Agrega el primero con el buscador de arriba.");
    }

    @Override protected List<Linea> lineasDe(Compra c) { return c.lineas(); }

    @Override
    protected String validarLinea(Linea l) {
        if (l.cantidad() == null || l.cantidad().signum() <= 0) {
            return "La cantidad debe ser mayor a 0";
        }
        return l.costo() == null || l.costo().signum() < 0 ? "El costo no puede ser negativo" : null;
    }

    @Override
    protected List<Total> totales(Valores v, List<Linea> lineas) {
        BigDecimal total = lineas.stream().map(Linea::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return List.of(Total.de("Líneas", String.valueOf(lineas.size())),
                Total.de("Subtotal", Formato.moneda(total)),
                Total.destacado("Total", Formato.moneda(total)));
    }

    /** Hueco bajo los totales (la compra real pondrá aquí el adjunto del comprobante). */
    @Override
    protected Node bajoTotales() {
        Label titulo = new Label("Comprobante");
        titulo.getStyleClass().add("texto-subtitulo");
        comprobanteInfo.getStyleClass().addAll("texto-muted", "texto-pequeno");
        comprobanteInfo.setWrapText(true);
        HBox fila = new HBox(Tokens.ESPACIO_SM, Iconos.crear(Iconos.ADJUNTO, Tokens.ICONO_SM), comprobanteInfo);
        fila.setAlignment(Pos.CENTER_LEFT);
        return new Tarjeta(titulo, fila);
    }

    @Override
    protected void alMostrarDocumento(Compra c) {
        comprobanteInfo.setText(c.comprobante() == null ? "Sin comprobante adjunto" : "Adjunto: " + c.comprobante() + ".pdf");
    }

    // ---------------------------------------------------------------- acciones de estado

    @Override
    protected void acciones(Compra c, BarraAcciones barra) {
        Boton alternar = Boton.fantasma(esEditable(c) ? "Ver en solo lectura" : "Volver a borrador", Iconos.OJO);
        alternar.alPulsar(this::alternarSoloLectura);
        barra.agregarNodo(alternar);
        if (esEditable(c)) {
            if (c.id() != null) {
                barra.agregarNodo(Boton.fantasma("Eliminar borrador", Iconos.ELIMINAR)
                        .alPulsar(() -> Toasts.info("En el ejemplo no se elimina")));
            }
            Boton confirmar = Boton.primario("Confirmar compra", Iconos.CHECK);
            confirmar.alPulsar(() -> confirmarYEjecutar(new Confirmacion.Pregunta("¿Confirmar la compra?",
                            "Se sumará el stock de " + c.lineas().size() + " insumos. La compra ya no podrá editarse.",
                            "Confirmar compra"), TipoAccion.NORMAL, confirmar, this::confirmar,
                    d -> Toasts.exito("Compra confirmada: stock actualizado")));
            barra.agregarNodo(confirmar);
        } else {
            barra.agregarNodo(Boton.secundario("Ver comprobante", Iconos.PDF)
                    .alPulsar(() -> Toasts.info("Aquí se abriría el comprobante")));
        }
    }

    /** Alterna BORRADOR ↔ CONFIRMADA sin preguntar (descarta cambios), para ver los dos modos. */
    public void alternarSoloLectura() {
        Compra c = documento();
        if (c == null) {
            return;
        }
        EstadoCompraEjemplo nuevo = esEditable(c) ? EstadoCompraEjemplo.CONFIRMADA : EstadoCompraEjemplo.BORRADOR;
        guardada = Objects.requireNonNullElse(guardada, c).conEstado(nuevo);
        mostrarDocumento(guardada);
    }

    private Compra confirmar() throws InterruptedException {
        Thread.sleep(400);
        guardada = guardada.conEstado(EstadoCompraEjemplo.CONFIRMADA);
        return guardada;
    }
}
