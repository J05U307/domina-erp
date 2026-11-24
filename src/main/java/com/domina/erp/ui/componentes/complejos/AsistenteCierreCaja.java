package com.domina.erp.ui.componentes.complejos;

import com.domina.erp.ui.componentes.basicos.Switch;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.overlays.Modal;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Hilos;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Consumer;

/**
 * Asistente de cierre de caja en tres pasos (sobre {@link Wizard}): contar el
 * efectivo (a mano o por billetes y monedas), revisar el resumen con la
 * diferencia y confirmar con una observación (obligatoria si hay diferencia).
 * No depende del backend: recibe un {@link DatosCierre} y entrega el resultado
 * a un {@link Confirmador}.
 *
 * <pre>{@code
 * new AsistenteCierreCaja(datos)
 *     .alConfirmar((contado, obs, exito, error) -> Tareas.ejecutar(
 *         () -> controller.cerrar(sesion, contado, obs),
 *         r -> exito.run(),
 *         e -> error.accept(Errores.mensaje(e))))
 *     .alExito(() -> Toasts.exito("Caja cerrada"))
 *     .abrir();
 * }</pre>
 */
public final class AsistenteCierreCaja {

    private static final Logger log = LoggerFactory.getLogger(AsistenteCierreCaja.class);

    /** Total de un medio de pago que no es efectivo (Yape, Plin, tarjeta...). */
    public record MedioPago(String nombre, BigDecimal total) {
    }

