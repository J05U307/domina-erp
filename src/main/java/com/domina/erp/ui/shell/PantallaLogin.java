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
import com.domina.erp.ui.infra.Navegador;
import com.domina.erp.ui.infra.Preferencias;
import com.domina.erp.ui.infra.Tarea;
import com.domina.erp.ui.infra.Tareas;
import com.domina.erp.ui.tema.Movimiento;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Pantalla de inicio de sesión (doc 12 · 07 §2, 04 §8, HU SEG-01).
 *
 * <p>Layout dividido 50/50: panel de marca (degradado sobre {@code -dm-sidebar}
 * + logo) y tarjeta de formulario de 380 px. Si la ventana mide menos de
 * {@value #ANCHO_MINIMO_MARCA} px se oculta el panel de marca. La imagen de
 * fondo {@code ui/img/login-fondo.*} queda PENDIENTE: la decoración se genera
 * con CSS/nodos.</p>
 *
 * <p>Contrato con el {@code Navegador}: {@link #vista()} se construye una sola
 * vez; {@link #alMostrar()} se llama cada vez que se muestra.</p>
 */
@Component
@Lazy
public class PantallaLogin {

    private static final Logger log = LoggerFactory.getLogger(PantallaLogin.class);
    static final double ANCHO_MINIMO_MARCA = 900;
    static final String MENSAJE_GENERICO = "No se pudo iniciar sesión. Inténtalo de nuevo.";

    private final AuthController authController;
    private final Navegador navegador;

    private HBox raiz;
    private VBox tarjeta;
    private Formulario formulario;
    private CampoFormulario<String> campoUsuario;
    private CampoFormulario<String> campoPassword;
    private Switch recordar;
    private Boton ingresar;
    private Alerta error;
    private Tarea<?> tareaActual;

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
        ingresar.cargando(false);

        Preferencias prefs = Preferencias.get();
        Optional<String> ultimo = prefs.isRecordarUsuario() ? prefs.getUltimoUsuario() : Optional.empty();
        recordar.valor(prefs.isRecordarUsuario());
        campoUsuario.setValor(ultimo.orElse(""));

        Movimiento.entrar(tarjeta);
        Platform.runLater(() -> (ultimo.isPresent() ? campoPassword : campoUsuario).entrada().enfocar());
    }

    private void construir() {
        formulario = Formulario.nuevo();
        campoUsuario = CampoFormulario.texto("username", "Usuario").obligatorio().max(60).placeholder("Tu usuario");
        campoPassword = CampoFormulario.password("password", "Contraseña").obligatorio().placeholder("Tu contraseña");
        formulario.agregar(campoUsuario, campoPassword);

        recordar = Switch.de("Recordar usuario");
        ingresar = Boton.primario("Ingresar").anchoCompleto().alPulsar(this::ingresar);
        ingresar.getStyleClass().add("dm-login__ingresar");

        error = Alerta.de(Tono.PELIGRO);
        error.ocultar();

        Label titulo = new Label("Bienvenido");
        titulo.getStyleClass().add("dm-login__titulo");
        Label subtitulo = new Label("Ingresa con tu usuario");
        subtitulo.getStyleClass().add("dm-login__subtitulo");

        tarjeta = new VBox(16, new VBox(4, titulo, subtitulo), campoUsuario.nodo(), campoPassword.nodo(),
                recordar, ingresar, error);
        tarjeta.getStyleClass().add("dm-login__tarjeta");
        tarjeta.setMinWidth(380);
        tarjeta.setPrefWidth(380);
        tarjeta.setMaxWidth(380);
        tarjeta.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                e.consume();
                ingresar();
            }
        });

        StackPane panelFormulario = new StackPane(tarjeta);
        panelFormulario.getStyleClass().add("dm-login__panel-formulario");
        panelFormulario.setAlignment(Pos.CENTER);
        panelFormulario.setPadding(new Insets(24));
        HBox.setHgrow(panelFormulario, Priority.ALWAYS);

        VBox marca = construirMarca();
        raiz = new HBox(marca, panelFormulario);
        raiz.getStyleClass().add("dm-login");
        marca.setMinWidth(0);
        marca.prefWidthProperty().bind(raiz.widthProperty().multiply(0.5));
        panelFormulario.prefWidthProperty().bind(raiz.widthProperty().multiply(0.5));
        raiz.widthProperty().addListener((o, a, ancho) -> ajustarMarca(marca, ancho.doubleValue()));
        ajustarMarca(marca, 1280);
    }

    private static void ajustarMarca(VBox marca, double ancho) {
        boolean visible = ancho >= ANCHO_MINIMO_MARCA || ancho <= 0;
        marca.setVisible(visible);
        marca.setManaged(visible);
    }

    private VBox construirMarca() {
        ImageView logo = new ImageView();
        try (var in = getClass().getResourceAsStream("/ui/img/logo.png")) {
            if (in != null) {
                logo.setImage(new Image(in));
            }
        } catch (Exception ex) {
            log.warn("No se pudo cargar el logo del login", ex);
        }
        logo.setFitWidth(128);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);

        Label nombre = new Label("Domina ERP");
        nombre.getStyleClass().add("dm-login__marca-nombre");
        Label frase = new Label("Gestión de tu cafetería de especialidad");
        frase.getStyleClass().add("dm-login__marca-frase");
        frase.setWrapText(true);
        frase.setMaxWidth(320);
        frase.setAlignment(Pos.CENTER);
        frase.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        VBox marca = new VBox(16, logo, nombre, frase);
        marca.setAlignment(Pos.CENTER);
        marca.getStyleClass().add("dm-login__marca");
        return marca;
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
