# 09-1 · Fase 0 — Base técnica

**Objetivo de la fase:** que la app arranque con JavaFX + Spring en
Windows y Linux, con tema, fuente, infraestructura mínima de hilos y
navegación, y que se pueda generar el jar de cada sistema.

**Referencias:** doc [01](01_stack_arranque_multiplataforma.md) completo.

**Regla de convivencia:** el código Swing actual **no se borra ni se
modifica** en esta fase (salvo `DominaErpApplication`, tarea 0.2). Sigue
compilando; simplemente deja de abrirse.

------------------------------------------------------------------------

## Tarea 0.1 — Dependencias y `pom.xml`

**Archivos:** `pom.xml`

**Pasos:**

1.  En `<properties>` agregar:

    ``` xml
    <javafx.version>23.0.2</javafx.version>       <!-- confirmar último parche 23.0.x -->
    <atlantafx.version>2.0.1</atlantafx.version>  <!-- confirmar -->
    <ikonli.version>12.3.1</ikonli.version>       <!-- confirmar -->
    <controlsfx.version>11.2.1</controlsfx.version> <!-- confirmar -->
    ```

    Confirmar cada versión en Maven Central (`https://central.sonatype.com`).
    **No usar JavaFX 24 o superior** (piden Java 22+).

2.  Agregar dependencias:

    ``` xml
    <dependency><groupId>org.openjfx</groupId><artifactId>javafx-controls</artifactId><version>${javafx.version}</version></dependency>
    <dependency><groupId>io.github.mkpaz</groupId><artifactId>atlantafx-base</artifactId><version>${atlantafx.version}</version></dependency>
    <dependency><groupId>org.kordamp.ikonli</groupId><artifactId>ikonli-javafx</artifactId><version>${ikonli.version}</version></dependency>
    <dependency><groupId>org.kordamp.ikonli</groupId><artifactId>ikonli-feather-pack</artifactId><version>${ikonli.version}</version></dependency>
    <dependency><groupId>org.kordamp.ikonli</groupId><artifactId>ikonli-material2-pack</artifactId><version>${ikonli.version}</version></dependency>
    <dependency><groupId>org.controlsfx</groupId><artifactId>controlsfx</artifactId><version>${controlsfx.version}</version></dependency>
    ```

    Si AtlantaFX o ControlsFX traen otra versión de JavaFX como
    transitiva, excluirla para que mande `${javafx.version}`
    (verificar con `./mvnw dependency:tree | grep openjfx`).

3.  En `spring-boot-maven-plugin` agregar:

    ``` xml
    <configuration>
      <mainClass>com.domina.erp.ui.app.Launcher</mainClass>
    </configuration>
    ```

4.  Agregar `maven-enforcer-plugin` con la regla
    `requireJavaVersion` = `[21,)` y mensaje
    `"Domina ERP requiere Java 21 o superior"`.

5.  Perfiles `windows` y `linux` (doc 01 §6.2). Cada perfil fija la
    plataforma de JavaFX y el nombre del jar:

    ``` xml
    <profile>
      <id>windows</id>
      <properties>
        <javafx.platform>win</javafx.platform>
      </properties>
      <build><finalName>domina-erp-windows</finalName></build>
    </profile>
    <profile>
      <id>linux</id>
      <properties>
        <javafx.platform>linux</javafx.platform>
      </properties>
      <build><finalName>domina-erp-linux</finalName></build>
    </profile>
    ```

    El POM de OpenJFX usa la propiedad `javafx.platform` para elegir el
    clasificador. **Verificar** con `./mvnw -Pwindows dependency:tree`
    (desde Linux) que aparezcan los jars `...-win.jar`. Si la propiedad
    no surte efecto, declarar dentro del perfil las dependencias
    `javafx-base`, `javafx-graphics` y `javafx-controls` con
    `<classifier>win</classifier>` (o `linux`).

**Verificación:** `./mvnw -q compile` sin errores; `./mvnw test` pasa.

**Terminado cuando:** compila, los tests pasan y el árbol de
dependencias muestra JavaFX 23 con la plataforma correcta en cada
perfil.

------------------------------------------------------------------------

## Tarea 0.2 — `Launcher`, `DominaFxApp` y splash

**Archivos nuevos:**
`ui/app/Launcher.java`, `ui/app/DominaFxApp.java`,
`ui/app/SplashPreloader.java`.
**Modificar:** `DominaErpApplication.java`.

**Pasos:**