    /** Datos del resumen de la sesión de caja que se va a cerrar. */
    public record DatosCierre(BigDecimal montoInicial, BigDecimal ventasEfectivo, BigDecimal ingresos,
                              BigDecimal egresos, List<MedioPago> otrosMedios) {

        public DatosCierre {
            montoInicial = cero(montoInicial);
            ventasEfectivo = cero(ventasEfectivo);
            ingresos = cero(ingresos);
            egresos = cero(egresos);
            otrosMedios = otrosMedios == null ? List.of() : List.copyOf(otrosMedios);
        }

        /** Efectivo que debería haber: inicial + ventas en efectivo + ingresos − egresos. */
        public BigDecimal esperado() {
            return montoInicial.add(ventasEfectivo).add(ingresos).subtract(egresos);
        }

        public BigDecimal totalOtrosMedios() {
            return otrosMedios.stream().map(m -> cero(m.total())).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        private static BigDecimal cero(BigDecimal v) {
            return v == null ? BigDecimal.ZERO : v;
        }
    }

    /**
     * Quien cierra la caja de verdad. Debe llamar a {@code alExito} o a
     * {@code alError(mensaje)} (desde cualquier hilo) cuando termine.
     */
    @FunctionalInterface
    public interface Confirmador {
        void confirmar(BigDecimal contado, String observacion, Runnable alExito, Consumer<String> alError);
    }

    private final DatosCierre datos;
    private final CampoFormulario<BigDecimal> campoContado = CampoFormulario.moneda("contado", "Total contado");
    private final Switch porDenominaciones = Switch.de("Contar por billetes y monedas");
    private final ContadorDenominaciones contador = new ContadorDenominaciones();
    private final CampoFormulario<String> observacion =
            CampoFormulario.area("observacion", "Observación").max(300);
    private final Label diferenciaTexto = new Label();
    private final HBox cajaDiferencia = new HBox(Tokens.ESPACIO_MD);
    private final Label contadoResumen = new Label();
    private final Alerta aviso = Alerta.de(Tono.INFO);
    private final Wizard wizard;
    private Confirmador confirmador;
    private Runnable alExito = () -> { };
    private Modal modal;
    private BigDecimal diferenciaMostrada = BigDecimal.ZERO;

    public AsistenteCierreCaja(DatosCierre datos) {
        this.datos = datos;
        wizard = new Wizard(List.of(
                new Wizard.Paso("Contar efectivo", construirPasoContar(), this::validarContado),
                Wizard.Paso.de("Resumen", construirPasoResumen()),
                new Wizard.Paso("Confirmar", construirPasoConfirmar(), this::validarObservacion)))
                .textoFinalizar("Cerrar caja")
                .alCambiarPaso(this::alCambiarPaso)
                .alFinalizar(this::finalizar);
        wizard.botonFinalizar().getStyleClass().remove("dm-boton--primario");
        wizard.botonFinalizar().getStyleClass().add("dm-boton--peligro");
    }

    /** Define quién cierra la caja realmente (backend). */
    public AsistenteCierreCaja alConfirmar(Confirmador confirmador) {
        this.confirmador = confirmador;
        return this;
    }

    /** Se ejecuta (en el hilo de UI) cuando el cierre salió bien; si está en un modal, éste se cierra antes. */
    public AsistenteCierreCaja alExito(Runnable accion) {
        this.alExito = accion == null ? () -> { } : accion;
        return this;
    }

    public Node nodo() {
        return wizard.nodo();
    }

    /** Lo presenta dentro de un {@link Modal} persistente que mide su contenido. */
    public Modal abrir() {
        modal = Modal.nuevo("Cerrar caja").subtitulo("Cuenta el efectivo, revisa la diferencia y confirma")
                .ancho(680).persistente().contenido(nodo());
        modal.focoInicial(campoContado.entrada()::enfocar);
        modal.abrir();
        return modal;
    }

    // ------------------------------------------------------------ paso 1

    private Node construirPasoContar() {
        Label ayuda = new Label("Cuenta solo el efectivo que hay en la caja (sin Yape, Plin ni tarjetas).");
        ayuda.getStyleClass().add("dm-cierre__ayuda");
        ayuda.setWrapText(true);

        campoContado.entrada().setValor(null);
        campoContado.nodo().getStyleClass().add("dm-cierre__contado");

        Node nodoContador = contador.nodo();
        nodoContador.setVisible(false);
        nodoContador.setManaged(false);
        porDenominaciones.selectedProperty().addListener((o, a, activo) -> {
            nodoContador.setVisible(activo);
            nodoContador.setManaged(activo);
            campoContado.deshabilitado(activo);
            if (activo) {
                campoContado.entrada().setValor(contador.totalProperty().get());
                contador.enfocar();
            } else {
                campoContado.entrada().enfocar();
            }
        });
        contador.totalProperty().addListener((o, a, total) -> {
            if (porDenominaciones.isSelected()) {
                campoContado.entrada().setValor(total);
            }
        });

        VBox caja = new VBox(Tokens.ESPACIO_MD, ayuda, campoContado.nodo(), porDenominaciones, nodoContador);
        caja.getStyleClass().add("dm-cierre__paso");
        return caja;
    }

    private boolean validarContado() {
        BigDecimal v = campoContado.entrada().getValor();
        if (v == null || campoContado.entrada().textoInvalido()) {
            campoContado.mostrarError("Escribe el total contado (puede ser S/ 0.00).");
            return false;
        }
        campoContado.limpiarError();
        return true;
    }

    // ------------------------------------------------------------ paso 2

    private Node construirPasoResumen() {
        VBox calculo = new VBox(Tokens.ESPACIO_SM,
                titulo("Efectivo en caja"),
                fila("Monto inicial", datos.montoInicial(), false),
                fila("Ventas en efectivo", datos.ventasEfectivo(), false),
                fila("Ingresos", datos.ingresos(), false),
                fila("Egresos", datos.egresos(), false, "− "),
                separador(),
                fila("Esperado", datos.esperado(), true),
                contadoFila());
        calculo.setMinWidth(260);
        HBox.setHgrow(calculo, Priority.ALWAYS);
        calculo.setPrefWidth(280);

        VBox otros = new VBox(Tokens.ESPACIO_SM, titulo("Otros medios de pago"));
        Label nota = new Label("No entran a caja");
        nota.getStyleClass().add("dm-cierre__nota");
        otros.getChildren().add(nota);
        if (datos.otrosMedios().isEmpty()) {
            Label vacio = new Label("Sin otros medios de pago");
            vacio.getStyleClass().add("dm-cierre__nota");
            otros.getChildren().add(vacio);
        }
        for (MedioPago m : datos.otrosMedios()) {
            otros.getChildren().add(fila(m.nombre(), m.total(), false));
        }
        otros.getChildren().addAll(separador(), fila("Total general", datos.totalOtrosMedios(), true));
        otros.setMinWidth(240);
        HBox.setHgrow(otros, Priority.ALWAYS);
        otros.setPrefWidth(260);

        HBox columnas = new HBox(Tokens.ESPACIO_XL, calculo, otros);
        columnas.setAlignment(Pos.TOP_LEFT);

        cajaDiferencia.getStyleClass().add("dm-cierre__diferencia");
        cajaDiferencia.setAlignment(Pos.CENTER);
        diferenciaTexto.getStyleClass().add("dm-cierre__diferencia-texto");
        cajaDiferencia.getChildren().add(diferenciaTexto);
        cajaDiferencia.setMaxWidth(Double.MAX_VALUE);

        VBox caja = new VBox(Tokens.ESPACIO_LG, columnas, cajaDiferencia);
        caja.getStyleClass().add("dm-cierre__paso");
        return caja;
    }

    private Node contadoFila() {
        Label etiqueta = new Label("Contado");
        etiqueta.getStyleClass().add("dm-cierre__fila-etiqueta");
        contadoResumen.getStyleClass().addAll("dm-cierre__fila-valor", "dm-cierre__fila-valor--fuerte");
        return filaDe(etiqueta, contadoResumen);
    }

    private static Label titulo(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("dm-cierre__titulo");
        return l;
    }

    private static Region separador() {
        Region linea = new Region();
        linea.getStyleClass().add("dm-cierre__separador");
        linea.setMinHeight(1);
        linea.setPrefHeight(1);
        linea.setMaxHeight(1);
        return linea;
    }

    private static Node fila(String texto, BigDecimal valor, boolean fuerte) {
        return fila(texto, valor, fuerte, "");
    }

    private static Node fila(String texto, BigDecimal valor, boolean fuerte, String signo) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("dm-cierre__fila-etiqueta");
        Label v = new Label(signo + Formato.moneda(valor));
        v.getStyleClass().add("dm-cierre__fila-valor");
        if (fuerte) {
            v.getStyleClass().add("dm-cierre__fila-valor--fuerte");
            etiqueta.getStyleClass().add("dm-cierre__fila-etiqueta--fuerte");
        }
        return filaDe(etiqueta, v);
    }

