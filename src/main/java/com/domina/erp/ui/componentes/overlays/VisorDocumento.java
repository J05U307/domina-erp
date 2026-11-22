package com.domina.erp.ui.componentes.overlays;

import com.domina.erp.shared.archivos.TipoArchivo;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Tokens;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * Modal casi a pantalla completa para ver un comprobante (PDF o imagen):
 * cabecera con nombre del archivo, "Abrir con…" (aplicación del sistema),
 * "Guardar como…" y cerrar (Esc); al centro el {@link LienzoDocumento} (zoom,
 * arrastre, páginas) y a la derecha un panel de datos de solo lectura que
 * arma quien lo abre. No tiene acciones sobre el documento (anular, editar…).
 *
 * <pre>{@code
 * VisorDocumento.de(() -> almacen.obtener(compra.claveComprobante()), "Factura F001-123.pdf")
 *     .subtitulo("Compra N.º 0012")
 *     .estado(EstadoCompra.CONFIRMADA)
 *     .dato(Iconos.PROVEEDOR, "Proveedor", "Distribuidora Lácteos SAC")
 *     .dato(Iconos.CALENDARIO, "Fecha", "17/11/2026")
 *     .dato(Iconos.EFECTIVO, "Total", "S/ 320.00")
 *     .abrir();
 * }</pre>
 *
 * El archivo se obtiene en segundo plano ({@code Tareas}); si no existe o no
 * se puede mostrar, el centro muestra un {@code EstadoError}.
 */
public final class VisorDocumento extends OverlayBase<VisorDocumento> {

    private static final Logger log = LoggerFactory.getLogger(VisorDocumento.class);
    private static final double ANCHO_DATOS = 300;

    /** Un par etiqueta/valor del panel derecho. */
    public record Dato(Ikon icono, String etiqueta, String valor) {
    }

    private final Callable<Path> origen;
    private final String nombre;
    private final List<Dato> datos = new ArrayList<>();
    private final LienzoDocumento lienzo = new LienzoDocumento();
    private final Boton abrirCon = Boton.secundario("Abrir con…", Iconos.ABRIR_EXTERNO);
    private final Boton guardarComo = Boton.secundario("Guardar como…", Iconos.EXPORTAR);
    private Node estado;
    private String tituloDatos = "Detalle";
    private Runnable alCerrarUsuario;

    private VisorDocumento(Callable<Path> origen, String nombre) {
        super(nombre == null || nombre.isBlank() ? "Documento" : nombre, Tokens.ANCHO_MODAL_LG);
        this.origen = origen;
        this.nombre = nombre == null || nombre.isBlank() ? "documento" : nombre;
        abrirCon.tooltip("Abrir con la aplicación predeterminada del sistema");
        abrirCon.alPulsar(() -> abrirConSistema(lienzo.archivo()));
        guardarComo.alPulsar(this::guardarComo);
        abrirCon.disableProperty().bind(lienzo.archivoProperty().isNull());
        guardarComo.disableProperty().bind(lienzo.archivoProperty().isNull());
        super.alCerrar(() -> {
            lienzo.liberar();
            if (alCerrarUsuario != null) {
                alCerrarUsuario.run();
            }
        });
    }

    /** Archivo local; el título es su nombre. */
    public static VisorDocumento de(Path archivo) {
        return de(archivo, archivo == null ? null : String.valueOf(archivo.getFileName()));
    }

    public static VisorDocumento de(Path archivo, String nombre) {
        return new VisorDocumento(() -> archivo, nombre);
    }

    /** Archivo que se obtiene al abrir, en segundo plano (p. ej. {@code () -> almacen.obtener(clave)}). */
    public static VisorDocumento de(Callable<Path> obtener, String nombre) {
        return new VisorDocumento(obtener, nombre);
    }

    public VisorDocumento dato(String etiqueta, String valor) {
        return dato(null, etiqueta, valor);
    }

    public VisorDocumento dato(Ikon icono, String etiqueta, String valor) {
        datos.add(new Dato(icono, etiqueta, valor == null || valor.isBlank() ? "—" : valor));
        return this;
    }

    /** Badge de estado arriba del panel de datos (texto/tono/ícono del registro {@code Estados}). */
    public VisorDocumento estado(Enum<?> valor) {
        this.estado = valor == null ? null : EstadoBadge.de(valor);
        return this;
    }

    public VisorDocumento estado(String texto, Tono tono) {
        this.estado = texto == null ? null : Badge.de(texto, tono);
        return this;
    }

    /** Título del panel derecho (por defecto "Detalle"). */
    public VisorDocumento tituloDatos(String texto) {
        this.tituloDatos = texto;
        return this;
    }

    @Override
    public VisorDocumento alCerrar(Runnable accion) {
        this.alCerrarUsuario = accion;
        return this;
    }

    /** El lienzo (para pruebas y capturas). */
    public LienzoDocumento lienzo() {
        return lienzo;
    }

    @Override
    public VisorDocumento abrir() {
        contenido(construirCuerpo());
        focoInicial(lienzo);
        lienzo.cargar(origen);
        return super.abrir();
    }

    @Override
    boolean esDrawer() {
        return false;
    }

    @Override
    boolean pantallaCompleta() {
        return true;
    }

    @Override
    List<Node> accionesCabecera() {
        return List.of(abrirCon, guardarComo);
    }

