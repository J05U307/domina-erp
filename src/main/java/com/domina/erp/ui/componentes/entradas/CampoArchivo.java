package com.domina.erp.ui.componentes.entradas;

import com.domina.erp.shared.archivos.ArchivoNoValidoException;
import com.domina.erp.shared.archivos.ReglasArchivos;
import com.domina.erp.shared.archivos.TipoArchivo;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.infra.Tooltips;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.overlays.FuenteDocumento;
import com.domina.erp.ui.componentes.overlays.VisorDocumento;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tokens;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Adjuntar un archivo (comprobante en PDF o foto): zona para elegirlo
 * (FileChooser) o arrastrarlo; con archivo muestra miniatura, nombre, tipo y
 * tamaño, y los botones Ver ({@link VisorDocumento}), Cambiar y Quitar. Valida
 * tipo y tamaño con {@link ReglasArchivos} antes de aceptarlo.
 *
 * <p><b>No guarda nada.</b> Su valor es un {@link Adjunto}: o un archivo nuevo
 * elegido ({@link Adjunto#ruta()}) que quien lo usa sube con
 * {@code AlmacenArchivos.guardar(ruta, "compras")}, o uno ya guardado
 * ({@link Adjunto#clave()}). Para "Ver" uno ya guardado hay que indicar
 * {@link #resolverCon} (p. ej. {@code almacen::obtener}).</p>
 *
 * <pre>{@code
 * CampoArchivo comprobante = new CampoArchivo().reglas(almacen.reglas()).resolverCon(almacen::obtener);
 * f.agregar(CampoFormulario.de("comprobante", "Comprobante", comprobante));
 * Adjunto a = comprobante.getValor();
 * String clave = a == null ? null : a.esNuevo() ? almacen.guardar(a.ruta(), "compras").clave() : a.clave();
 * }</pre>
 */
public final class CampoArchivo implements Entrada<CampoArchivo.Adjunto> {

    private static final Logger log = LoggerFactory.getLogger(CampoArchivo.class);
    private static final PseudoClass ARRASTRANDO = PseudoClass.getPseudoClass("arrastrando");
    private static final PseudoClass DESHABILITADO = PseudoClass.getPseudoClass("deshabilitado");
    private static final PseudoClass COMPACTO = PseudoClass.getPseudoClass("compacto");
    private static final double LADO_MINIATURA = 52;
    /** Por debajo de este ancho los botones quedan solo con ícono (con tooltip) y los textos pasan a 2 líneas. */
    static final double ANCHO_COMPACTO = 380;

    /**
     * Valor del campo.
     *
     * @param ruta   archivo local recién elegido ({@code null} si es uno ya guardado)
     * @param clave  clave en el almacén ({@code null} si es nuevo)
     * @param nombre nombre para mostrar
     * @param tamano bytes ({@code -1} si no se conoce)
     */
    public record Adjunto(Path ruta, String clave, String nombre, long tamano) {

        public static Adjunto nuevo(Path ruta) {
            long t;
            try {
                t = Files.size(ruta);
            } catch (IOException e) {
                t = -1;
            }
            return new Adjunto(ruta, null, String.valueOf(ruta.getFileName()), t);
        }

        public static Adjunto existente(String clave, String nombre, long tamano) {
            return new Adjunto(null, clave, nombre, tamano);
        }

        /** ¿Hay que subirlo al guardar? */
        public boolean esNuevo() {
            return ruta != null && clave == null;
        }
    }

    private final ObjectProperty<Adjunto> valor = new SimpleObjectProperty<>();
    private final VBox raiz = new VBox(Tokens.ESPACIO_XS);
    private final HBox zona = new HBox(Tokens.ESPACIO_MD);
    private final HBox tarjeta = new HBox(Tokens.ESPACIO_MD);
    private final VBox info = new VBox(2);
    private final HBox botones = new HBox(Tokens.ESPACIO_XS);
    private final StackPane miniatura = new StackPane();
    private final Label lblNombre = new Label();
    private final Label lblDetalle = new Label();
    private final Label lblAyuda = new Label();
    private final Label lblError = new Label();
    private final Boton ver = Boton.fantasma("Ver", Iconos.OJO).tamano(Tamano.SM);
    private final Boton cambiar = Boton.fantasma("Cambiar", Iconos.REFRESCAR).tamano(Tamano.SM);
    private final Boton quitar = Boton.icono(Iconos.ELIMINAR, "Quitar archivo");
    private final Boton elegir = Boton.secundario("Elegir archivo", Iconos.ADJUNTO).tamano(Tamano.SM);

    private ReglasArchivos reglas = ReglasArchivos.porDefecto();
    private Function<String, Path> resolver;
    private Consumer<VisorDocumento> configurarVisor = v -> { };
    private boolean deshabilitado;
    private boolean soloLectura;
    private Tarea<?> cargaMiniatura;
    private boolean errorExterno;
    private boolean errorLocal;
    private boolean compacto;

    public CampoArchivo() {
        raiz.getStyleClass().add("dm-campo-archivo");
        raiz.setFillWidth(true);

        // ---- zona vacía
        StackPane icono = new StackPane(Iconos.crear(Iconos.SUBIR, Tokens.ICONO_MD));
        icono.getStyleClass().add("dm-campo-archivo__icono");
        icono.setMinSize(40, 40);
        icono.setMaxSize(40, 40);
        Label principal = new Label("Arrastra un archivo aquí o elígelo");
        principal.getStyleClass().add("dm-campo-archivo__titulo");
        lblAyuda.getStyleClass().addAll("texto-pequeno", "texto-muted");
        // Nunca con "…": si no cabe en una línea, pasa a la siguiente.
        for (Label l : List.of(principal, lblAyuda, lblDetalle)) {
            l.setWrapText(true);
            l.setMinHeight(Region.USE_PREF_SIZE);
        }
        // El nombre: hasta 2 líneas, con "…" al medio si es más largo (completo en el tooltip).
        lblNombre.setWrapText(true);
        lblNombre.setTextOverrun(javafx.scene.control.OverrunStyle.CENTER_ELLIPSIS);
        lblNombre.maxHeightProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                () -> Math.ceil(lblNombre.getFont().getSize() * 2.7), lblNombre.fontProperty()));
        VBox textos = new VBox(2, principal, lblAyuda);
        textos.setMinWidth(0);
        HBox.setHgrow(textos, Priority.ALWAYS);
        zona.getChildren().addAll(icono, textos, elegir);
        zona.getStyleClass().add("dm-campo-archivo__zona");
        zona.setAlignment(Pos.CENTER_LEFT);
        zona.setOnMouseClicked(e -> {
            if (!dentroDe(e.getTarget(), elegir)) {   // el botón ya abre el selector
                elegirArchivo();
            }
        });
        elegir.alPulsar(this::elegirArchivo);

        // ---- tarjeta con archivo
        miniatura.getStyleClass().add("dm-campo-archivo__miniatura");
        miniatura.setMinSize(LADO_MINIATURA, LADO_MINIATURA);
        miniatura.setMaxSize(LADO_MINIATURA, LADO_MINIATURA);
        Rectangle recorte = new Rectangle(LADO_MINIATURA, LADO_MINIATURA);
        recorte.setArcWidth(12);
        recorte.setArcHeight(12);
        miniatura.setClip(recorte);
        lblNombre.getStyleClass().add("dm-campo-archivo__nombre");
        lblNombre.setMinWidth(0);
        lblDetalle.getStyleClass().addAll("texto-pequeno", "texto-muted");
        info.getChildren().addAll(lblNombre, lblDetalle);
        info.setMinWidth(0);
        info.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(info, Priority.ALWAYS);
        botones.getChildren().addAll(ver, cambiar, quitar);
        botones.setAlignment(Pos.CENTER_RIGHT);
        botones.setMinWidth(Region.USE_PREF_SIZE);
        tarjeta.getChildren().addAll(miniatura, info, botones);
        tarjeta.getStyleClass().add("dm-campo-archivo__tarjeta");
        tarjeta.setAlignment(Pos.CENTER_LEFT);
        ver.alPulsar(this::verArchivo);
        cambiar.alPulsar(this::elegirArchivo);
        quitar.alPulsar(() -> {
            limpiarMensaje();
            valor.set(null);
        });
        quitar.getStyleClass().add("dm-campo-archivo__quitar");

        lblError.getStyleClass().addAll("texto-pequeno", "dm-campo-archivo__error");
        lblError.setWrapText(true);
        mostrarNodo(lblError, false);

        raiz.getChildren().addAll(zona, tarjeta, lblError);
        for (Node n : List.of(zona, tarjeta)) {
            n.setOnDragOver(this::alArrastrar);
            n.setOnDragExited(e -> raiz.pseudoClassStateChanged(ARRASTRANDO, false));
            n.setOnDragDropped(this::alSoltar);
        }
        valor.addListener((o, a, b) -> pintar());
        elegir.tooltip("Elegir archivo");
        ver.tooltip("Ver archivo");
        cambiar.tooltip("Cambiar archivo");
        raiz.widthProperty().addListener((o, a, ancho) -> setCompacto(esCompacto(ancho.doubleValue())));
        actualizarAyuda();
        pintar();
    }

    /** ¿Con este ancho va en modo compacto? (lógica pura, para pruebas). */
    static boolean esCompacto(double ancho) {
        return ancho > 0 && ancho < ANCHO_COMPACTO;
    }

    /** Modo compacto: "Elegir archivo", "Ver" y "Cambiar" solo con ícono (el texto queda en el tooltip). */
    private void setCompacto(boolean valor) {
        if (valor == compacto) {
            return;
        }
        compacto = valor;
        javafx.scene.control.ContentDisplay modo = valor ? javafx.scene.control.ContentDisplay.GRAPHIC_ONLY
                : javafx.scene.control.ContentDisplay.LEFT;
        for (Boton b : List.of(elegir, ver, cambiar)) {
            b.setContentDisplay(modo);
        }
        // Con archivo: los botones pasan bajo el nombre para que este no se parta letra a letra.
        if (valor) {
            tarjeta.getChildren().remove(botones);
            info.getChildren().add(botones);
            botones.setAlignment(Pos.CENTER_RIGHT);
            botones.setMaxWidth(Double.MAX_VALUE);
            tarjeta.setAlignment(Pos.TOP_LEFT);
        } else {
            info.getChildren().remove(botones);
            tarjeta.getChildren().add(botones);
            botones.setAlignment(Pos.CENTER_RIGHT);
            tarjeta.setAlignment(Pos.CENTER_LEFT);
        }
        raiz.pseudoClassStateChanged(COMPACTO, valor);
    }

    // ------------------------------------------------------------------ configuración

    public CampoArchivo reglas(ReglasArchivos nuevas) {
        this.reglas = nuevas == null ? ReglasArchivos.porDefecto() : nuevas;
        actualizarAyuda();
        return this;
    }

    /** Cómo obtener la ruta local de un adjunto ya guardado (se llama en segundo plano). */
    public CampoArchivo resolverCon(Function<String, Path> obtener) {
        this.resolver = obtener;
        pintar();
        return this;
    }

    /** Ajusta el visor que abre "Ver" (subtítulo, datos, estado). */
    public CampoArchivo alVer(Consumer<VisorDocumento> configurar) {
        this.configurarVisor = configurar == null ? v -> { } : configurar;
        return this;
    }

    /** Solo "Ver": sin elegir, cambiar ni quitar (documento no editable). */
    public CampoArchivo soloLectura(boolean valor) {
        this.soloLectura = valor;
        pintar();
        return this;
    }

    /**
     * Valida y acepta un archivo (lo mismo que elegirlo o soltarlo).
     *
     * @return {@code false} si no se aceptó (el motivo se muestra bajo el campo)
     */
    public boolean seleccionar(Path archivo) {
        try {
            reglas.validar(archivo);
        } catch (ArchivoNoValidoException e) {
            mostrarMensaje(e.getMessage());
            return false;
        } catch (RuntimeException e) {
            log.warn("No se pudo leer {}", archivo, e);
            mostrarMensaje("No se pudo leer el archivo.");
            return false;
        }
        limpiarMensaje();
        valor.set(Adjunto.nuevo(archivo));
        return true;
    }

    // ------------------------------------------------------------------ Entrada

    @Override
    public ObjectProperty<Adjunto> valorProperty() {
        return valor;
    }

    @Override
    public void setError(boolean conError) {
        errorExterno = conError;
        raiz.pseudoClassStateChanged(ERROR, errorExterno || errorLocal);
    }

    @Override
    public void setDeshabilitada(boolean valor) {
        this.deshabilitado = valor;
        pintar();
    }

    @Override
    public void enfocar() {
        (zona.isVisible() ? elegir : ver).requestFocus();
    }

    @Override
    public Node nodo() {
        return raiz;
    }

    // ------------------------------------------------------------------ interno

    private boolean editable() {
        return !deshabilitado && !soloLectura;
    }

    private void pintar() {
        Adjunto a = valor.get();
        boolean hay = a != null;
        mostrarNodo(zona, !hay);
        mostrarNodo(tarjeta, hay);
        raiz.pseudoClassStateChanged(DESHABILITADO, deshabilitado);
        elegir.setDisable(!editable());
        zona.setDisable(!editable());
        mostrarNodo(cambiar, editable());
        mostrarNodo(quitar, editable());
        if (!hay) {
            cancelarMiniatura();
            return;
        }
        lblNombre.setText(a.nombre());
        Tooltips.instalar(lblNombre, a.nombre());
        TipoArchivo tipo = TipoArchivo.deNombre(a.nombre()).orElse(null);
        String detalle = tipo == null ? "Archivo" : tipo == TipoArchivo.PDF ? "PDF" : "Imagen " + tipo.extension().toUpperCase(Locale.ROOT);
        if (a.tamano() >= 0) {
            detalle += " · " + ReglasArchivos.tamanoLegible(a.tamano());
        }
        lblDetalle.setText(detalle);
        boolean puedeVer = a.ruta() != null || (a.clave() != null && resolver != null);
        ver.setDisable(!puedeVer);
        cargarMiniatura(a, tipo);
    }

    private void cargarMiniatura(Adjunto a, TipoArchivo tipo) {
        cancelarMiniatura();
        miniatura.getChildren().setAll(Iconos.crear(tipo == null || tipo == TipoArchivo.PDF ? Iconos.PDF : Iconos.IMAGEN,
                Tokens.ICONO_MD));
        miniatura.getStyleClass().remove("dm-campo-archivo__miniatura--imagen");
        if (a.ruta() == null && (a.clave() == null || resolver == null)) {
            return;
        }
        cargaMiniatura = Tareas.ejecutar(() -> {
            Path p = a.ruta() != null ? a.ruta() : resolver.apply(a.clave());
            return FuenteDocumento.miniatura(p, LADO_MINIATURA);
        }, img -> {
            if (valor.get() == a) {
                mostrarMiniatura(img, tipo == TipoArchivo.PDF);
            }
        }, e -> log.debug("Sin miniatura para {}: {}", a.nombre(), e.getMessage()));
    }

    private void mostrarMiniatura(Image img, boolean pdf) {
        ImageView iv = new ImageView(img);
        iv.setPreserveRatio(true);
        iv.setSmooth(true);
        // "cover": llena el cuadro recortando lo que sobra.
        double escala = LADO_MINIATURA / Math.min(img.getWidth(), img.getHeight());
        iv.setFitWidth(img.getWidth() * escala);
        iv.setFitHeight(img.getHeight() * escala);
        Region borde = new Region();
        borde.getStyleClass().add("dm-campo-archivo__borde-miniatura");
        borde.setMouseTransparent(true);
        miniatura.getChildren().setAll(iv, borde);
        StackPane.setAlignment(iv, pdf ? Pos.TOP_CENTER : Pos.CENTER);   // de un PDF se ve el encabezado
        miniatura.getStyleClass().add("dm-campo-archivo__miniatura--imagen");
    }

    private void cancelarMiniatura() {
        if (cargaMiniatura != null) {
            cargaMiniatura.cancelar();
            cargaMiniatura = null;
        }
    }

    private void elegirArchivo() {
        if (!editable() || raiz.getScene() == null) {
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Elegir archivo");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("PDF o imagen (" + TipoArchivo.listaLegible() + ")",
                        "*.pdf", "*.png", "*.jpg", "*.jpeg", "*.PDF", "*.PNG", "*.JPG", "*.JPEG"),
                new FileChooser.ExtensionFilter("Todos los archivos", "*.*"));
        File f = com.domina.erp.ui.infra.DialogosArchivo.abrir(fc, raiz.getScene().getWindow());
        if (f != null) {
            seleccionar(f.toPath());
        }
    }

    private void alArrastrar(DragEvent e) {
        if (editable() && e.getDragboard().hasFiles() && e.getDragboard().getFiles().size() == 1) {
            e.acceptTransferModes(TransferMode.COPY);
            raiz.pseudoClassStateChanged(ARRASTRANDO, true);
        }
        e.consume();
    }

    private void alSoltar(DragEvent e) {
        raiz.pseudoClassStateChanged(ARRASTRANDO, false);
        boolean ok = false;
        if (editable() && e.getDragboard().hasFiles()) {
            List<File> archivos = e.getDragboard().getFiles();
            if (archivos.size() == 1) {
                ok = seleccionar(archivos.get(0).toPath());
            } else {
                mostrarMensaje("Suelta un solo archivo.");
            }
        }
        e.setDropCompleted(ok);
        e.consume();
    }

    private void verArchivo() {
        Adjunto a = valor.get();
        if (a == null) {
            return;
        }
        VisorDocumento v = a.ruta() != null ? VisorDocumento.de(a.ruta(), a.nombre())
                : VisorDocumento.de(() -> resolver.apply(a.clave()), a.nombre());
        configurarVisor.accept(v);
        v.abrir();
    }

    private void actualizarAyuda() {
        lblAyuda.setText(TipoArchivo.listaLegible() + " · máx. " + ReglasArchivos.tamanoLegible(reglas.tamanoMaximo()));
    }

    private void mostrarMensaje(String texto) {
        lblError.setText(texto);
        mostrarNodo(lblError, true);
        errorLocal = true;
        raiz.pseudoClassStateChanged(ERROR, true);
        Movimiento.sacudir(raiz);
    }

    private void limpiarMensaje() {
        mostrarNodo(lblError, false);
        errorLocal = false;
        raiz.pseudoClassStateChanged(ERROR, errorExterno);
    }

    private static boolean dentroDe(Object objetivo, Node contenedor) {
        for (Node n = objetivo instanceof Node x ? x : null; n != null; n = n.getParent()) {
            if (n == contenedor) {
                return true;
            }
        }
        return false;
    }

    private static void mostrarNodo(Node n, boolean visible) {
        n.setVisible(visible);
        n.setManaged(visible);
    }
}
