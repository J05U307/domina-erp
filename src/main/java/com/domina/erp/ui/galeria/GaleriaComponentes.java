package com.domina.erp.ui.galeria;

import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.configuracion.entity.TipoMedioPago;
import com.domina.erp.inventario.entity.TipoMovimiento;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.seguridad.dto.UsuarioSesionResponse;
import com.domina.erp.shared.enums.Estado;
import com.domina.erp.shared.exception.DetalleError;
import com.domina.erp.shared.exception.ValidacionException;
import com.domina.erp.shared.session.SesionUsuario;
import com.domina.erp.ui.app.RaizApp;
import com.domina.erp.ui.componentes.basicos.Avatar;
import com.domina.erp.ui.componentes.basicos.Badge;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Chip;
import com.domina.erp.ui.componentes.basicos.EstadoBadge;
import com.domina.erp.ui.componentes.basicos.Switch;
import com.domina.erp.ui.componentes.basicos.Tamano;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.bloques.BarraFiltros;
import com.domina.erp.ui.componentes.bloques.BarraStock;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.EncabezadoPagina;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.bloques.Paginador;
import com.domina.erp.ui.componentes.bloques.Pestanas;
import com.domina.erp.ui.componentes.bloques.Seccion;
import com.domina.erp.ui.componentes.bloques.Tarjeta;
import com.domina.erp.ui.componentes.bloques.TarjetaKpi;
import com.domina.erp.ui.componentes.entradas.CampoArea;
import com.domina.erp.ui.componentes.entradas.CampoBusqueda;
import com.domina.erp.ui.componentes.entradas.CampoCantidad;
import com.domina.erp.ui.componentes.entradas.CampoFecha;
import com.domina.erp.ui.componentes.entradas.CampoMoneda;
import com.domina.erp.ui.componentes.entradas.CampoNumero;
import com.domina.erp.ui.componentes.entradas.CampoPassword;
import com.domina.erp.ui.componentes.entradas.CampoTexto;
import com.domina.erp.ui.componentes.entradas.ComboBuscable;
import com.domina.erp.ui.componentes.entradas.ComboEnum;
import com.domina.erp.ui.componentes.entradas.Entrada;
import com.domina.erp.ui.componentes.entradas.RangoFechas;
import com.domina.erp.ui.componentes.entradas.SegmentedControl;
import com.domina.erp.ui.componentes.estados.Esqueleto;
import com.domina.erp.ui.componentes.estados.EstadoError;
import com.domina.erp.ui.componentes.estados.EstadoVacio;
import com.domina.erp.ui.componentes.overlays.Confirmacion;
import com.domina.erp.ui.componentes.overlays.Drawer;
import com.domina.erp.ui.componentes.overlays.MenuAcciones;
import com.domina.erp.ui.componentes.overlays.Modal;
import com.domina.erp.ui.componentes.overlays.ModalFormulario;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.componentes.tabla.AccionFila;
import com.domina.erp.ui.componentes.tabla.ContextoAccion;
import com.domina.erp.ui.componentes.tabla.TipoAccion;
import com.domina.erp.ui.infra.Formato;
import com.domina.erp.ui.infra.Preferencias;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tema;
import com.domina.erp.ui.tema.Tokens;
import atlantafx.base.controls.Popover;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Galería de componentes (doc 12 · 09-2 tarea 1.3). Se abre con
 * {@code --galeria} en lugar del login: índice de secciones a la izquierda,
 * contenido con scroll a la derecha y, arriba, el cambio claro/oscuro y el
 * switch "Reducir animaciones".
 *
 * <h2>Cómo agregar una sección</h2>
 * Cada sección se registra en {@link #registrarSecciones()} con
 * {@link #registrar(String, String, Supplier)}; la fábrica se ejecuta la
 * primera vez que se abre. Las tareas 1.9 (Tabla), 1.10 (Complejos) y 1.11
 * (Plantillas) solo deben añadir su línea {@code registrar(...)} en los
 * puntos marcados con {@code // PUNTO DE EXTENSIÓN}.
 *
 * <p>Como las tablas reales necesitan sesión, la galería abre una sesión
 * simulada en memoria (rol ADMINISTRADOR, sin usuario en la BD): no depende de
 * que exista ningún usuario. Sirve para leer listados; no para guardar datos
 * que exijan un usuario real.
 */
@Component
@Lazy
public class GaleriaComponentes {

    private static final Logger log = LoggerFactory.getLogger(GaleriaComponentes.class);

    private record EntradaIndice(String id, String titulo, Supplier<SeccionGaleria> fabrica) {
    }

    private final SesionUsuario sesionUsuario;
    private final Environment entorno;
    private final List<EntradaIndice> secciones = new ArrayList<>();
    private final Map<String, SeccionGaleria> construidas = new HashMap<>();
    private final ToggleGroup grupoIndice = new ToggleGroup();
    private final ScrollPane scroll = new ScrollPane();
    private final Label estadoSesion = new Label("Iniciando sesión…");
    private String seccionActual;

    public GaleriaComponentes(SesionUsuario sesionUsuario, Environment entorno) {
        this.sesionUsuario = sesionUsuario;
        this.entorno = entorno;
    }

    // ================================================================ vista

    /** Construye la pantalla completa de la Galería. */
    public Node vista() {
        if (secciones.isEmpty()) {
            registrarSecciones();
        }
        iniciarSesionDeMuestra();

        VBox indice = new VBox(2);
        indice.getStyleClass().add("dm-galeria__indice");
        Label cabeceraIndice = new Label("SECCIONES");
        cabeceraIndice.getStyleClass().addAll("texto-pequeno", "dm-galeria__indice-titulo");
        indice.getChildren().add(cabeceraIndice);
        for (EntradaIndice e : secciones) {
            ToggleButton item = new ToggleButton(e.titulo());
            item.getStyleClass().add("dm-galeria__item");
            item.setToggleGroup(grupoIndice);
            item.setMaxWidth(Double.MAX_VALUE);
            item.setUserData(e.id());
            item.setOnAction(ev -> {
                if (item.isSelected()) {
                    mostrar(e.id());
                } else {
                    item.setSelected(true);
                }
            });
            indice.getChildren().add(item);
        }
        ScrollPane scrollIndice = new ScrollPane(indice);
        scrollIndice.setFitToWidth(true);
        scrollIndice.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollIndice.getStyleClass().add("dm-galeria__indice-scroll");
        scrollIndice.setPrefWidth(230);
        scrollIndice.setMinWidth(230);

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("dm-galeria__contenido");

        BorderPane raiz = new BorderPane();
        raiz.setTop(cabecera());
        raiz.setLeft(scrollIndice);
        raiz.setCenter(scroll);
        raiz.getStyleClass().add("dm-galeria");

        mostrar(opcion("galeria.seccion", secciones.get(0).id()));
        aplicarOpcionesDeDesarrollo(raiz);
        return raiz;
    }

    /**
     * Opciones para depuración y capturas (se pasan como argumentos):
     * {@code --galeria.seccion=overlays}, {@code --galeria.tema=oscuro} y
     * {@code --galeria.scroll=0.5} (0 = arriba, 1 = abajo) y
     * {@code --galeria.capturar=/carpeta} (guarda un PNG por sección y tema y sale).
     */
    private void aplicarOpcionesDeDesarrollo(Node raiz) {
        if ("oscuro".equals(opcion("galeria.tema", ""))) {
            Tema.establecer(Tema.Modo.OSCURO);
        }
        String carpeta = opcion("galeria.capturar", "");
        if (!carpeta.isEmpty()) {
            javafx.application.Platform.runLater(() -> new CapturasGaleria(escena(raiz), scroll,
                    secciones.stream().map(EntradaIndice::id).toList(), this::mostrar,
                    escenasDeOverlays(), escenasDePopups(), java.nio.file.Path.of(carpeta)).iniciar());
        }
        String desplazamiento = opcion("galeria.scroll", "");
        if (!desplazamiento.isEmpty()) {
            javafx.application.Platform.runLater(() -> javafx.application.Platform.runLater(() ->
                    scroll.setVvalue(Double.parseDouble(desplazamiento))));
        }
    }

    private String opcion(String clave, String porDefecto) {
        String valor = entorno.getProperty(clave);
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        return secciones.stream().anyMatch(e -> e.id().equals(valor)) || !clave.equals("galeria.seccion")
                ? valor : porDefecto;
    }

    /** Agrega una sección al índice (el orden de registro es el del índice). */
    public void registrar(String id, String titulo, Supplier<SeccionGaleria> fabrica) {
        secciones.add(new EntradaIndice(id, titulo, fabrica));
    }

    /**
     * Registro de secciones. Cada fase agrega aquí las suyas.
     */
    protected void registrarSecciones() {
        registrar("tokens", "Tokens", this::seccionTokens);
        registrar("animaciones", "Animaciones", this::seccionAnimaciones);
        registrar("basicos", "Básicos", this::seccionBasicos);
        registrar("entradas", "Entradas", this::seccionEntradas);
        registrar("formulario", "Formulario", this::seccionFormulario);
        registrar("filtros", "Filtros y encabezado", this::seccionFiltros);
        registrar("tarjetas", "Tarjetas, KPI y stock", this::seccionTarjetas);
        registrar("pestanas", "Pestañas", this::seccionPestanas);
        registrar("estados", "Estados de pantalla", this::seccionEstados);
        registrar("overlays", "Overlays", this::seccionOverlays);
        registrar("complejos", "Complejos", this::seccionComplejos);
        registrar("documentos", "Documentos y archivos", SeccionDocumentos::crear);
        registrar("plantillas", "Plantillas (tabla, tarjetas…)", this::seccionPlantillas);
        registrar("pos", "Punto de venta", SeccionPos::crear);
        registrar("ticket", "Ticket", SeccionTicket::crear);
        registrar("exportacion", "Exportación", SeccionExportacion::crear);
    }

    private void mostrar(String id) {
        EntradaIndice entrada = secciones.stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow();
        SeccionGaleria seccion = construidas.computeIfAbsent(id, k -> entrada.fabrica().get());
        VBox contenedor = new VBox(seccion.nodo());
        contenedor.setPadding(new Insets(Tokens.ESPACIO_XL, Tokens.ESPACIO_XXL, Tokens.ESPACIO_XXL, Tokens.ESPACIO_XXL));
        scroll.setContent(contenedor);
        scroll.setVvalue(0);
        seccionActual = id;
        for (var t : grupoIndice.getToggles()) {
            t.setSelected(id.equals(t.getUserData()));
        }
        Movimiento.entrar(seccion.nodo());
    }

    /** Id de la sección visible (para pruebas y capturas). */
    public String seccionActual() {
        return seccionActual;
    }

    private Node cabecera() {
        Label titulo = new Label("Galería de componentes");
        titulo.getStyleClass().add("texto-subtitulo");
        Label subtitulo = new Label("Domina ERP · sistema de diseño");
        subtitulo.getStyleClass().addAll("texto-muted", "texto-pequeno");
        VBox textos = new VBox(0, titulo, subtitulo);
        estadoSesion.getStyleClass().addAll("texto-pequeno", "texto-muted");

        Switch reducir = Switch.de("Reducir animaciones");
        reducir.valorProperty().bindBidirectional(Preferencias.get().reducirAnimacionesProperty());

        Boton tema = Boton.secundario("Modo oscuro", Iconos.LUNA).tamano(Tamano.SM);
        Runnable actualizarTexto = () -> {
            boolean oscuro = Tema.modo() == Tema.Modo.OSCURO;
            tema.setText(oscuro ? "Modo claro" : "Modo oscuro");
            tema.setGraphic(Iconos.crear(oscuro ? Iconos.SOL : Iconos.LUNA));
        };
        actualizarTexto.run();
        Tema.modoProperty().addListener((o, a, b) -> actualizarTexto.run());
        tema.alPulsar(() -> Movimiento.cruzarTema(escena(tema), Tema::alternar));

        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox barra = new HBox(Tokens.ESPACIO_LG, textos, espacio, estadoSesion, reducir, tema);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("dm-galeria__cabecera");
        return barra;
    }

    private static javafx.scene.Scene escena(Node nodo) {
        if (nodo.getScene() != null) {
            return nodo.getScene();
        }
        return RaizApp.actual().escena();
    }

    /** Sesión simulada en memoria: no consulta ni necesita usuarios en la BD. */
    private void iniciarSesionDeMuestra() {
        if (!sesionUsuario.haySesion()) {
            sesionUsuario.iniciar(new UsuarioSesionResponse(0L, "galeria", "Galería", "Demostración",
                    Roles.ADMINISTRADOR));
            log.info("Galería: sesión simulada en memoria");
        }
        estadoSesion.setText("Sesión simulada: " + sesionUsuario.getUsuario().nombres());
    }

    // ============================================================== helpers

    private static Tarjeta tarjeta(Node... hijos) {
        return new Tarjeta(hijos);
    }

    private static Label texto(String t, String... clases) {
        Label l = new Label(t);
        l.getStyleClass().addAll(clases);
        return l;
    }

    private static Region caja(double ancho, double alto, String estilo) {
        Region r = new Region();
        r.setMinSize(ancho, alto);
        r.setPrefSize(ancho, alto);
        r.setMaxSize(ancho, alto);
        r.setStyle(estilo);
        return r;
    }

    /** Una entrada en sus cuatro estados: normal, con valor, error y deshabilitada. */
    private <V, E extends Entrada<V>> void entrada(SeccionGaleria s, String nombre, Supplier<E> fabrica,
                                                   V valor, double ancho) {
        E normal = fabrica.get();
        E conValor = fabrica.get();
        conValor.setValor(valor);
        E error = fabrica.get();
        error.setValor(valor);
        error.setError(true);
        E deshabilitada = fabrica.get();
        deshabilitada.setValor(valor);
        deshabilitada.setDeshabilitada(true);
        s.fila(nombre,
                SeccionGaleria.conLeyenda("Normal", dimensionar(normal.nodo(), ancho)),
                SeccionGaleria.conLeyenda("Con valor", dimensionar(conValor.nodo(), ancho)),
                SeccionGaleria.conLeyenda("Error", dimensionar(error.nodo(), ancho)),
                SeccionGaleria.conLeyenda("Deshabilitado", dimensionar(deshabilitada.nodo(), ancho)));
    }

    private static Node dimensionar(Node nodo, double ancho) {
        if (ancho > 0 && nodo instanceof Region r) {
            r.setPrefWidth(ancho);
            r.setMinWidth(ancho);
        }
        return nodo;
    }

    // =============================================================== tokens

    private static final String[][] COLORES = {
            {"Fondos", "-dm-fondo", "-dm-superficie", "-dm-superficie-alta", "-dm-superficie-hundida", "-dm-esqueleto"},
            {"Bordes y texto", "-dm-borde", "-dm-borde-fuerte", "-dm-texto", "-dm-texto-secundario", "-dm-texto-muted"},
            {"Primario", "-dm-primario", "-dm-primario-hover", "-dm-primario-presionado", "-dm-primario-suave",
                    "-dm-primario-anillo", "-dm-texto-sobre-primario"},
            {"Estados", "-dm-exito", "-dm-exito-suave", "-dm-advertencia", "-dm-advertencia-suave", "-dm-peligro",
                    "-dm-peligro-suave", "-dm-peligro-hover", "-dm-info", "-dm-info-suave"},
            {"Sidebar", "-dm-sidebar", "-dm-sidebar-hover", "-dm-sidebar-activo", "-dm-sidebar-texto",
                    "-dm-sidebar-muted", "-dm-sidebar-borde"},
            {"Sombras y velo", "-dm-sombra", "-dm-sombra-fuerte", "-dm-velo"},
            {"Gráficos", "-dm-grafico-1", "-dm-grafico-2", "-dm-grafico-3", "-dm-grafico-4", "-dm-grafico-5",
                    "-dm-grafico-6"}
    };

    private SeccionGaleria seccionTokens() {
        SeccionGaleria s = SeccionGaleria.nueva("tokens", "Tokens",
                "Colores, tipografía, espacios, radios y sombras del sistema de diseño (doc 02). "
                        + "Cambia a modo oscuro para ver cómo se redefine cada token.");
        s.subtitulo("Colores");
        for (String[] grupo : COLORES) {
            FlowPane muestras = new FlowPane(Tokens.ESPACIO_MD, Tokens.ESPACIO_MD);
            for (int i = 1; i < grupo.length; i++) {
                Region color = caja(112, 44, "-fx-background-color: " + grupo[i] + ";");
                color.getStyleClass().add("dm-galeria__muestra");
                Label nombre = texto(grupo[i], "texto-pequeno", "texto-secundario");
                VBox m = new VBox(4, color, nombre);
                muestras.getChildren().add(m);
            }
            s.bloque(grupo[0], muestras);
        }

        s.subtitulo("Escala tipográfica");
        s.fila(".texto-display · 2.25em Bold", texto("Café de especialidad 1,284.50", "texto-display"));
        s.fila(".texto-titulo · 1.5em SemiBold", texto("Título de página", "texto-titulo"));
        s.fila(".texto-subtitulo · 1.15em", texto("Título de tarjeta o sección", "texto-subtitulo"));
        s.fila(".texto-cuerpo · 1em", texto("Texto normal del cuerpo de la aplicación.", "texto-cuerpo"));
        s.fila(".texto-etiqueta · 0.875em", texto("Etiqueta de campo", "texto-etiqueta"));
        s.fila(".texto-pequeno · 0.8em", texto("Ayudas, metadatos y badges", "texto-pequeno", "texto-muted"));

        s.subtitulo("Espacios");
        String[] nombres = {"XS", "SM", "MD", "LG", "XL", "XXL"};
        double[] valores = {Tokens.ESPACIO_XS, Tokens.ESPACIO_SM, Tokens.ESPACIO_MD, Tokens.ESPACIO_LG,
                Tokens.ESPACIO_XL, Tokens.ESPACIO_XXL};
        for (int i = 0; i < nombres.length; i++) {
            Region barra = caja(valores[i] * 4, 14, "-fx-background-color: -dm-primario; -fx-background-radius: 4px;");
            s.fila(nombres[i] + " · " + (int) valores[i] + " px", barra);
        }

        s.subtitulo("Radios");
        String[] radios = {"6", "10", "14", "999"};
        String[] radioNombres = {"radio-sm · 6 px", "radio-md · 10 px", "radio-lg · 14 px", "radio-completo · 999 px"};
        FlowPane filaRadios = new FlowPane(Tokens.ESPACIO_LG, Tokens.ESPACIO_MD);
        for (int i = 0; i < radios.length; i++) {
            Region r = caja(72, 72, "-fx-background-color: -dm-primario-suave; -fx-border-color: -dm-primario;"
                    + " -fx-background-radius: " + radios[i] + "px; -fx-border-radius: " + radios[i] + "px;");
            filaRadios.getChildren().add(new VBox(6, r, texto(radioNombres[i], "texto-pequeno", "texto-secundario")));
        }
        s.bloque("Radios", filaRadios);

        s.subtitulo("Sombras");
        FlowPane filaSombras = new FlowPane(Tokens.ESPACIO_XL, Tokens.ESPACIO_MD);
        filaSombras.setPadding(new Insets(Tokens.ESPACIO_SM));
        for (int i = 1; i <= 3; i++) {
            Region r = caja(120, 72, "-fx-background-color: -dm-superficie; -fx-background-radius: 14px;");
            r.getStyleClass().add("sombra-" + i);
            filaSombras.getChildren().add(new VBox(10, r, texto("sombra-" + i, "texto-pequeno", "texto-secundario")));
        }
        s.bloque("Sombras", filaSombras);
        return s;
    }

    // ========================================================== animaciones

    private SeccionGaleria seccionAnimaciones() {
        SeccionGaleria s = SeccionGaleria.nueva("animaciones", "Animaciones",
                "Un botón por método de Movimiento (doc 03). Activa «Reducir animaciones» arriba: "
                        + "todo debe cambiar al instante.");
        Label demo = texto("Elemento de prueba", "texto-subtitulo");
        Tarjeta objetivo = tarjeta(demo, texto("Lo que se anima aquí", "texto-muted"));
        objetivo.getStyleClass().add("dm-galeria__demo");
        objetivo.setMaxWidth(320);
        s.bloque("Objetivo", objetivo);

        Label numero = texto("S/ 0.00", "texto-display");
        Region barra = new Region();
        barra.getStyleClass().add("dm-galeria__barra");
        barra.setPrefSize(120, 12);
        barra.setMinSize(120, 12);
        barra.setMaxHeight(12);
        boolean[] ancha = {false};

        s.fila("entrar", Boton.secundario("Movimiento.entrar", Iconos.CHEVRON_ARRIBA)
                .alPulsar(() -> Movimiento.entrar(objetivo)));
        s.fila("salir", Boton.secundario("Movimiento.salir", Iconos.CHEVRON_ABAJO)
                .alPulsar(() -> Movimiento.salir(objetivo, () -> Movimiento.entrar(objetivo))));
        s.fila("sacudir", Boton.secundario("Movimiento.sacudir", Iconos.ALERTA)
                .alPulsar(() -> Movimiento.sacudir(objetivo)));
        s.fila("resaltar", Boton.secundario("Movimiento.resaltar", Iconos.EDITAR)
                .alPulsar(() -> Movimiento.resaltar(objetivo)));
        s.fila("pulso", Boton.secundario("Movimiento.pulso", Iconos.POS)
                .alPulsar(() -> Movimiento.pulso(objetivo)));
        s.fila("contar", Boton.secundario("Movimiento.contar", Iconos.CAJA)
                .alPulsar(() -> Movimiento.contar(numero, BigDecimal.ZERO, new BigDecimal("12345.67"), Formato::moneda)),
                numero);
        s.fila("anchura", Boton.secundario("Movimiento.anchura", Iconos.COLAPSAR).alPulsar(() -> {
            ancha[0] = !ancha[0];
            Movimiento.anchura(barra, ancha[0] ? 420 : 120);
        }), barra);
        s.fila("cruzarTema", Boton.secundario("Movimiento.cruzarTema", Iconos.LUNA)
                .alPulsar(() -> Movimiento.cruzarTema(escena(objetivo), Tema::alternar)));
        s.fila("detener", Boton.fantasma("Movimiento.detener", Iconos.CERRAR).alPulsar(() -> {
            Movimiento.detener(objetivo);
            Movimiento.detener(numero);
            objetivo.setOpacity(1);
            objetivo.setTranslateY(0);
        }));

        Boton procesar = Boton.primario("Guardar", Iconos.GUARDAR);
        procesar.alPulsar(() -> {
            procesar.cargando(true);
            Tareas.ejecutar(() -> {
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                return null;
            }, r -> procesar.cargando(false));
        });
        s.fila("Botón procesando", procesar);
        return s;
    }

    // ============================================================== básicos

    private SeccionGaleria seccionBasicos() {
        SeccionGaleria s = SeccionGaleria.nueva("basicos", "Básicos",
                "Botones, badges, avatares, chips, switch, enlace y check (doc 05 · 1.4).");
        s.subtitulo("Botones");
        String[] variantes = {"Primario", "Secundario", "Fantasma", "Peligro", "Éxito"};
        for (String v : variantes) {
            s.fila(v,
                    SeccionGaleria.conLeyenda("Normal", boton(v, "Guardar", null, false, false)),
                    SeccionGaleria.conLeyenda("Con ícono", boton(v, "Guardar", Iconos.GUARDAR, false, false)),
                    SeccionGaleria.conLeyenda("Deshabilitado", boton(v, "Guardar", null, true, false)),
                    SeccionGaleria.conLeyenda("Cargando", boton(v, "Guardar", Iconos.GUARDAR, false, true)));
        }
        s.fila("Tamaños",
                Boton.primario("Pequeño", Iconos.MAS).tamano(Tamano.SM),
                Boton.primario("Mediano", Iconos.MAS).tamano(Tamano.MD),
                Boton.primario("Grande", Iconos.MAS).tamano(Tamano.LG),
                Boton.secundario("Pequeño").tamano(Tamano.SM),
                Boton.secundario("Mediano"),
                Boton.secundario("Grande").tamano(Tamano.LG));
        s.fila("Ícono circular",
                Boton.icono(Iconos.EDITAR, "Editar").tamano(Tamano.SM),
                Boton.icono(Iconos.EDITAR, "Editar"),
                Boton.icono(Iconos.ELIMINAR, "Eliminar").tamano(Tamano.LG),
                Boton.icono(Iconos.MAS_OPCIONES, "Más opciones"),
                Boton.icono(Iconos.REFRESCAR, "Actualizar").deshabilitado(true));
        s.fila("Ancho completo", Boton.primario("Iniciar sesión", Iconos.SALIR).anchoCompleto());

        s.subtitulo("Badges");
        List<Node> badges = new ArrayList<>();
        for (Tono t : Tono.values()) {
            badges.add(Badge.de(t.name().substring(0, 1) + t.name().substring(1).toLowerCase(), t));
        }
        s.fila("Por tono", badges.toArray(Node[]::new));
        s.fila("Con ícono",
                Badge.de("Activo", Tono.EXITO, Iconos.EXITO),
                Badge.de("Bajo stock", Tono.ADVERTENCIA, Iconos.ALERTA),
                Badge.de("Anulado", Tono.PELIGRO, Iconos.ERROR),
                Badge.de("Info", Tono.INFO, Iconos.INFO),
                Badge.de("Preparado", Tono.PRIMARIO, Iconos.PRODUCTO));
        List<Node> estados = new ArrayList<>();
        estados.add(EstadoBadge.de(Estado.ACTIVO));
        estados.add(EstadoBadge.de(Estado.INACTIVO));
        estados.add(EstadoBadge.de(TipoProducto.PREPARADO));
        estados.add(EstadoBadge.de(TipoProducto.REVENTA));
        s.fila("EstadoBadge", estados.toArray(Node[]::new));
        List<Node> movimientos = new ArrayList<>();
        for (TipoMovimiento t : TipoMovimiento.values()) {
            movimientos.add(EstadoBadge.de(t));
        }
        for (TipoMedioPago t : TipoMedioPago.values()) {
            movimientos.add(EstadoBadge.de(t));
        }
        s.fila("Movimientos y pagos", movimientos.toArray(Node[]::new));

        s.subtitulo("Avatares");
        s.fila("Tamaños",
                Avatar.de("Ana María", "Pérez Soto").tamano(Tamano.SM),
                Avatar.de("Ana María", "Pérez Soto").tamano(Tamano.MD),
                Avatar.de("Ana María", "Pérez Soto").tamano(Tamano.LG));
        String[][] nombres = {{"Carlos", "Quispe"}, {"Lucía", "Mendoza"}, {"Jorge", "Huamán"}, {"Rosa", "Flores"},
                {"Mateo", "Vargas"}, {"Sofía", "Ríos"}, {"Diego", "Castro"}, {"Valeria", "Núñez"}};
        List<Node> avatares = new ArrayList<>();
        for (String[] n : nombres) {
            avatares.add(Avatar.de(n[0], n[1]).tamano(Tamano.LG));
        }
        s.fila("Combinaciones de color", avatares.toArray(Node[]::new));

        s.subtitulo("Chips, switch, enlace y check");
        s.fila("Chip",
                SeccionGaleria.conLeyenda("Normal", Chip.de("Estado: Activo")),
                SeccionGaleria.conLeyenda("Con cerrar", Chip.de("«café»").alCerrar(() -> Toasts.info("Chip cerrado"))),
                SeccionGaleria.conLeyenda("Activo", Chip.de("Solo bajo stock").activo(true)
                        .alCerrar(() -> Toasts.info("Chip cerrado"))));
        Switch apagado = Switch.de("Apagado");
        Switch encendido = Switch.de("Encendido").valor(true);
        Switch deshabilitado = Switch.de("Deshabilitado");
        deshabilitado.setDisable(true);
        s.fila("Switch", apagado, encendido, deshabilitado);
        javafx.scene.control.Hyperlink enlace = new javafx.scene.control.Hyperlink("Limpiar filtros");
        enlace.getStyleClass().add("dm-enlace");
        javafx.scene.control.Hyperlink enlaceOff = new javafx.scene.control.Hyperlink("Deshabilitado");
        enlaceOff.getStyleClass().add("dm-enlace");
        enlaceOff.setDisable(true);
        s.fila("Enlace", enlace, enlaceOff);
        CheckBox c1 = new CheckBox("Sin marcar");
        CheckBox c2 = new CheckBox("Marcado");
        CheckBox c3 = new CheckBox("Deshabilitado");
        c1.getStyleClass().add("dm-check");
        c2.getStyleClass().add("dm-check");
        c3.getStyleClass().add("dm-check");
        c2.setSelected(true);
        c3.setDisable(true);
        s.fila("Check", c1, c2, c3);
        return s;
    }

    private static Boton boton(String variante, String texto, org.kordamp.ikonli.Ikon icono,
                               boolean deshabilitado, boolean cargando) {
        Boton b = switch (variante) {
            case "Primario" -> icono == null ? Boton.primario(texto) : Boton.primario(texto, icono);
            case "Secundario" -> icono == null ? Boton.secundario(texto) : Boton.secundario(texto, icono);
            case "Fantasma" -> icono == null ? Boton.fantasma(texto) : Boton.fantasma(texto, icono);
            case "Peligro" -> icono == null ? Boton.peligro(texto) : Boton.peligro(texto, icono);
            default -> icono == null ? Boton.exito(texto) : Boton.exito(texto, icono);
        };
        b.setDisable(deshabilitado);
        if (cargando) {
            b.cargando(true);
        }
        return b;
    }

    // ============================================================= entradas

    private static final List<com.domina.erp.terceros.dto.ClienteResumenResponse> CLIENTES_DEMO = List.of(
            new com.domina.erp.terceros.dto.ClienteResumenResponse(1L, com.domina.erp.terceros.entity.TipoCliente.PERSONA,
                    "Ana Torres Quispe", com.domina.erp.terceros.entity.TipoDocumento.DNI, "40123456"),
            new com.domina.erp.terceros.dto.ClienteResumenResponse(2L, com.domina.erp.terceros.entity.TipoCliente.EMPRESA,
                    "Panadería San José S.A.C.", com.domina.erp.terceros.entity.TipoDocumento.RUC, "20512345678"),
            new com.domina.erp.terceros.dto.ClienteResumenResponse(3L, com.domina.erp.terceros.entity.TipoCliente.PERSONA,
                    "Luis Anaya Ruiz", null, null));
    private static final List<com.domina.erp.terceros.dto.ProveedorResumenResponse> PROVEEDORES_DEMO = List.of(
            new com.domina.erp.terceros.dto.ProveedorResumenResponse(1L, "Lácteos del Valle E.I.R.L.",
                    com.domina.erp.terceros.entity.TipoDocumento.RUC, "20498765432"),
            new com.domina.erp.terceros.dto.ProveedorResumenResponse(2L, "Distribuidora Andina",
                    com.domina.erp.terceros.entity.TipoDocumento.RUC, "20111222333"));
    private static final List<String> INSUMOS = List.of("Café en grano", "Leche entera", "Azúcar blanca",
            "Chocolate en polvo", "Canela", "Vasos de 8 oz", "Tapas", "Jarabe de vainilla", "Crema de leche",
            "Té verde");

    private SeccionGaleria seccionEntradas() {
        SeccionGaleria s = SeccionGaleria.nueva("entradas", "Entradas",
                "Todas las entradas con sus estados: normal, con valor, error y deshabilitado. "
                        + "Todas deben medir lo mismo de alto (40 px). Prueba el foco con Tab.");
        entrada(s, "CampoTexto", () -> new CampoTexto().placeholder("Nombre del producto"), "Café americano", 220);
        entrada(s, "CampoTexto (máx.)", () -> new CampoTexto().maxCaracteres(40, true).placeholder("Con contador"),
                "Texto con contador", 220);
        entrada(s, "CampoPassword", () -> new CampoPassword().placeholder("Contraseña"), "secreto123", 220);
        entrada(s, "CampoNumero", () -> new CampoNumero().placeholder("0"), new BigDecimal("1250.5"), 220);
        entrada(s, "CampoMoneda", CampoMoneda::new, new BigDecimal("18.50"), 220);
        entrada(s, "CampoCantidad", () -> new CampoCantidad().unidad("g"), new BigDecimal("250"), 220);
        entrada(s, "CampoFecha", CampoFecha::new, LocalDate.now(), 220);
        entrada(s, "CampoBusqueda", () -> new CampoBusqueda("Buscar..."), "café", 220);
        CampoBusqueda buscando = new CampoBusqueda("Buscar...");
        buscando.establecer("lech");
        buscando.buscandoProperty().set(true);
        s.fila("CampoBusqueda (buscando)", SeccionGaleria.conLeyenda("Spinner", dimensionar(buscando.nodo(), 220)));
        entrada(s, "CampoArea", () -> new CampoArea().placeholder("Descripción"),
                "Notas del producto:\nse sirve caliente, con espuma.", 220);
        entrada(s, "ComboBuscable", () -> new ComboBuscable<String>().items(INSUMOS)
                .placeholder("Elegir insumo").subtexto(t -> t.length() + " car."), "Leche entera", 220);
        ComboBuscable<String> remoto = new ComboBuscable<String>().placeholder("Búsqueda remota (250 ms)")
                .buscarCon(q -> INSUMOS.stream().filter(t -> t.toLowerCase().contains(q.toLowerCase())).toList());
        s.fila("ComboBuscable (remoto)", SeccionGaleria.conLeyenda("Escribe «le»", dimensionar(remoto.nodo(), 260)));
        ComboBuscable<com.domina.erp.terceros.dto.ClienteResumenResponse> comboClientes =
                com.domina.erp.ui.modulos.terceros.ComboClientes.con(q -> CLIENTES_DEMO.stream()
                        .filter(c -> c.nombreMostrado().toLowerCase().contains(q.toLowerCase())
                                || q.isBlank() || (c.numeroDocumento() != null && c.numeroDocumento().contains(q)))
                        .toList());
        s.fila("ComboClientes", SeccionGaleria.conLeyenda("Escribe «ana» o «1234»", dimensionar(comboClientes.nodo(), 300)));
        ComboBuscable<com.domina.erp.terceros.dto.ProveedorResumenResponse> comboProveedores =
                com.domina.erp.ui.modulos.terceros.ComboProveedores.con(q -> PROVEEDORES_DEMO.stream()
                        .filter(p -> p.nombreRazonSocial().toLowerCase().contains(q.toLowerCase()) || q.isBlank())
                        .toList());
        s.fila("ComboProveedores", SeccionGaleria.conLeyenda("Escribe «lác»", dimensionar(comboProveedores.nodo(), 300)));
        entrada(s, "ComboEnum", () -> ComboEnum.de(TipoProducto.class), TipoProducto.PREPARADO, 220);
        entrada(s, "ComboEnum (todos)", () -> ComboEnum.de(Estado.class).opcionTodos("Todos"), Estado.ACTIVO, 220);
        entrada(s, "SegmentedControl", () -> SegmentedControl.de(Estado.class), Estado.INACTIVO, 0);
        entrada(s, "RangoFechas", () -> new RangoFechas(RangoFechas.Atajo.ULTIMOS_7_DIAS),
                RangoFechas.Rango.de(RangoFechas.Atajo.ESTE_MES, LocalDate.now()), 0);
        return s;
    }

    // ============================================================ formulario

    private SeccionGaleria seccionFormulario() {
        SeccionGaleria s = SeccionGaleria.nueva("formulario", "Formulario",
                "Formulario de 2 columnas con todos los tipos de campo. «Validar» muestra errores locales; "
                        + "«Simular error del backend» reparte un ValidacionException entre los campos y la alerta.");

        CampoFormulario<String> nombre = CampoFormulario.texto("nombre", "Nombre").obligatorio()
                .ayuda("Debe ser único en el catálogo").max(60).placeholder("Ej. Café americano");
        CampoFormulario<String> clave = CampoFormulario.password("clave", "Contraseña").obligatorio()
                .validar(v -> v.length() < 6 ? "Mínimo 6 caracteres" : null);
        CampoFormulario<BigDecimal> precio = CampoFormulario.moneda("precio", "Precio de venta").obligatorio()
                .validar(v -> v.signum() <= 0 ? "Debe ser mayor que cero" : null);
        CampoFormulario<BigDecimal> cantidad = CampoFormulario.cantidad("cantidad", "Cantidad en receta");
        ((CampoCantidad) cantidad.entrada()).setUnidad("g");
        CampoFormulario<BigDecimal> numero = CampoFormulario.numero("stock", "Stock mínimo")
                .ayuda("Se avisa al llegar a este valor");
        CampoFormulario<LocalDate> fecha = CampoFormulario.fecha("fecha", "Fecha de vencimiento");
        ComboBuscable<String> insumos = new ComboBuscable<String>().items(INSUMOS).placeholder("Elegir insumo");
        CampoFormulario<String> insumo = CampoFormulario.combo("insumo", "Insumo principal", insumos).obligatorio();
        CampoFormulario<Estado> estado = CampoFormulario.enumeracion("estado", "Estado", Estado.class);
        estado.setValor(Estado.ACTIVO);
        CampoFormulario<TipoProducto> tipo = CampoFormulario.segmentado("tipo", "Tipo de producto", TipoProducto.class);
        CampoFormulario<String> descripcion = CampoFormulario.area("descripcion", "Descripción")
                .placeholder("Notas internas").max(200);

        Formulario formulario = Formulario.nuevo().columnas(2)
                .agregar(nombre, clave, precio, cantidad, numero, fecha, insumo, estado, tipo, descripcion);

        Boton validar = Boton.primario("Validar", Iconos.CHECK).alPulsar(() -> {
            if (formulario.validar()) {
                Toasts.exito("Formulario válido");
            }
        });
        Boton simular = Boton.secundario("Simular error del backend", Iconos.ALERTA).alPulsar(() ->
                formulario.mostrarErrores(new ValidacionException(List.of(
                        new DetalleError("nombre", "Ya existe una categoría con ese nombre"),
                        new DetalleError(null, "Error general de ejemplo")))));
        Boton limpiar = Boton.fantasma("Limpiar", Iconos.CERRAR).alPulsar(formulario::limpiar);
        HBox acciones = new HBox(Tokens.ESPACIO_SM, validar, simular, limpiar);
        acciones.setAlignment(Pos.CENTER_LEFT);

        Tarjeta tarjeta = tarjeta(formulario.nodo(), acciones);
        tarjeta.setSpacing(Tokens.ESPACIO_XL);
        s.agregar(tarjeta);
        return s;
    }

    // ============================================================== filtros

    private SeccionGaleria seccionFiltros() {
        SeccionGaleria s = SeccionGaleria.nueva("filtros", "Filtros y encabezado",
                "EncabezadoPagina, BarraFiltros con chips y contador, Paginador y Alertas.");

        EncabezadoPagina encabezado = new EncabezadoPagina("Productos");
        encabezado.setSubtitulo("134 productos registrados");
        encabezado.acciones()
                .agregarNodo(Boton.secundario("Exportar", Iconos.EXPORTAR))
                .agregarNodo(Boton.primario("Nuevo producto", Iconos.MAS));
        s.bloque("EncabezadoPagina", tarjeta(encabezado));

        BarraFiltros barra = BarraFiltros.nueva()
                .busqueda("Buscar por nombre o código…")
                .combo("estado", "Estado", ComboEnum.de(Estado.class).opcionTodos("Todos"))
                .combo("tipo", "Tipo", ComboEnum.de(TipoProducto.class).opcionTodos("Todos"))
                .check("bajo", "Solo bajo stock")
                .rango("fechas", new RangoFechas(null))
                .combo("pago", "Medio de pago", ComboEnum.de(TipoMedioPago.class).opcionTodos("Todos"));
        barra.setContador("134 resultados");
        barra.alCambiar(f -> barra.setContador((f.texto().isEmpty() ? 134 : 12) + " resultados"));
        barra.aplicar("busqueda", "café");
        barra.aplicar("estado", Estado.ACTIVO);
        barra.aplicar("bajo", Boolean.TRUE);
        s.bloque("BarraFiltros", tarjeta(barra.nodo()));

        Paginador paginador = new Paginador();
        paginador.setTotal(134);
        s.bloque("Paginador", tarjeta(paginador));

        s.subtitulo("Alertas");
        for (Tono t : Tono.values()) {
            Alerta a = Alerta.de(t);
            a.mostrar(switch (t) {
                case NEUTRO -> "Mensaje neutro para contexto general.";
                case PRIMARIO -> "Mensaje destacado con el color de la marca.";
                case EXITO -> "La categoría se guardó correctamente.";
                case ADVERTENCIA -> "Quedan pocos insumos por debajo del stock mínimo.";
                case PELIGRO -> "Ya existe una categoría con ese nombre.";
                case INFO -> "Los precios se actualizan al cerrar la caja.";
            });
            s.bloque(t.name().substring(0, 1) + t.name().substring(1).toLowerCase(), a);
        }
        return s;
    }

    // ============================================================= tarjetas

    private SeccionGaleria seccionTarjetas() {
        SeccionGaleria s = SeccionGaleria.nueva("tarjetas", "Tarjetas, KPI y stock",
                "Tarjeta (normal, interactiva, seleccionada), TarjetaKpi por tono y BarraStock en todos sus niveles.");

        Tarjeta normal = tarjeta(texto("Tarjeta normal", "texto-subtitulo"), texto("Contenido en reposo.", "texto-muted"));
        normal.setPrefWidth(220);
        Tarjeta interactiva = tarjeta(texto("Interactiva", "texto-subtitulo"),
                texto("Pasa el mouse o pulsa Enter.", "texto-muted"));
        interactiva.interactiva(() -> Toasts.info("Tarjeta pulsada"));
        interactiva.setPrefWidth(220);
        Tarjeta seleccionable = tarjeta(texto("Seleccionable", "texto-subtitulo"),
                texto("Haz clic para alternar.", "texto-muted"));
        boolean[] marcada = {true};
        seleccionable.seleccionada(true);
        seleccionable.interactiva(() -> {
            marcada[0] = !marcada[0];
            seleccionable.seleccionada(marcada[0]);
        });
        seleccionable.setPrefWidth(220);
        Tarjeta sinPadding = tarjeta(texto("  Sin padding", "texto-subtitulo")).sinPadding();
        sinPadding.setPrefWidth(220);
        sinPadding.setPrefHeight(60);
        sinPadding.setAlignment(Pos.CENTER_LEFT);
        s.fila("Tarjeta", normal, interactiva, seleccionable, sinPadding);

        TarjetaKpi ventas = new TarjetaKpi("Ventas de hoy", Iconos.CAJA, Tono.PRIMARIO);
        ventas.setValor(new BigDecimal("1284.50"), Formato::moneda);
        ventas.setAyuda("+12 % que ayer");
        TarjetaKpi activos = new TarjetaKpi("Productos activos", Iconos.PRODUCTO, Tono.EXITO);
        activos.setValor(48);
        TarjetaKpi bajo = new TarjetaKpi("Bajo stock", Iconos.ALERTA, Tono.ADVERTENCIA);
        bajo.setValor(7);
        bajo.setAyuda("Pulsa para filtrar");
        boolean[] activa = {false};
        bajo.alPulsar(() -> {
            activa[0] = !activa[0];
            bajo.setActiva(activa[0]);
        });
        TarjetaKpi sin = new TarjetaKpi("Sin stock", Iconos.MERMA, Tono.PELIGRO);
        sin.setValor(2);
        TarjetaKpi pend = new TarjetaKpi("Compras pendientes", Iconos.COMPRA, Tono.INFO);
        pend.setValor(5);
        TarjetaKpi clientes = new TarjetaKpi("Clientes", Iconos.CLIENTE, Tono.NEUTRO);
        clientes.setValor(231);
        for (TarjetaKpi k : List.of(ventas, activos, bajo, sin, pend, clientes)) {
            k.setPrefWidth(290);
        }
        s.fila("TarjetaKpi (tonos)", ventas, activos, bajo, sin, pend, clientes);

        Object[][] niveles = {
                {"OK", "80", "20", true}, {"CERCA", "28", "20", true}, {"BAJO", "15", "20", true},
                {"SIN_STOCK", "0", "20", true}, {"INACTIVO", "50", "20", false}};
        VBox barras = new VBox(Tokens.ESPACIO_MD);
        for (Object[] n : niveles) {
            BarraStock b = new BarraStock();
            b.mostrar(new BigDecimal((String) n[1]), new BigDecimal((String) n[2]), "kg", (Boolean) n[3]);
            HBox fila = new HBox(Tokens.ESPACIO_LG, texto((String) n[0], "texto-pequeno", "texto-muted"), b);
            ((Label) fila.getChildren().get(0)).setMinWidth(90);
            fila.setAlignment(Pos.CENTER_LEFT);
            barras.getChildren().add(fila);
        }
        s.bloque("BarraStock", tarjeta(barras));

        Seccion seccion = new Seccion("Datos generales", "Agrupa campos relacionados dentro de una pantalla.",
                texto("Contenido de la sección.", "texto-cuerpo"));
        s.bloque("Seccion", tarjeta(seccion));
        return s;
    }

    // ============================================================= pestañas

    private SeccionGaleria seccionPestanas() {
        SeccionGaleria s = SeccionGaleria.nueva("pestanas", "Pestañas",
                "Pestanas con subrayado -dm-primario. Cambia de pestaña para ver la entrada animada.");
        Pestanas pestanas = new Pestanas();
        pestanas.agregar("General", contenidoPestana("Datos generales del producto."));
        pestanas.agregar("Receta", contenidoPestana("Ingredientes y cantidades por porción."));
        pestanas.agregar("Variantes", contenidoPestana("Tamaños y precios."));
        pestanas.agregar("Historial", contenidoPestana("Cambios recientes."));
        pestanas.setPrefHeight(220);
        s.bloque("Pestanas", pestanas);
        return s;
    }

    private static Node contenidoPestana(String t) {
        VBox c = new VBox(Tokens.ESPACIO_SM, texto(t, "texto-subtitulo"),
                texto("Contenido de ejemplo de la pestaña.", "texto-muted"));
        c.setPadding(new Insets(Tokens.ESPACIO_LG, 0, 0, 0));
        return c;
    }

    // ============================================================== estados

    private SeccionGaleria seccionEstados() {
        SeccionGaleria s = SeccionGaleria.nueva("estados", "Estados de pantalla",
                "Vacío, sin resultados, error y esqueletos de carga (se animan en bucle).");
        s.bloque("Vacío", tarjeta(EstadoVacio.sinDatos("Aún no hay categorías",
                "Crea la primera categoría para organizar tus productos.",
                Boton.primario("Nueva categoría", Iconos.MAS).alPulsar(() -> Toasts.info("Nueva categoría")))));
        s.bloque("Sin resultados", tarjeta(EstadoVacio.sinResultados("café",
                () -> Toasts.info("Filtros limpiados"))));
        s.bloque("Error", tarjeta(new EstadoError("No se pudo conectar con la base de datos.",
                () -> Toasts.info("Reintentando…"))));
        s.bloque("Esqueleto · tabla", tarjeta(Esqueleto.tabla(5, 4)));
        s.bloque("Esqueleto · tarjetas", Esqueleto.tarjetas(3));
        s.bloque("Esqueleto · líneas", tarjeta(Esqueleto.lineas(4)));
        return s;
    }

    // ============================================================= overlays

    private final AtomicBoolean primeraVezGuardar = new AtomicBoolean(true);

    private void abrirModal() {
        Modal m = Modal.nuevo("Detalle del producto").subtitulo("Café americano · Preparado");
        m.contenido(new VBox(Tokens.ESPACIO_MD,
                texto("Un modal muestra información o un formulario corto sobre el contenido.", "texto-cuerpo"),
                new HBox(Tokens.ESPACIO_SM, EstadoBadge.de(Estado.ACTIVO), EstadoBadge.de(TipoProducto.PREPARADO))));
        m.pie(Boton.fantasma("Cerrar").alPulsar(m::cerrar), Boton.primario("Entendido").alPulsar(m::cerrar));
        m.abrir();
    }

    private void abrirDrawer() {
        Drawer d = Drawer.nuevo("Filtros avanzados").subtitulo("Panel lateral desde la derecha");
        VBox cuerpo = new VBox(Tokens.ESPACIO_LG);
        cuerpo.getChildren().addAll(
                CampoFormulario.enumeracion("estado", "Estado", Estado.class).nodo(),
                CampoFormulario.fecha("desde", "Desde").nodo(),
                CampoFormulario.fecha("hasta", "Hasta").nodo());
        d.contenido(cuerpo);
        d.pie(Boton.fantasma("Cancelar").alPulsar(d::cerrar), Boton.primario("Aplicar").alPulsar(d::cerrar));
        d.abrir();
    }

    private void abrirModalFormulario() {
        ModalFormulario.<String, String>nuevo("Nueva categoría")
                .subtitulo("La primera vez simula un error del backend")
                .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().max(60),
                        CampoFormulario.area("descripcion", "Descripción"))
                .construir(v -> v.texto("nombre"))
                .guardar(nombre -> {
                    try {
                        Thread.sleep(700);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                    if (primeraVezGuardar.getAndSet(false)) {
                        throw new ValidacionException(List.of(
                                new DetalleError("nombre", "Ya existe una categoría con ese nombre")));
                    }
                    return nombre;
                })
                .alGuardar(n -> Toasts.exito("Categoría «" + n + "» guardada"))
                .abrir();
    }

    private void abrirModalFormularioEnDrawer() {
        ModalFormulario.<String, String>nuevo("Editar insumo")
                .enDrawer()
                .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio(),
                        CampoFormulario.cantidad("minimo", "Stock mínimo"))
                .construir(v -> v.texto("nombre"))
                .guardar(n -> n)
                .alGuardar(n -> Toasts.exito("Insumo guardado"))
                .abrir();
    }

    private void confirmarNormal() {
        Confirmacion.preguntar("Cambiar estado",
                "El producto quedará inactivo y no aparecerá en el punto de venta.", "Desactivar",
                TipoAccion.NORMAL, () -> Toasts.exito("Producto desactivado"));
    }

    private void confirmarPeligro() {
        Confirmacion.preguntar("Eliminar categoría", "Esta acción no se puede deshacer.", "Eliminar",
                TipoAccion.PELIGRO, () -> Toasts.error("Categoría eliminada"));
    }

    private void lanzarToasts() {
        Toasts.exito("Categoría guardada correctamente");
        Toasts.error("No se pudo guardar el registro");
        Toasts.info("Los precios se actualizan al cerrar la caja");
        Toasts.advertencia("Stock por debajo del mínimo");
    }

    /** Popup (ventana aparte) que se abre desde una sección: combo, calendario, popover, menú... */
    record EscenaPopup(String seccion, String nombre, Runnable abrir) {
    }

    /** Popups que se pueden abrir por código (para capturas de pantalla). */
    List<EscenaPopup> escenasDePopups() {
        List<EscenaPopup> l = new ArrayList<>();
        l.add(new EscenaPopup("entradas", "popup-combo-buscable", () -> {
            Node combo = scroll.getContent().lookupAll(".dm-combo-buscable").stream().findFirst().orElse(null);
            if (combo instanceof javafx.scene.control.TextField campo && campo.getOnMouseClicked() != null) {
                campo.requestFocus();
                campo.getOnMouseClicked().handle(null);
            }
        }));
        l.add(new EscenaPopup("entradas", "popup-combo-enum", () -> {
            Node combo = scroll.getContent().lookupAll(".dm-combo-enum").stream().findFirst().orElse(null);
            if (combo instanceof javafx.scene.control.ComboBox<?> c) {
                c.show();
            }
        }));
        l.add(new EscenaPopup("entradas", "popup-fecha", () -> {
            Node f = scroll.getContent().lookupAll(".dm-campo--fecha").stream().findFirst().orElse(null);
            if (f instanceof javafx.scene.control.DatePicker d) {
                d.show();
            }
        }));
        l.add(new EscenaPopup("entradas", "popup-rango", () -> {
            Node r = scroll.getContent().lookupAll(".dm-rango-fechas").stream().findFirst().orElse(null);
            if (r instanceof javafx.scene.control.Button b) {
                b.fire();
            }
        }));
        l.add(new EscenaPopup("overlays", "popup-menu-acciones", () -> botonPorTexto("Acciones de fila")));
        l.add(new EscenaPopup("overlays", "popup-popover", () -> botonPorTexto("Abrir popover")));
        l.add(new EscenaPopup("filtros", "popup-mas-filtros", () -> botonPorTexto("Más filtros")));
        return l;
    }

    private void botonPorTexto(String texto) {
        scroll.getContent().lookupAll(".button").stream()
                .filter(n -> n instanceof javafx.scene.control.Button b
                        && (texto.equals(b.getText()) || texto.equals(b.getAccessibleText())))
                .findFirst().ifPresent(n -> ((javafx.scene.control.Button) n).fire());
    }

    /** Overlays que se pueden abrir sin interacción (para capturas de pantalla). */
    Map<String, Runnable> escenasDeOverlays() {
        Map<String, Runnable> m = new java.util.LinkedHashMap<>();
        m.put("overlay-modal", this::abrirModal);
        m.put("overlay-drawer", this::abrirDrawer);
        m.put("overlay-formulario", this::abrirModalFormulario);
        m.put("overlay-confirmacion", this::confirmarNormal);
        m.put("overlay-peligro", this::confirmarPeligro);
        m.put("overlay-visor-imagen", SeccionDocumentos::abrirBoleta);
        m.put("overlay-visor-pdf", SeccionDocumentos::abrirFactura);
        m.putAll(SeccionPos.escenas());
        m.putAll(SeccionTicket.escenas());
        m.put("overlay-toasts", () -> {
            lanzarToasts();
            Toasts.exito("Categoría desactivada").accion("Deshacer", () -> { });
        });
        return m;
    }

    private SeccionGaleria seccionOverlays() {
        SeccionGaleria s = SeccionGaleria.nueva("overlays", "Overlays",
                "Modal, Drawer, ModalFormulario, Confirmación, Toasts, menú de acciones y Popover. "
                        + "Esc cierra; el velo oscurece y desenfoca el fondo.");

        s.fila("Modal", Boton.secundario("Abrir modal", Iconos.EXPORTAR).alPulsar(this::abrirModal));
        s.fila("Drawer", Boton.secundario("Abrir drawer", Iconos.COLAPSAR).alPulsar(this::abrirDrawer));
        s.fila("ModalFormulario",
                Boton.primario("Nueva categoría", Iconos.MAS).alPulsar(this::abrirModalFormulario),
                Boton.secundario("Como drawer", Iconos.COLAPSAR).alPulsar(this::abrirModalFormularioEnDrawer));
        s.fila("Confirmación",
                Boton.secundario("Normal").alPulsar(this::confirmarNormal),
                Boton.peligro("Peligro", Iconos.ELIMINAR).alPulsar(this::confirmarPeligro));
        s.fila("Toasts",
                Boton.exito("Éxito").alPulsar(() -> Toasts.exito("Categoría guardada correctamente")),
                Boton.peligro("Error").alPulsar(() -> Toasts.error("No se pudo guardar el registro")),
                Boton.secundario("Info").alPulsar(() -> Toasts.info("Los precios se actualizan al cerrar la caja")),
                Boton.secundario("Advertencia").alPulsar(() -> Toasts.advertencia("Stock por debajo del mínimo")),
                Boton.secundario("Con Deshacer", Iconos.DESHACER).alPulsar(() ->
                        Toasts.exito("Categoría desactivada").accion("Deshacer", () -> Toasts.info("Acción deshecha"))));

        Boton menu = Boton.icono(Iconos.MAS_OPCIONES, "Acciones de fila");
        menu.setOnAction(e -> {
            List<AccionFila<String>> acciones = List.of(
                    AccionFila.<String>editar(x -> Toasts.info("Editar " + x)),
                    AccionFila.<String>nueva("Duplicar", Iconos.MAS).ejecutar(x -> Toasts.info("Duplicar " + x)),
                    AccionFila.<String>nueva("Eliminar", Iconos.ELIMINAR).tipo(TipoAccion.PELIGRO)
                            .ejecutar(x -> Toasts.error("Eliminar " + x)));
            ContextoAccion<String> ctx = new ContextoAccion<>() {
                @Override
                public void recargarYResaltar(String item) {
                }

                @Override
                public void recargar() {
                }
            };
            List<AccionFila<String>> resueltas = new ArrayList<>();
            acciones.forEach(a -> resueltas.add(a.resolver(true)));
            MenuAcciones.crear(resueltas, "Café americano", ctx).show(menu, javafx.geometry.Side.BOTTOM, 0, 4);
        });
        s.fila("MenuAcciones (ContextMenu)", menu);

        Boton popoverBtn = Boton.secundario("Abrir popover", Iconos.INFO);
        popoverBtn.setOnAction(e -> {
            VBox c = new VBox(Tokens.ESPACIO_SM, texto("Popover de AtlantaFX", "texto-subtitulo"),
                    texto("Sirve para filtros extra, atajos de fecha y ayudas.", "texto-muted"),
                    Boton.primario("Aplicar").tamano(Tamano.SM));
            c.setPadding(new Insets(Tokens.ESPACIO_SM));
            Popover p = new Popover(c);
            p.setArrowLocation(Popover.ArrowLocation.TOP_LEFT);
            p.setDetachable(false);
            p.show(popoverBtn);
        });
        Boton conTooltip = Boton.secundario("Pasa el mouse").tooltip("Tooltip con los tokens del tema").atajo("Ctrl+N");
        s.fila("Popover y tooltip", popoverBtn, conTooltip);
        return s;
    }

    // ===== Complejos (1.10) =====

    /** Línea de ejemplo para el EditorLineas. */
    private record LineaEjemplo(String insumo, java.math.BigDecimal cantidad, String unidad) {
    }

    private SeccionGaleria seccionComplejos() {
        var editor = new com.domina.erp.ui.componentes.complejos.EditorLineas<LineaEjemplo>()
                .texto("Insumo", LineaEjemplo::insumo)
                .cantidadEditable("Cantidad", LineaEjemplo::cantidad,
                        (l, v) -> new LineaEjemplo(l.insumo(), v, l.unidad()), LineaEjemplo::unidad)
                .conStepper(LineaEjemplo::cantidad, (l, v) -> new LineaEjemplo(l.insumo(), v, l.unidad()))
                .totales(ls -> java.util.List.of(new com.domina.erp.ui.componentes.complejos.EditorLineas.Total(
                        "Líneas", String.valueOf(ls.size()))))
                .alto(260);
        editor.setLineas(java.util.List.of(
                new LineaEjemplo("Leche entera", new java.math.BigDecimal("0.25"), "L"),
                new LineaEjemplo("Café en grano", new java.math.BigDecimal("18"), "g")));
        var wizard = new com.domina.erp.ui.componentes.complejos.Wizard(java.util.List.of(
                com.domina.erp.ui.componentes.complejos.Wizard.Paso.de("Contar", new Label("Cuenta el efectivo de la caja.")),
                com.domina.erp.ui.componentes.complejos.Wizard.Paso.de("Revisar", new Label("Esperado vs contado.")),
                com.domina.erp.ui.componentes.complejos.Wizard.Paso.de("Confirmar", new Label("Confirma el cierre."))))
                .alFinalizar(() -> Toasts.exito("Asistente terminado"));
        return SeccionGaleria.nueva("complejos", "Complejos",
                        "EditorLineas (edición en celda, stepper, papelera con deshacer, totales) y Wizard por pasos. "
                        + "VistaMaestroDetalle se ve en la sección Plantillas.")
                .bloque("EditorLineas", editor.nodo())
                .bloque("Wizard", wizard.nodo())
                .bloque("ContadorDenominaciones", new com.domina.erp.ui.componentes.complejos.ContadorDenominaciones().nodo())
                .bloque("AsistenteCierreCaja", botonCierreCaja());
    }

    /** Abre el asistente de cierre de caja con datos de ejemplo; el "backend" falla si no hay observación. */
    private static Node botonCierreCaja() {
        var datos = new com.domina.erp.ui.componentes.complejos.AsistenteCierreCaja.DatosCierre(
                new BigDecimal("100"), new BigDecimal("450.50"), new BigDecimal("20"), new BigDecimal("15"),
                List.of(new com.domina.erp.ui.componentes.complejos.AsistenteCierreCaja.MedioPago("Yape", new BigDecimal("230")),
                        new com.domina.erp.ui.componentes.complejos.AsistenteCierreCaja.MedioPago("Tarjeta", new BigDecimal("150"))));
        return Boton.primario("Abrir cierre de caja", Iconos.CAJA).alPulsar(() ->
                new com.domina.erp.ui.componentes.complejos.AsistenteCierreCaja(datos)
                        .alConfirmar((contado, obs, exito, error) -> exito.run())
                        .alExito(() -> Toasts.exito("Caja cerrada (ejemplo)"))
                        .abrir());
    }

    // ===== Plantillas (1.11): TablaDatos, ListaTarjetas, maestro-detalle, operación, dashboard =====

    private SeccionGaleria seccionPlantillas() {
        Pestanas p = new Pestanas();
        p.agregar("Lista (TablaDatos)", marco(new com.domina.erp.ui.galeria.ejemplos.EjemploLista()));
        p.agregar("Tarjetas", marco(new com.domina.erp.ui.galeria.ejemplos.EjemploTarjetas()));
        p.agregar("Maestro-detalle", marco(new com.domina.erp.ui.galeria.ejemplos.EjemploMaestroDetalle()));
        p.agregar("Operación", marco(new com.domina.erp.ui.galeria.ejemplos.EjemploOperacion()));
        p.agregar("Dashboard", marco(new com.domina.erp.ui.galeria.ejemplos.EjemploDashboard()));
        p.agregar("Documento", marco(new com.domina.erp.ui.galeria.ejemplos.EjemploDocumento()));
        return SeccionGaleria.nueva("plantillas", "Plantillas de pantalla",
                        "Una pantalla de ejemplo por plantilla, con datos ficticios en memoria.")
                .agregar(p);
    }

    private static javafx.scene.Node marco(com.domina.erp.ui.plantillas.PantallaBase pantalla) {
        javafx.scene.layout.StackPane marco = new javafx.scene.layout.StackPane(pantalla.vista());
        marco.setPrefHeight(680);
        marco.setMinHeight(680);
        marco.getStyleClass().add("dm-galeria__marco");
        pantalla.alMostrar();
        return marco;
    }
}
