package com.domina.erp.ui.shell;

import com.domina.erp.instalacion.controller.InstalacionController;
import com.domina.erp.instalacion.dto.AdministradorInicialRequest;
import com.domina.erp.instalacion.service.InstalacionService;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.entradas.CampoPassword;
import com.domina.erp.ui.componentes.entradas.CampoTexto;
import com.domina.erp.ui.componentes.overlays.Toasts;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Preferencias;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Duraciones;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tema;
import com.domina.erp.ui.tema.Tokens;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Primer arranque: crea la cuenta del primer administrador.
 *
 * <p>Se muestra en lugar del login mientras no exista ningún administrador ACTIVO
 * ({@code InstalacionController#requiereConfiguracionInicial()}; lo decide
 * {@code ArranqueUi}). Mismo estilo que {@link PantallaLogin}: {@link PanelMarcaLogin} a la
 * izquierda y una tarjeta de {@value #ANCHO_TARJETA} px que mide su contenido. Enter guarda.
 * Al guardar muestra un aviso de éxito y pasa al login con el usuario ya escrito; no inicia
 * sesión solo. Si otra caja terminó la instalación antes ({@code INSTALACION_COMPLETADA}),
 * avisa y pasa al login.</p>
 */
@Component
@Lazy
public class PantallaConfiguracionInicial {

    private static final Logger log = LoggerFactory.getLogger(PantallaConfiguracionInicial.class);
    static final double ANCHO_TARJETA = 460;
    static final String MENSAJE_NO_COINCIDEN = "Las contraseñas no coinciden";
    static final String MENSAJE_GENERICO = "No se pudo crear el administrador. Inténtalo de nuevo.";
    private static final PseudoClass REDUCIDO = PseudoClass.getPseudoClass("reducido");

    private final InstalacionController instalacionController;
    private final Navegador navegador;

    private HBox raiz;
    private PanelMarcaLogin marca;
    private VBox tarjeta;
    private HBox marcaCompacta;
    private Formulario formulario;
    private CampoFormulario<String> campoNombres;
    private CampoFormulario<String> campoApellidos;
    private CampoFormulario<String> campoUsuario;
    private CampoFormulario<String> campoPassword;
    private CampoFormulario<String> campoConfirmacion;
    private Boton guardar;
    private Tarea<?> tareaActual;

    public PantallaConfiguracionInicial(InstalacionController instalacionController, @Lazy Navegador navegador) {
        this.instalacionController = instalacionController;
        this.navegador = navegador;
    }

    /** Vista; se construye una sola vez. */
    public Node vista() {
        if (raiz == null) {
            construir();
        }
        return raiz;
    }

    /** Deja el formulario listo y enfoca el primer campo. */
    public void alMostrar() {
        vista();
        raiz.setOpacity(1);
        formulario.limpiarErrores();
        formulario.deshabilitar(false);
        guardar.cargando(false);
        Movimiento.entrar(tarjeta);
        actualizarAmbiente();
        Platform.runLater(() -> campoNombres.entrada().enfocar());
    }

    private void construir() {
        Image logo = cargarLogo();

        campoNombres = CampoFormulario.texto("nombres", "Nombres").obligatorio().max(100).placeholder("Ej.: María");
        campoApellidos = CampoFormulario.texto("apellidos", "Apellidos").obligatorio().max(100)
                .placeholder("Ej.: Quispe Rojas");
        campoUsuario = CampoFormulario.texto("username", "Usuario").obligatorio().max(60).anchoCompleto()
                .placeholder("Con este usuario ingresarás")
                .validar(v -> v != null && v.trim().contains(" ") ? "El usuario no debe tener espacios" : null);
        campoPassword = CampoFormulario.password("password", "Contraseña").obligatorio()
                .placeholder("Mín. 6 caracteres")
                .validar(v -> v != null && !v.isEmpty() && v.length() < 6 ? "Debe tener al menos 6 caracteres" : null);
        campoConfirmacion = CampoFormulario.password("confirmacion", "Confirmar contraseña").obligatorio()
                .placeholder("Repítela")
                .validar(v -> v != null && !v.isEmpty() && !contrasenasCoinciden(campoPassword.getValor(), v)
                        ? MENSAJE_NO_COINCIDEN : null);
        formulario = Formulario.nuevo().columnas(2)
                .agregar(campoNombres, campoApellidos, campoUsuario, campoPassword, campoConfirmacion);
        if (campoUsuario.entrada() instanceof CampoTexto t) {
            t.control().setLeft(Iconos.crear(Iconos.USUARIO));
        }
        if (campoPassword.entrada() instanceof CampoPassword p) {
            p.control().setLeft(Iconos.crear(Iconos.BLOQUEADO));
        }
        if (campoConfirmacion.entrada() instanceof CampoPassword p) {
            p.control().setLeft(Iconos.crear(Iconos.BLOQUEADO));
        }

        guardar = Boton.primario("Crear administrador", Iconos.FLECHA_DER).anchoCompleto().alPulsar(this::guardar);
        guardar.getStyleClass().add("dm-login__ingresar");
        guardar.setContentDisplay(ContentDisplay.RIGHT);

        marcaCompacta = construirMarcaCompacta(logo);
        Label titulo = new Label("Configuración inicial");
        titulo.getStyleClass().add("dm-login__titulo");
        Label subtitulo = new Label("Bienvenido a Domina ERP. Crea la cuenta del administrador");
        subtitulo.getStyleClass().add("dm-login__subtitulo");
        subtitulo.setWrapText(true);
        VBox encabezado = new VBox(Tokens.ESPACIO_XS, marcaCompacta, titulo, subtitulo);
        VBox.setMargin(marcaCompacta, new Insets(0, 0, Tokens.ESPACIO_MD, 0));

        tarjeta = new VBox(Tokens.ESPACIO_LG, encabezado, formulario.nodo(), guardar);
        VBox.setMargin(guardar, new Insets(Tokens.ESPACIO_XS, 0, 0, 0));
        tarjeta.getStyleClass().add("dm-login__tarjeta");
        tarjeta.setMinWidth(ANCHO_TARJETA);
        tarjeta.setPrefWidth(ANCHO_TARJETA);
        tarjeta.setMaxWidth(ANCHO_TARJETA);
        // La tarjeta mide lo que pide su contenido, nunca el alto del panel.
        tarjeta.setMaxHeight(Region.USE_PREF_SIZE);
        tarjeta.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                e.consume();
                guardar();
            }
        });

        Label ayuda = new Label("Esta cuenta podrá crear a los demás usuarios. Guarda bien la contraseña.");
        ayuda.getStyleClass().add("dm-login__ayuda");
        ayuda.setWrapText(true);
        ayuda.setMaxWidth(ANCHO_TARJETA);

        VBox columna = new VBox(Tokens.ESPACIO_LG, tarjeta, ayuda);
        columna.setAlignment(Pos.CENTER);
        columna.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        columna.getStyleClass().add("dm-login__columna");

        Boton botonTema = Boton.icono(iconoTema(), "Cambiar tema claro / oscuro");
        botonTema.getStyleClass().add("dm-login__tema");
        botonTema.alPulsar(() -> {
            if (botonTema.getScene() != null) {
                Movimiento.cruzarTema(botonTema.getScene(), Tema::alternar);
            } else {
                Tema.alternar();
            }
        });
        Tema.modoProperty().addListener((o, a, b) -> botonTema.setGraphic(Iconos.crear(iconoTema(), Tokens.ICONO_SM)));
        StackPane.setAlignment(botonTema, Pos.TOP_RIGHT);

        StackPane panelFormulario = new StackPane(columna, botonTema);
        panelFormulario.getStyleClass().add("dm-login__panel-formulario");
        panelFormulario.setAlignment(Pos.CENTER);
        panelFormulario.setPadding(new Insets(Tokens.ESPACIO_XL));
        panelFormulario.setMinWidth(ANCHO_TARJETA + 2 * Tokens.ESPACIO_XL);
        HBox.setHgrow(panelFormulario, Priority.ALWAYS);

        marca = new PanelMarcaLogin(logo);
        raiz = new HBox(marca, panelFormulario);
        raiz.getStyleClass().add("dm-login");
        marca.prefWidthProperty().bind(raiz.widthProperty().multiply(0.5));
        panelFormulario.prefWidthProperty().bind(raiz.widthProperty().multiply(0.5));
        raiz.widthProperty().addListener((o, a, ancho) -> ajustarMarca(ancho.doubleValue()));
        ajustarMarca(1280);

        raiz.sceneProperty().addListener((o, a, escena) -> actualizarAmbiente());
        marca.visibleProperty().addListener((o, a, b) -> actualizarAmbiente());
        Preferencias.get().reducirAnimacionesProperty().addListener((o, a, b) -> actualizarAmbiente());
    }

    private void guardar() {
        if (tareaActual != null && tareaActual.enCursoProperty().get()) {
            return;
        }
        formulario.limpiarErrores();
        if (!formulario.validar()) {
            Movimiento.sacudir(tarjeta);
            return;
        }
        AdministradorInicialRequest request = new AdministradorInicialRequest(
                texto(campoNombres), texto(campoApellidos), texto(campoUsuario),
                valor(campoPassword), valor(campoConfirmacion));
        guardar.cargando(true);
        formulario.deshabilitar(true);
        tareaActual = Tareas.ejecutar(
                () -> instalacionController.crearAdministradorInicial(request),
                creado -> {
                    log.info("Administrador inicial '{}' creado desde la configuración inicial", creado.username());
                    Toasts.exito("Administrador creado. Ya puedes iniciar sesión.");
                    Movimiento.salir(raiz, () -> navegador.mostrarLogin(creado.username()));
                },
                this::fallo);
    }

    private void fallo(Throwable ex) {
        guardar.cargando(false);
        formulario.deshabilitar(false);
        if (ex instanceof NegocioException ne
                && InstalacionService.INSTALACION_COMPLETADA.equals(ne.getCodigo())) {
            Toasts.info(ne.getMessage());
            navegador.mostrarLogin();
            return;
        }
        if (ex instanceof NegocioException ne) {
            formulario.mostrarErrores(ne);
        } else {
            log.error("Error al crear el administrador inicial", ex);
            formulario.mostrarAlerta(MENSAJE_GENERICO);
        }
        Movimiento.sacudir(tarjeta);
    }

    private void ajustarMarca(double ancho) {
        boolean visible = ancho >= PantallaLogin.ANCHO_MINIMO_MARCA || ancho <= 0;
        marca.setVisible(visible);
        marca.setManaged(visible);
        marcaCompacta.setVisible(!visible);
        marcaCompacta.setManaged(!visible);
    }

    private void actualizarAmbiente() {
        if (raiz == null) {
            return;
        }
        boolean reducidas = Duraciones.reducidas();
        raiz.pseudoClassStateChanged(REDUCIDO, reducidas);
        boolean activo = raiz.getScene() != null && marca.isVisible() && !reducidas;
        if (activo) {
            marca.iniciar();
        } else {
            marca.detener();
        }
    }

    private HBox construirMarcaCompacta(Image logo) {
        ImageView mini = new ImageView(logo);
        mini.setFitWidth(30);
        mini.setPreserveRatio(true);
        mini.setSmooth(true);
        Label nombre = new Label("Domina ERP");
        nombre.getStyleClass().add("dm-login__compacta-nombre");
        HBox caja = new HBox(Tokens.ESPACIO_SM, mini, nombre);
        caja.setAlignment(Pos.CENTER_LEFT);
        return caja;
    }

    private Image cargarLogo() {
        try (var in = getClass().getResourceAsStream("/ui/img/logo.png")) {
            if (in != null) {
                return new Image(in);
            }
        } catch (Exception ex) {
            log.warn("No se pudo cargar el logo de la configuración inicial", ex);
        }
        return null;
    }

    private static Ikon iconoTema() {
        return Tema.modo() == Tema.Modo.OSCURO ? Iconos.SOL : Iconos.LUNA;
    }

    private static String texto(CampoFormulario<String> campo) {
        return campo.getValor() == null ? "" : campo.getValor().trim();
    }

    private static String valor(CampoFormulario<String> campo) {
        return campo.getValor() == null ? "" : campo.getValor();
    }

    /** Contraseña y confirmación iguales (exactas, sin recortar espacios). */
    static boolean contrasenasCoinciden(String password, String confirmacion) {
        return password != null && password.equals(confirmacion);
    }
}