    // ------------------------------------------------------------------ cuerpo

    private Node construirCuerpo() {
        HBox cuerpo = new HBox(Tokens.ESPACIO_XL, lienzo);
        cuerpo.getStyleClass().add("dm-visor");
        HBox.setHgrow(lienzo, Priority.ALWAYS);
        lienzo.setMaxWidth(Double.MAX_VALUE);
        if (!datos.isEmpty() || estado != null) {
            cuerpo.getChildren().add(panelDatos());
        }
        return cuerpo;
    }

    private Node panelDatos() {
        Label titulo = new Label(tituloDatos);
        titulo.getStyleClass().addAll("texto-subtitulo", "dm-visor__datos-titulo");
        HBox cabecera = new HBox(Tokens.ESPACIO_SM, titulo);
        cabecera.setAlignment(Pos.CENTER_LEFT);
        if (estado != null) {
            Region espacio = new Region();
            HBox.setHgrow(espacio, Priority.ALWAYS);
            cabecera.getChildren().addAll(espacio, estado);
        }
        VBox filas = new VBox();
        filas.getStyleClass().add("dm-visor__datos-lista");
        for (Dato d : datos) {
            filas.getChildren().add(fila(d));
        }
        if (!filas.getChildren().isEmpty()) {
            filas.getChildren().get(filas.getChildren().size() - 1).getStyleClass().add("dm-visor__dato--ultimo");
        }
        VBox panel = new VBox(Tokens.ESPACIO_MD, cabecera);
        if (!datos.isEmpty()) {
            panel.getChildren().add(filas);
        }
        panel.getStyleClass().add("dm-visor__datos");
        panel.setFillWidth(true);
        // El panel mide su contenido; si no cabe, hace scroll (no se estira).
        ScrollPane sp = new ScrollPane(panel);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("dm-visor__datos-scroll");
        sp.setMinWidth(ANCHO_DATOS);
        sp.setPrefWidth(ANCHO_DATOS);
        sp.setMaxWidth(ANCHO_DATOS);
        sp.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane col = new StackPane(sp);
        StackPane.setAlignment(sp, Pos.TOP_CENTER);
        col.setMinWidth(ANCHO_DATOS);
        col.setMaxWidth(ANCHO_DATOS);
        return col;
    }

    private static Node fila(Dato d) {
        Label etiqueta = new Label(d.etiqueta());
        etiqueta.getStyleClass().addAll("texto-pequeno", "texto-muted");
        Label valor = new Label(d.valor());
        valor.getStyleClass().add("dm-visor__dato-valor");
        valor.setWrapText(true);
        VBox textos = new VBox(2, etiqueta, valor);
        textos.setMinWidth(0);
        HBox.setHgrow(textos, Priority.ALWAYS);
        HBox fila = new HBox(Tokens.ESPACIO_MD);
        fila.getStyleClass().add("dm-visor__dato");
        fila.setAlignment(Pos.TOP_LEFT);
        if (d.icono() != null) {
            StackPane icono = new StackPane(Iconos.crear(d.icono(), Tokens.ICONO_SM));
            icono.getStyleClass().add("dm-visor__dato-icono");
            icono.setMinSize(32, 32);
            icono.setMaxSize(32, 32);
            fila.getChildren().add(icono);
        }
        fila.getChildren().add(textos);
        return fila;
    }

    // ------------------------------------------------------------------ acciones

    /** Abre el archivo con la aplicación predeterminada (fuera del hilo de UI). */
    public static void abrirConSistema(Path archivo) {
        if (archivo == null) {
            return;
        }
        Tareas.ejecutar(() -> {
            String so = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (so.contains("win") && Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(archivo.toFile());
            } else {
                // En Linux, xdg-open evita iniciar AWT junto a JavaFX/GTK.
                new ProcessBuilder(so.contains("mac") ? "open" : "xdg-open", archivo.toString())
                        .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            }
            return null;
        }, r -> { }, e -> {
            log.warn("No se pudo abrir {} con el sistema", archivo, e);
            Toasts.error("No se pudo abrir con otra aplicación");
        });
    }

    private void guardarComo() {
        Path actual = lienzo.archivo();
        if (actual == null) {
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Guardar como");
        fc.setInitialFileName(nombreConExtension(actual));
        String home = System.getProperty("user.home");
        if (home != null && Files.isDirectory(Path.of(home))) {
            fc.setInitialDirectory(new File(home));
        }
        Window w = lienzo.getScene() == null ? null : lienzo.getScene().getWindow();
        File destino = com.domina.erp.ui.infra.DialogosArchivo.guardar(fc, w);
        if (destino == null) {
            return;
        }
        Tareas.ejecutar(() -> {
            Files.copy(actual, destino.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return destino.getName();
        }, n -> Toasts.exito("Guardado como " + n), e -> {
            log.warn("No se pudo guardar una copia en {}", destino, e);
            Toasts.error("No se pudo guardar la copia");
        });
    }

    private String nombreConExtension(Path actual) {
        if (TipoArchivo.deNombre(nombre).isPresent()) {
            return nombre;
        }
        try {
            byte[] cab = Files.newInputStream(actual).readNBytes(16);
            return TipoArchivo.deContenido(cab).map(t -> nombre + "." + t.extension()).orElse(nombre);
        } catch (IOException e) {
            return nombre;
        }
    }
}
