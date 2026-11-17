# 01 · Stack, arquitectura de la UI y multiplataforma

------------------------------------------------------------------------

# 1. Versiones

  Pieza                Artefacto Maven                                         Versión objetivo
  -------------------- ------------------------------------------------------- -----------------
  Java                 —                                                       **21** (LTS)
  JavaFX               `org.openjfx:javafx-controls`                           **23.0.x**
  Tema                 `io.github.mkpaz:atlantafx-base`                        2.0.x
  Íconos               `org.kordamp.ikonli:ikonli-javafx` + `ikonli-feather-pack` 12.3.x
  Controles extra      `org.controlsfx:controlsfx` (opcional)                  11.2.x
  Fuente               Inter (archivos `.ttf` en `resources/ui/fuentes/`)      —

> Al implementar la Fase 0, **confirmar en Maven Central** la última
> versión de parche de cada una y anotarla aquí. JavaFX 23 requiere
> JDK 21 o superior (no subir a JavaFX 24+, que pide JDK 22+).

No se usa `javafx-fxml` salvo que alguna pantalla lo justifique.
`javafx-graphics` y `javafx-base` llegan como dependencias transitivas.

------------------------------------------------------------------------

# 2. Cambios en `pom.xml`

1.  Agregar las dependencias de la tabla anterior.
2.  Fijar `<javafx.version>23.0.x</javafx.version>` en `<properties>`.
3.  Cambiar la clase principal del `spring-boot-maven-plugin` a
    `com.domina.erp.ui.app.Launcher`.
4.  Agregar `maven-enforcer-plugin` con la regla `requireJavaVersion`
    `[21,)` para que, si alguien compila con un Java viejo, vea un
    mensaje claro.
5.  Perfiles Maven **`windows`** y **`linux`** (ver §6.2) que fijan el
    clasificador de JavaFX para generar el jar de cada sistema desde
    cualquier computadora.
6.  Eliminar nada del backend.

Las dependencias de JavaFX **detectan solas** el sistema operativo
donde se compila (el POM padre de OpenJFX activa el clasificador
`win`, `linux` o `mac`). Por eso, en desarrollo, cada integrante
compila y corre en su sistema sin configurar nada.

------------------------------------------------------------------------

# 3. Arranque: JavaFX + Spring

Hoy `DominaErpApplication.main` arranca Spring y abre Swing. Pasa a
ser así:

``` text
Launcher.main()                       ← clase SIN "extends Application"
   └─ Application.launch(DominaFxApp)
         ├─ init()   (hilo JavaFX-Launcher, NO es el hilo de UI)
         │     └─ ctx = SpringApplicationBuilder(DominaErpApplication)
         │                 .web(NONE).headless(false).run()
         ├─ start(stage)  (hilo de UI de JavaFX)
         │     ├─ carga fuentes + tema (doc 02)
         │     ├─ crea Scene raíz única (StackPane con capas, §4)
         │     └─ muestra Login
         └─ stop()
               └─ ctx.close()   ← cierra BD y Spring
```

Reglas:

-   **`Launcher` no extiende `Application`.** Si la clase principal
    extiende `Application` y JavaFX está en el classpath (no como
    módulo), Java muestra "JavaFX runtime components are missing" al
    correr el jar. Con `Launcher` se evita.
-   Mientras Spring arranca (`init`) se puede mostrar un **splash**
    (logo + barra indeterminada) con `Preloader` o con una ventana
    ligera; la conexión a BD y Flyway tardan unos segundos.
-   Al aparecer el aviso "Unsupported JavaFX configuration: classes were
    loaded from 'unnamed module'" es esperado al correr por classpath;
    no afecta.
-   `DominaErpApplication` se queda como clase de configuración Spring
    (`@SpringBootApplication`), sin `main` de Swing. Los tests
    (`DominaErpApplicationTests`) siguen funcionando porque no tocan
    JavaFX.
-   `spring.main.headless=false` se mantiene.

## 3.1 Pantallas como beans

-   Cada pantalla es un bean `@Component` + **`@Lazy`** + **`@Scope("prototype")`**
    o se crea una sola vez y se reutiliza (decidir por pantalla: las de
    consulta pueden ser singleton; formularios siempre se crean nuevos).