    private static HBox filaDe(Label etiqueta, Label valor) {
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox fila = new HBox(Tokens.ESPACIO_SM, etiqueta, espacio, valor);
        fila.setAlignment(Pos.CENTER_LEFT);
        return fila;
    }

    /** Diferencia = contado − esperado (positiva: sobra; negativa: falta). */
    private BigDecimal diferencia() {
        BigDecimal contado = campoContado.entrada().getValor();
        return (contado == null ? BigDecimal.ZERO : contado).subtract(datos.esperado());
    }

    private void actualizarResumen() {
        BigDecimal contado = campoContado.entrada().getValor();
        contadoResumen.setText(Formato.moneda(contado == null ? BigDecimal.ZERO : contado));
        BigDecimal dif = diferencia();
        int signo = dif.signum();
        cajaDiferencia.getStyleClass().removeAll(
                "dm-cierre__diferencia--cuadra", "dm-cierre__diferencia--sobra", "dm-cierre__diferencia--falta");
        cajaDiferencia.getStyleClass().add(switch (signo) {
            case 0 -> "dm-cierre__diferencia--cuadra";
            case 1 -> "dm-cierre__diferencia--sobra";
            default -> "dm-cierre__diferencia--falta";
        });
        if (signo == 0) {
            diferenciaTexto.setText("Cuadra");
        } else {
            String prefijo = signo > 0 ? "Sobran " : "Faltan ";
            Movimiento.contar(diferenciaTexto, diferenciaMostrada.abs(), dif.abs(), v -> prefijo + Formato.moneda(v));
        }
        diferenciaMostrada = dif;
        Movimiento.pulso(cajaDiferencia);
    }

    // ------------------------------------------------------------ paso 3

    private Node construirPasoConfirmar() {
        aviso.setMaxWidth(Double.MAX_VALUE);
        observacion.placeholder("Ej.: se entregó vuelto de más, billete falso, etc.");
        VBox caja = new VBox(Tokens.ESPACIO_LG, aviso, observacion.nodo());
        caja.getStyleClass().add("dm-cierre__paso");
        return caja;
    }

    private void actualizarConfirmacion() {
        BigDecimal dif = diferencia();
        BigDecimal contado = campoContado.entrada().getValor();
        String base = "Vas a cerrar la caja con " + Formato.moneda(contado == null ? BigDecimal.ZERO : contado)
                + " contados (esperado " + Formato.moneda(datos.esperado()) + "). ";
        if (dif.signum() == 0) {
            aviso.setTono(Tono.EXITO);
            aviso.mostrar(base + "La caja cuadra.");
            observacion.ayuda("Opcional", Tono.NEUTRO);
        } else {
            boolean sobra = dif.signum() > 0;
            aviso.setTono(sobra ? Tono.ADVERTENCIA : Tono.PELIGRO);
            aviso.mostrar(base + (sobra ? "Sobran " : "Faltan ") + Formato.moneda(dif.abs()) + ".");
            observacion.ayuda("Obligatoria porque hay diferencia", Tono.ADVERTENCIA);
        }
    }

    private boolean validarObservacion() {
        String texto = observacion.entrada().getValor();
        if (diferencia().signum() != 0 && (texto == null || texto.isBlank())) {
            observacion.mostrarError("Explica el motivo de la diferencia para poder cerrar la caja.");
            observacion.entrada().enfocar();
            return false;
        }
        observacion.limpiarError();
        return true;
    }

    // ------------------------------------------------------------ flujo

    private void alCambiarPaso(int paso) {
        if (paso == 1) {
            actualizarResumen();
        } else if (paso == 2) {
            actualizarConfirmacion();
            observacion.limpiarError();
        }
    }

    private void finalizar(Runnable terminar) {
        if (confirmador == null) {
            log.warn("AsistenteCierreCaja sin confirmador: no se cierra nada");
            terminar.run();
            return;
        }
        BigDecimal contado = campoContado.entrada().getValor();
        String texto = observacion.entrada().getValor();
        confirmador.confirmar(contado, texto, () -> Hilos.enUi(() -> {
            terminar.run();
            if (modal != null) {
                modal.cerrar();
            }
            alExito.run();
        }), mensaje -> Hilos.enUi(() -> {
            terminar.run();
            observacion.mostrarError(mensaje == null || mensaje.isBlank() ? "No se pudo cerrar la caja." : mensaje);
        }));
    }
}