1.  `Launcher` (no extiende `Application`):

    ``` java
    public final class Launcher {
        public static void main(String[] args) {
            System.setProperty("javafx.preloader", SplashPreloader.class.getName());
            Application.launch(DominaFxApp.class, args);
        }
    }
    ```

2.  `DominaFxApp extends Application`:
    -   `init()`: arranca Spring
        (`new SpringApplicationBuilder(DominaErpApplication.class).web(WebApplicationType.NONE).headless(false).run(args)`),
        guarda el `ConfigurableApplicationContext`. Si falla (BD
        bloqueada, Flyway), guardar la excepción en un campo; **no**
        lanzarla.
    -   `start(Stage)`: si hubo error en `init`, mostrar un `Alert` con el
        mensaje ("No se pudo iniciar: la base de datos está en uso por
        otra ventana de Domina ERP" si el mensaje de H2 lo indica) y
        `Platform.exit()`. Si no, delegar en `RaizApp` (tarea 0.3).
    -   `stop()`: `Tareas.apagar()` (tarea 0.5) y `ctx.close()`.
3.  `SplashPreloader extends Preloader`: ventana sin bordes (`StageStyle.UNDECORATED` o `TRANSPARENT`), 480×300, logo, nombre "Domina ERP", texto "Iniciando…" y `ProgressBar` indeterminada. Se oculta al recibir
    `StateChangeNotification.Type.BEFORE_START` (con `FadeTransition`
    de 200 ms).
4.  `DominaErpApplication`: quitar el `main` que abre Swing. Dejar un
    `main` que delegue en `Launcher.main(args)` para que IntelliJ y
    `spring-boot:run` sigan funcionando con cualquiera de las dos clases.
    La anotación `@SpringBootApplication` se mantiene.
5.  Las clases Swing (`VentanaLogin`, etc.) siguen siendo beans `@Lazy`;
    como nadie las pide, no se crean.

**Verificación:** `./mvnw spring-boot:run` muestra el splash y luego una
ventana vacía; cerrar la ventana termina el proceso (revisar que no quede
`java` corriendo). `./mvnw test` pasa.

**Terminado cuando:** lo anterior funciona y el error de arranque se
muestra en un diálogo legible.

------------------------------------------------------------------------

## Tarea 0.3 — Escena raíz con capas y ventana

**Archivos nuevos:** `ui/app/RaizApp.java`.

**Pasos:**

1.  `RaizApp` es un bean `@Component @Lazy` que se crea en `start()`
    con `ctx.getBean(RaizApp.class)` (así se crea en el hilo de UI).
2.  Contiene un `StackPane` con 4 capas (doc 01 §4):
    -   `capaContenido` (`StackPane`): donde va Login o Shell.
    -   `capaModal`: `atlantafx.base.controls.ModalPane`.
    -   `capaToasts`: `VBox` alineado arriba a la derecha, `setPickOnBounds(false)`, `setMouseTransparent` cuando está vacío.
    -   `capaPaleta`: `StackPane` oculto para la paleta de comandos.
3.  Métodos públicos: `mostrarContenido(Node)`, `capaModal()`,
    `capaToasts()`, `capaPaleta()`, `escena()`, `ventana()`.
4.  Ventana: título "Domina ERP · Café de Especialidad", ícono (logo en
    `resources/ui/img/icono-*.png` en 16/32/64/128 px), tamaño mínimo
    1024×640, tamaño inicial 1280×800 o el guardado en `Preferencias`
    (tarea 0.5), centrada.
5.  Al cerrar la ventana: guardar tamaño/posición/maximizado en
    `Preferencias`.

**Terminado cuando:** la ventana abre con el tamaño recordado y las
capas existen (se puede probar poniendo un `Label` en cada capa).

------------------------------------------------------------------------

## Tarea 0.4 — Tema, CSS base y fuente

**Archivos nuevos:**
`ui/tema/Tema.java`,
`resources/ui/css/tokens-claro.css`, `tokens-oscuro.css`, `base.css`,
`componentes.css`, `utilidades.css` (con solo un comentario de cabecera;
el contenido real es la tarea 1.1),
`resources/ui/fuentes/Inter-Regular.ttf`, `Inter-Medium.ttf`,
`Inter-SemiBold.ttf`, `Inter-Bold.ttf`, `OFL.txt`.

**Pasos:**

1.  Descargar Inter de su release oficial (licencia SIL OFL; incluir
    `OFL.txt`). *Si el agente no puede descargar, pedirlo a un
    integrante.*
2.  `Tema`:
    -   `enum Modo { CLARO, OSCURO }`.
    -   `cargarFuentes()`: `Font.loadFont(getResourceAsStream(...), 14)`
        por cada peso. Registrar en log si alguna falla.
    -   `aplicar(Scene, Modo)`:
        `Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet())`
        (o `PrimerDark`), y
        `scene.getStylesheets().setAll(tokens-<modo>.css, base.css, componentes.css, utilidades.css)`.
    -   `alternar()`: cambia el modo, lo guarda en `Preferencias` y
        notifica a oyentes (`ObjectProperty<Modo> modoProperty()`). La
        animación de cambio de tema se agrega en la tarea 1.2.
3.  En `DominaFxApp.start`: `Tema.cargarFuentes()` y `Tema.aplicar(...)`
    con el modo guardado.

**Terminado cuando:** un `Label` de prueba se ve con la fuente Inter en
Windows y Linux, y cambiar de modo cambia el fondo.

------------------------------------------------------------------------

## Tarea 0.5 — Infraestructura mínima

**Archivos nuevos:** `ui/infra/Tareas.java`, `ui/infra/Tarea.java`,
`ui/infra/Errores.java`, `ui/infra/Preferencias.java`,
`ui/infra/Navegador.java` (versión mínima).
**Modificar:** `shared/session/SesionUsuario.java` (campo `usuario` →
`volatile`).

**`Tareas`** (reemplaza `SwingWorker`, doc 8 §9):

``` java
public final class Tareas {
    // ExecutorService con hilos daemon llamados "domina-tarea-N" (pool fijo de 4)
    public static <T> Tarea<T> ejecutar(Callable<T> trabajo,
                                       Consumer<T> alTerminar,
                                       Consumer<Throwable> alFallar);
    public static <T> Tarea<T> ejecutar(Callable<T> trabajo, Consumer<T> alTerminar); // alFallar = Errores::mostrar
    public static Tarea<Void> ejecutar(Runnable trabajo, Runnable alTerminar);
    public static void apagar(); // shutdownNow en stop()
}
public final class Tarea<T> {           // envoltura de javafx.concurrent.Task
    public void cancelar();             // si se cancela, NO se llama alTerminar ni alFallar
    public boolean enCurso();
    public ReadOnlyBooleanProperty enCursoProperty(); // para bloquear botones / mostrar spinner
}
```

-   `alTerminar` y `alFallar` se ejecutan **en el hilo de UI**.
-   Si `trabajo` lanza una excepción envuelta (ej. `CompletionException`),
    desenvolverla hasta la `NegocioException` original.
-   Log de errores inesperados (no `NegocioException`) con SLF4J.

**`Errores`** (versión mínima; se completa en 1.8):

-   `mostrar(Throwable)`: si es `NegocioException`, arma el texto con
    `Dialogos.construirMensaje` (reutilizar la lógica actual; luego se
    mueve a `ui/infra` en 3.11). Por ahora muestra un `Alert`; en la
    tarea 1.8 se cambia por `Toast`.

**`Preferencias`** (sobre `java.util.prefs.Preferences.userNodeForPackage(Preferencias.class)`):

-   Claves: `tema`, `reducirAnimaciones`, `recordarUsuario`,
    `ultimoUsuario`, `ventana.x/y/ancho/alto/maximizada`,
    `sidebarColapsado`.
-   Métodos tipados: `getTema()/setTema(...)`, etc. Con valores por
    defecto.

**`Navegador`** (mínimo): `mostrar(Node)` que reemplaza el contenido de
`RaizApp.capaContenido`. Se completa en la tarea 2.3.

**Pruebas JUnit:** `Preferencias` con un nodo de prueba
(`Preferences.userRoot().node("domina-test")`, limpiarlo al final);
desenvolvimiento de excepciones de `Tareas` como método estático puro.

**Terminado cuando:** las clases existen, tienen sus tests y
`SesionUsuario.usuario` es `volatile`.

------------------------------------------------------------------------

## Tarea 0.6 — Prueba de humo (login mínimo temporal)

**Archivos nuevos:** `ui/app/PruebaHumo.java` (**se borra en la tarea 2.2**).

**Pasos:**

1.  Pantalla simple con campo usuario, campo contraseña y botón.
2.  Al pulsar: `Tareas.ejecutar(() -> authController.iniciarSesion(new LoginRequest(u, p)), ...)`.
3.  Si funciona, `Tareas.ejecutar(categoriaController::listar, ...)` y
    mostrar "Hola, <nombres>. Hay N categorías".
4.  Mientras corre, el botón se deshabilita (`enCursoProperty`).

**Verificación:** con el administrador creado en la configuración inicial muestra el saludo; con una
contraseña mala muestra el error de negocio; la ventana no se congela
(se puede mover mientras consulta).

**Terminado cuando:** lo anterior funciona en Windows y en Linux.

------------------------------------------------------------------------

## Tarea 0.7 — Ruta de la BD, jars por sistema y scripts

**Archivos:** `src/main/resources/application-h2.properties`,
`distribucion/ejecutar.bat`, `distribucion/ejecutar.sh`,
`distribucion/LEEME.txt`.

**Pasos:**

1.  **Ruta de la BD H2.** Hoy: `jdbc:h2:file:./data/domina_erp` (relativa
    a la carpeta desde donde se ejecuta). Cambiar a una ruta estable
    configurable:

    ``` properties
    domina.datos=${user.home}/.domina-erp
    spring.datasource.url=jdbc:h2:file:${domina.datos}/domina_erp;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH
    ```

    -   Avisar al equipo: la BD de desarrollo deja de estar en
        `./data/`. Para conservar datos, copiar `data/domina_erp.mv.db` a
        `~/.domina-erp/` (en Windows `C:\Users\<usuario>\.domina-erp\`).
    -   Se puede sobreescribir con `--domina.datos=...` o con un
        `application.properties` junto al jar.
    -   No tocar `src/test/resources/application-h2.properties` (los
        tests usan BD en memoria).
2.  **Scripts de arranque** (doc 01 §6.2):
    -   `ejecutar.sh`: busca `java` (o `$JAVA_HOME/bin/java`), lee la
        versión con `java -version 2>&1`, extrae el número mayor; si es
        menor a 21 o no existe, imprime el mensaje claro y sale con
        código 1; si está bien, `exec java -jar "$(dirname "$0")/domina-erp-linux.jar" "$@"`.
    -   `ejecutar.bat`: lo mismo en batch (`for /f` sobre `java -version`),
        con `pause` si hay error para que se lea el mensaje, y
        `start "" javaw -jar "%~dp0domina-erp-windows.jar"` si todo está
        bien (sin consola negra).
    -   `ejecutar.sh` con permisos de ejecución (`git update-index --chmod=+x`).
3.  `LEEME.txt`: requisitos (Java 21+), cómo ejecutar en cada sistema,
    dónde se guardan los datos.
4.  Probar:
    -   `./mvnw -Pwindows clean package` y `./mvnw -Plinux clean package`
        generan `target/domina-erp-windows.jar` y
        `target/domina-erp-linux.jar`.
    -   Copiar jar + script a otra carpeta y ejecutar en cada sistema.

**Terminado cuando:** ambos jars se generan desde una sola máquina, cada
uno abre en su sistema con su script, la BD se crea en
`~/.domina-erp/`, y el script muestra el mensaje claro con un Java
menor a 21 (probar apuntando `JAVA_HOME` a un Java 17 si hay uno).

------------------------------------------------------------------------

## Tarea 0.8 — Verificación cruzada y guía

**Archivos nuevos:** `DOCUMENTACION/Guia_ejecucion.md`.

**Pasos:**

1.  Un integrante en Windows y otro en Linux ejecutan: `mvnw
    spring-boot:run`, `mvnw test`, la prueba de humo, y los jars con
    scripts.
2.  Verificar en una **PC de la universidad** `java -version` (doc 01
    §6.3). Anotar el resultado en la guía.
3.  Escribir `Guia_ejecucion.md`: instalar JDK 21 (Windows: Temurin MSI o
    `winget install EclipseAdoptium.Temurin.21.JDK`; Arch:
    `sudo pacman -S jdk21-openjdk`; Ubuntu: `sudo apt install
    openjdk-21-jdk`), ejecutar en desarrollo, ejecutar desde IntelliJ
    (clase `Launcher`), generar jars, dónde está la BD, problemas comunes
    ("JavaFX runtime components are missing" → se ejecutó la clase
    equivocada; letra pequeña en Linux → `-Dglass.gtk.uiScale`).

**Terminado cuando:** la guía existe y se comprobó en ambos sistemas.

------------------------------------------------------------------------

## Cierre de la Fase 0

-   [ ] App abre con splash en Windows y Linux; cierra sin procesos
        colgados.
-   [ ] `./mvnw test` pasa.
-   [ ] Los dos jars se generan y abren con sus scripts.
-   [ ] Verificado el Java de la PC de la universidad.
-   [ ] Doc 10 actualizado con "Fase 0 (UI JavaFX) terminada".