-   Las pantallas **se crean en el hilo de UI** (las pide el
    `Navegador` con `ctx.getBean(...)` cuando el usuario navega). Así no
    se instancia ningún control JavaFX durante los tests ni antes de
    que el toolkit esté listo.
-   Las pantallas reciben Controllers por constructor, igual que hoy.

------------------------------------------------------------------------

# 4. Estructura de la escena

Una sola `Stage` y una sola `Scene` para toda la app. La raíz es un
`StackPane` con capas:

``` text
StackPane raiz
 ├─ capa 0: contenido   → Login  ó  Shell (sidebar + topbar + página)
 ├─ capa 1: ModalPane   → modales y drawers (AtlantaFX), con fondo oscurecido
 ├─ capa 2: toasts      → notificaciones arriba a la derecha
 └─ capa 3: paleta      → paleta de comandos (Ctrl+K)
```

Así los modales y notificaciones viven **dentro de la ventana** (como en
una app web moderna) y se pueden animar.

------------------------------------------------------------------------

# 5. Estructura de paquetes

``` text
com.domina.erp.ui
 ├─ app/            Launcher, DominaFxApp, Splash, ContextoSpring
 ├─ tema/           Tema (carga CSS, claro/oscuro), Iconos, Duraciones
 ├─ componentes/
 │   ├─ basicos/    Boton, Badge, EstadoBadge, Avatar, Chip, Switch...
 │   ├─ entradas/   CampoTexto, CampoNumero, CampoMoneda, ComboBuscable...
 │   ├─ bloques/    CampoFormulario, BarraFiltros, Paginador, Tarjeta, TarjetaKpi...
 │   ├─ tabla/      TablaDatos, Columna, AccionFila, celdas
 │   ├─ overlays/   Modal, ModalFormulario, Drawer, Confirmacion, Toast
 │   ├─ complejos/  EditorLineas, VistaMaestroDetalle, Wizard, PaletaComandos
 │   └─ estados/    EstadoVacio, EstadoError, Esqueleto
 ├─ infra/          Tareas, Navegador, Permisos, Errores, Atajos, Preferencias, Formato
 ├─ plantillas/     PantallaLista, PantallaTarjetas, PantallaMaestroDetalle, PantallaDocumento
 ├─ shell/          Shell, Sidebar, Topbar, Login, Inicio, MenuUsuario
 ├─ galeria/        GaleriaComponentes (solo desarrollo)
 └─ modulos/
     ├─ seguridad/      usuarios, roles
     ├─ catalogo/       categorías, productos, recetas
     ├─ inventario/     insumos, unidades, movimientos, mermas
     ├─ configuracion/  medios de pago
     ├─ terceros/       clientes, proveedores          (pendiente)
     ├─ compras/                                        (pendiente)
     ├─ caja/                                           (pendiente)
     ├─ ventas/         POS, historial, ticket          (pendiente)
     └─ reportes/                                       (pendiente)

src/main/resources/ui
 ├─ css/   tokens-claro.css, tokens-oscuro.css, base.css, componentes.css, utilidades.css
 ├─ fuentes/  Inter-Regular.ttf, Inter-Medium.ttf, Inter-SemiBold.ttf, Inter-Bold.ttf
 └─ img/   logo, ilustraciones de estado vacío, fondo del login
```

`PaginaMenu` se mueve a `ui.shell` (o se queda en `ui.comun.menu`) y se
le agrega: **ícono**, página **`INICIO`** visible para todos los roles y
**palabras clave** para la paleta de comandos.

`PantallaModulo` queda así:

``` java
public interface PantallaModulo {
    PaginaMenu pagina();
    Node vista();                       // antes: JComponent componente()
    default void alMostrar() {}         // cargar datos, refrescar permisos
    default void alOcultar() {}         // cancelar tareas pendientes
}
```

------------------------------------------------------------------------

# 6. Windows y Linux

## 6.1 Desarrollo (integrantes del equipo)

-   Requisito: **JDK 21** (Temurin recomendado). En Windows: instalador
    MSI de Temurin o `winget install EclipseAdoptium.Temurin.21.JDK`. En
    Linux: paquete de la distribución (`jdk21-openjdk` en Arch,
    `openjdk-21-jdk` en Ubuntu).
-   Ejecutar:
    -   Windows: `mvnw.cmd spring-boot:run`
    -   Linux: `./mvnw spring-boot:run`
