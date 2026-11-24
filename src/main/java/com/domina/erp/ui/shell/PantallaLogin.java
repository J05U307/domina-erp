package com.domina.erp.ui.shell;

import com.domina.erp.seguridad.controller.AuthController;
import com.domina.erp.seguridad.dto.LoginRequest;
import com.domina.erp.shared.exception.NegocioException;
import com.domina.erp.ui.componentes.basicos.Boton;
import com.domina.erp.ui.componentes.basicos.Switch;
import com.domina.erp.ui.componentes.basicos.Tono;
import com.domina.erp.ui.componentes.bloques.Alerta;
import com.domina.erp.ui.componentes.bloques.CampoFormulario;
import com.domina.erp.ui.componentes.bloques.Formulario;
import com.domina.erp.ui.componentes.entradas.CampoPassword;
import com.domina.erp.ui.componentes.entradas.CampoTexto;
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Preferencias;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Duraciones;
import com.domina.erp.ui.tema.Iconos;
import com.domina.erp.ui.tema.Movimiento;
import com.domina.erp.ui.tema.Tema;
import com.domina.erp.ui.tema.Tokens;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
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

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pantalla de inicio de sesión (doc 12 · 07 §2, 04 §8, HU SEG-01).
 *
 * <p>Layout dividido 50/50: {@link PanelMarcaLogin} (degradado café vivo,
 * granos que flotan, logo con halo, consejo rotativo y pie con versión) y, a la
 * derecha, una tarjeta de formulario de {@value #ANCHO_TARJETA} px que mide lo
 * que pide su contenido y queda centrada (nunca se estira a todo el alto).
 * Si la ventana mide menos de {@value #ANCHO_MINIMO_MARCA} px se oculta el
 * panel de marca y la tarjeta muestra una marca compacta.</p>
 *
 * <p>Detalles: saludo según la hora, íconos dentro de los campos, aviso de
 * Bloq Mayús, entrada escalonada de los elementos, error con fundido + sacudida,
 * ayuda para contraseña olvidada y botón de tema en la esquina. Las animaciones
 * de ambiente se detienen cuando el login sale de la escena, cuando el panel de
 * marca se oculta y con "Reducir animaciones".</p>
 *
 * <p>Contrato con el {@code Navegador}: {@link #vista()} se construye una sola
 * vez; {@link #alMostrar()} se llama cada vez que se muestra.</p>
 */
@Component
@Lazy
public class PantallaLogin {

    private static final Logger log = LoggerFactory.getLogger(PantallaLogin.class);
    static final double ANCHO_MINIMO_MARCA = 900;
    static final double ANCHO_TARJETA = 400;
    static final String MENSAJE_GENERICO = "No se pudo iniciar sesión. Inténtalo de nuevo.";
    private static final PseudoClass REDUCIDO = PseudoClass.getPseudoClass("reducido");

    private final AuthController authController;
    private final Navegador navegador;

    private HBox raiz;
    private PanelMarcaLogin marca;
    private VBox tarjeta;
    private HBox marcaCompacta;
    private Label saludo;
    private Formulario formulario;
    private CampoFormulario<String> campoUsuario;
    private CampoFormulario<String> campoPassword;
    private Switch recordar;
    private Boton ingresar;
    private Alerta error;
    private Boton botonTema;
    private Tarea<?> tareaActual;
    private final List<Node> escalonados = new ArrayList<>();
    private final List<PauseTransition> esperas = new ArrayList<>();

    public PantallaLogin(AuthController authController, @Lazy Navegador navegador) {
        this.authController = authController;
        this.navegador = navegador;
    }

    /** Vista del login; se construye una sola vez. */
    public Node vista() {
        if (raiz == null) {
            construir();
        }
        return raiz;
    }

    /** Limpia la contraseña, precarga el usuario recordado, enfoca y anima la entrada. */
    public void alMostrar() {
        vista();
        raiz.setOpacity(1);
        error.ocultar();
        campoPassword.setValor("");
        campoPassword.limpiarError();
        campoUsuario.limpiarError();
        formulario.deshabilitar(false);
        ingresar.cargando(false);
        saludo.setText(saludo(LocalTime.now()));

        Preferencias prefs = Preferencias.get();
        Optional<String> ultimo = prefs.isRecordarUsuario() ? prefs.getUltimoUsuario() : Optional.empty();
        recordar.valor(prefs.isRecordarUsuario());
        campoUsuario.setValor(ultimo.orElse(""));

        Movimiento.entrar(tarjeta);
        escalonar();
        actualizarAmbiente();
        Platform.runLater(() -> (ultimo.isPresent() ? campoPassword : campoUsuario).entrada().enfocar());
    }

    /** Escribe {@code usuario} y deja el foco en la contraseña (tras la configuración inicial). */
    public void sugerirUsuario(String usuario) {
        vista();
        campoUsuario.setValor(usuario);
        Platform.runLater(() -> campoPassword.entrada().enfocar());
    }

    private void construir() {
        Image logo = cargarLogo();

        formulario = Formulario.nuevo();
        campoUsuario = CampoFormulario.texto("username", "Usuario").obligatorio().max(60).placeholder("Tu usuario");
        campoPassword = CampoFormulario.password("password", "Contraseña").obligatorio().placeholder("Tu contraseña");
        formulario.agregar(campoUsuario, campoPassword);
        if (campoUsuario.entrada() instanceof CampoTexto t) {
            t.control().setLeft(Iconos.crear(Iconos.USUARIO));
        }
        Label avisoMayus = new Label("Bloq Mayús activado", Iconos.crear(Iconos.ALERTA, 14));
        avisoMayus.getStyleClass().add("dm-login__mayus");
        avisoMayus.setVisible(false);
        avisoMayus.managedProperty().bind(avisoMayus.visibleProperty());
        if (campoPassword.entrada() instanceof CampoPassword p) {
            p.control().setLeft(Iconos.crear(Iconos.BLOQUEADO));
            avisoMayus.visibleProperty().bind(p.bloqMayusProperty());
        }
        VBox bloquePassword = new VBox(Tokens.ESPACIO_XS, campoPassword.nodo(), avisoMayus);

        recordar = Switch.de("Recordar usuario");
        recordar.getStyleClass().add("dm-login__recordar");
        ingresar = Boton.primario("Ingresar", Iconos.FLECHA_DER).anchoCompleto().alPulsar(this::ingresar);
        ingresar.getStyleClass().add("dm-login__ingresar");
        ingresar.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);

        error = Alerta.de(Tono.PELIGRO);
        error.ocultar();

        marcaCompacta = construirMarcaCompacta(logo);
        saludo = new Label(saludo(LocalTime.now()));
        saludo.getStyleClass().add("dm-login__titulo");
        Label subtitulo = new Label("Ingresa con tu usuario para continuar");
        subtitulo.getStyleClass().add("dm-login__subtitulo");
        VBox encabezado = new VBox(Tokens.ESPACIO_XS, marcaCompacta, saludo, subtitulo);
        VBox.setMargin(marcaCompacta, new Insets(0, 0, Tokens.ESPACIO_MD, 0));
        VBox.setMargin(encabezado, new Insets(0, 0, Tokens.ESPACIO_XS, 0));

        tarjeta = new VBox(Tokens.ESPACIO_LG, encabezado, campoUsuario.nodo(), bloquePassword,
                recordar, ingresar, error);
        VBox.setMargin(ingresar, new Insets(Tokens.ESPACIO_XS, 0, 0, 0));
        tarjeta.getStyleClass().add("dm-login__tarjeta");
        tarjeta.setMinWidth(ANCHO_TARJETA);
        tarjeta.setPrefWidth(ANCHO_TARJETA);
        tarjeta.setMaxWidth(ANCHO_TARJETA);
        // Regla del sistema: la tarjeta mide lo que pide su contenido, nunca el alto del panel.
        tarjeta.setMaxHeight(Region.USE_PREF_SIZE);
        tarjeta.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                e.consume();
                ingresar();
            }
        });

        Label ayuda = new Label("¿Olvidaste tu contraseña? Pide al administrador que la restablezca.");
        ayuda.getStyleClass().add("dm-login__ayuda");
        ayuda.setWrapText(true);
        ayuda.setMaxWidth(ANCHO_TARJETA);

        VBox columna = new VBox(Tokens.ESPACIO_LG, tarjeta, ayuda);
        columna.setAlignment(Pos.CENTER);
        columna.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        columna.getStyleClass().add("dm-login__columna");

        botonTema = Boton.icono(iconoTema(), "Cambiar tema claro / oscuro");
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

        escalonados.addAll(List.of(encabezado, campoUsuario.nodo(), bloquePassword, recordar, ingresar, ayuda));

        // Ambiente vivo solo mientras el login está en escena y el panel visible.
        raiz.sceneProperty().addListener((o, a, escena) -> actualizarAmbiente());
        marca.visibleProperty().addListener((o, a, b) -> actualizarAmbiente());
        Preferencias.get().reducirAnimacionesProperty().addListener((o, a, b) -> actualizarAmbiente());
    }

    private void ajustarMarca(double ancho) {
        boolean visible = ancho >= ANCHO_MINIMO_MARCA || ancho <= 0;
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

    /** Los elementos de la tarjeta entran uno tras otro (fade + sube). */
    private void escalonar() {
        esperas.forEach(PauseTransition::stop);
        esperas.clear();
        if (Duraciones.reducidas()) {
            escalonados.forEach(n -> {
                Movimiento.detener(n);
                n.setOpacity(1);
                n.setTranslateY(0);
            });
            return;
        }
        for (int i = 0; i < escalonados.size(); i++) {
            Node n = escalonados.get(i);
            Movimiento.detener(n);
            n.setOpacity(0);
            PauseTransition espera = new PauseTransition(Duraciones.de(70 + 55 * i));
            espera.setOnFinished(e -> Movimiento.entrar(n));
            esperas.add(espera);
            espera.play();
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
            log.warn("No se pudo cargar el logo del login", ex);
        }
        return null;
    }

    private static Ikon iconoTema() {
        return Tema.modo() == Tema.Modo.OSCURO ? Iconos.SOL : Iconos.LUNA;
    }

    private void ingresar() {
        if (tareaActual != null && tareaActual.enCursoProperty().get()) {
            return;
        }
        error.ocultar();
        String usuario = campoUsuario.getValor() == null ? "" : campoUsuario.getValor().trim();
        String clave = campoPassword.getValor() == null ? "" : campoPassword.getValor();
        if (!formulario.validar() || !datosCompletos(usuario, clave)) {
            Movimiento.sacudir(tarjeta);
            return;
        }
        ingresar.cargando(true);
        formulario.deshabilitar(true);
        tareaActual = Tareas.ejecutar(
                () -> authController.iniciarSesion(new LoginRequest(usuario, clave)),
                sesion -> {
                    Preferencias.get().recordarUsuario(recordar.valor(), usuario);
                    log.info("Sesión iniciada por {}", usuario);
                    Movimiento.salir(raiz, navegador::abrirShell);
                },
                ex -> fallo(ex));
    }

    private void fallo(Throwable ex) {
        ingresar.cargando(false);
        formulario.deshabilitar(false);
        error.mostrar(mensajeError(ex));
        Movimiento.sacudir(tarjeta);
        campoPassword.setValor("");
        campoPassword.entrada().enfocar();
    }

    /** Saludo según la hora: mañana (5–11), tarde (12–18), noche. */
    static String saludo(LocalTime hora) {
        int h = hora.getHour();
        if (h >= 5 && h < 12) {
            return "Buenos días";
        }
        if (h >= 12 && h < 19) {
            return "Buenas tardes";
        }
        return "Buenas noches";
    }

    /** Validación local: ambos campos con contenido. */
    static boolean datosCompletos(String usuario, String clave) {
        return usuario != null && !usuario.isBlank() && clave != null && !clave.isEmpty();
    }

    /** Mensaje del backend si es de negocio; genérico en cualquier otro caso. */
    static String mensajeError(Throwable ex) {
        if (ex instanceof NegocioException && ex.getMessage() != null && !ex.getMessage().isBlank()) {
            return ex.getMessage();
        }
        return MENSAJE_GENERICO;
    }
}