-   En IntelliJ: ejecutar `Launcher` (no `DominaFxApp`).

## 6.2 Distribución: un jar por sistema operativo

**Decisión:** no se empaqueta Java dentro de la app (no se usa
`jpackage` ni instaladores con Java incluido), para que no pese de más.
Se entrega un **jar ejecutable** por sistema:

  Archivo                          Cómo se genera                     Requisito en la PC
  -------------------------------- ---------------------------------- -------------------------
  `domina-erp-windows.jar`         `./mvnw -Pwindows clean package`   Java 21 o superior
  `domina-erp-linux.jar`           `./mvnw -Plinux clean package`     Java 21 o superior

-   Cada jar lleva **solo** las partes nativas de JavaFX de su sistema
    (unos 20–25 MB), además de Spring, Hibernate y los drivers. No lleva
    Java.
-   Los dos jars se pueden generar **desde cualquier computadora** (Linux
    o Windows): el perfil solo cambia qué variante de JavaFX descarga
    Maven.
-   Junto al jar se entregan dos scripts de arranque:
    -   `ejecutar.bat` (Windows) y `ejecutar.sh` (Linux).
    -   Verifican que exista `java` y que su versión sea 21 o superior.
        Si no, muestran un mensaje claro: *"Se necesita Java 21 o
        superior. Versión encontrada: 17."* en vez del error técnico.
    -   Luego ejecutan `java -jar domina-erp-<so>.jar`.
-   Opcional: perfil `multiplataforma` que mete JavaFX de Windows **y**
    Linux en un solo jar (pesa unos 20–25 MB más). Solo si se quiere un
    único archivo para todo.

## 6.3 PC de la universidad

-   La app **necesita Java 21 o superior instalado** en esa PC.
-   **Antes de cada demo**, verificar en la PC: `java -version`.
    -   Si aparece 21 o más: copiar el jar y el script, y ejecutar.
    -   Si aparece una versión menor o no hay Java: pedir al laboratorio
        que instale Java 21 (Temurin) o presentar desde la laptop del
        equipo.
-   Recomendación: hacer esta verificación **la primera semana** de la
    migración, no el día de la sustentación.

## 6.4 Detalles que evitan errores entre sistemas

-   **Rutas:** siempre `Path.of(...)` o `System.getProperty("user.home")`.
    Nunca `"\\"` ni `"/"` concatenados a mano.
-   **Ruta de la BD H2:** hoy es `jdbc:h2:file:./data/domina_erp`
    (relativa a la carpeta desde donde se ejecuta). Con el jar, si se abre
    desde otra carpeta se crearía una BD vacía nueva. Ver tarea 0.7 del
    doc 09.
-   **Fuente:** Inter va dentro del jar y se carga con `Font.loadFont`
    al iniciar. No depender de Segoe UI ni de fuentes del sistema.
-   **Codificación:** archivos en UTF-8 (Java 21 ya usa UTF-8 por
    defecto). Probar tildes y "ñ" en ambos sistemas.
-   **Escalado HiDPI:** Windows lo hace solo. En Linux, si se ve pequeño:
    `-Dglass.gtk.uiScale=1.5` (se puede poner en `ejecutar.sh`).
-   **Linux:** JavaFX necesita GTK3 (viene con cualquier escritorio). En
    Wayland funciona vía XWayland.
-   **Atajos:** usar `KeyCombination.SHORTCUT_DOWN` (Ctrl en Windows y
    Linux, Cmd en Mac) en vez de `CONTROL_DOWN`.
-   **Impresión del ticket:** `javafx.print.PrinterJob` funciona en
    ambos (en Linux usa CUPS).

------------------------------------------------------------------------

# 7. Criterio de terminado de esta parte

-   `./mvnw spring-boot:run` y `mvnw.cmd spring-boot:run` abren el
    splash y luego el login, en Linux y en Windows.
-   `domina-erp-windows.jar` abre en Windows y `domina-erp-linux.jar`
    en Linux con `ejecutar.bat` / `ejecutar.sh`, y el script avisa
    claramente si el Java instalado es menor a 21.
-   Cerrar la ventana cierra Spring y la BD (no quedan procesos vivos).
-   `./mvnw test` sigue pasando (los tests de servicios no dependen de
    JavaFX).
