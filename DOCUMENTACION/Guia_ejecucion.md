# Guía de ejecución — Domina ERP

Aplicación de escritorio en **Java 21 + JavaFX 23** (doc 12). Corre igual
en **Windows** y **Linux**.

------------------------------------------------------------------------

## 1. Instalar Java 21 (JDK para desarrollar)

  Sistema   Comando
  --------- ------------------------------------------------------------
  Windows   `winget install EclipseAdoptium.Temurin.21.JDK` (o el MSI de https://adoptium.net)
  Arch      `sudo pacman -S jdk21-openjdk`
  Ubuntu    `sudo apt install openjdk-21-jdk`

Comprobar con `java -version` (debe decir 21 o más). JavaFX **no** se
instala: lo descarga Maven.

## 2. Ejecutar en desarrollo

-   Linux: `./mvnw spring-boot:run`
-   Windows: `mvnw.cmd spring-boot:run`
-   Galería de componentes: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--galeria`
-   Datos de prueba: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--datos-demo`
    (ver "Datos de prueba" abajo)
-   Pruebas: `./mvnw test`

**IntelliJ:** ejecutar la clase `com.domina.erp.ui.app.Launcher` (o
`DominaErpApplication`, que delega en ella). **No** ejecutar
`DominaFxApp` directamente.

## 3. Generar los jars de entrega

Desde cualquier computadora (Linux o Windows):

``` bash
./mvnw -Pwindows clean package   # target/domina-erp-windows.jar
./mvnw -Plinux clean package     # target/domina-erp-linux.jar
```

Entregar cada jar junto con su script de `distribucion/`:
`ejecutar.bat` (Windows) o `ejecutar.sh` (Linux) y `LEEME.txt`. Los
scripts verifican que haya Java 21+ y, si no, muestran un mensaje claro.

Opcional: `./mvnw -Pmultiplataforma clean package` genera un solo
`domina-erp.jar` con JavaFX de Windows y Linux (unos 20 MB más).

## 4. Base de datos

-   H2 en archivo, en `~/.domina-erp/domina_erp.mv.db`
    (Windows: `C:\Users\<usuario>\.domina-erp\`).
-   Otra carpeta: `--domina.datos=/ruta/carpeta`.
-   Antes la BD estaba en `./data/`. Para conservar esos datos, copiar
    `data/domina_erp.mv.db` a `~/.domina-erp/`.
-   **No hay usuario por defecto.** Ver "Primer arranque" abajo.

## Primer arranque: configuración inicial

El ERP no trae ningún usuario ni contraseña de fábrica. La primera vez que
se abre (o siempre que no exista ningún usuario **activo** con rol
ADMINISTRADOR), en lugar del login aparece la pantalla **"Configuración
inicial"**:

1.  Escribir nombres, apellidos, usuario, contraseña (mínimo 6
    caracteres) y su confirmación. Enter guarda.
2.  Al guardar se muestra "Administrador creado" y se pasa al **login** con
    el usuario ya escrito (no se inicia sesión sola): ingresar con la
    contraseña elegida.
3.  En los arranques siguientes sale directo el login. Los demás usuarios
    (cajeros, compras, almacén) los crea ese administrador en
    **Seguridad → Usuarios**.

Con varias cajas contra la misma BD (Supabase), solo la primera que guarde
crea el administrador; si otra PC lo intenta a la vez recibe "El sistema ya
tiene un administrador" y pasa al login.

Bases de datos antiguas: hasta la migración V4 la app creaba un usuario de
desarrollo `admin`. La migración **V5** lo borra si nunca se usó; si ya
tiene ventas, compras, sesiones de caja o movimientos, se conserva para no
perder el historial (desactivarlo o cambiarle la clave desde Usuarios). Si
se perdió el acceso de todos los administradores, basta con dejarlos
inactivos en la BD para que la app vuelva a mostrar la configuración
inicial.

La Galería de componentes (`--galeria`) no necesita usuarios: usa una
sesión simulada en memoria.

## Datos de prueba (`--datos-demo`)

Carga una cafetería de ejemplo completa (categorías, 31 insumos, 25
productos con recetas, proveedores, clientes, ~45 días de compras, 30 días
de ventas con sus sesiones de caja, mermas y alertas de stock) **a través
de los Services**, imprime un resumen y **se cierra sin abrir ventanas**.

Requisitos: el administrador ya creado en la configuración inicial (si no,
avisa "Primero abre la aplicación y crea el administrador" y sale con
código 2), la app **cerrada** y la BD sin productos, insumos, compras ni
ventas (si los hay, no carga nada y sale con código 3).

  Sistema / forma            Comando
  -------------------------- ---------------------------------------------------------------------------
  Linux, Maven               `./mvnw spring-boot:run -Dspring-boot.run.arguments=--datos-demo`
  Windows PowerShell, Maven  `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo"`
  Windows CMD, Maven         `mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo"`
  Linux, entrega             `./ejecutar.sh --datos-demo` (o `java -jar domina-erp-linux.jar --datos-demo`)
  Windows PowerShell, jar    `.\ejecutar.bat --datos-demo` (o `java -jar domina-erp-windows.jar --datos-demo`)
  Windows CMD, jar           `ejecutar.bat --datos-demo` (o `java -jar domina-erp-windows.jar --datos-demo`)

-   `--forzar`: si ya hay datos, agrega solo lo que falta y **nunca borra**
    (las ventas y compras solo se generan si aún no hay ninguna). En Maven
    van juntas entre comillas:
    `./mvnw spring-boot:run "-Dspring-boot.run.arguments=--datos-demo --forzar"`
    (Windows: `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo --forzar"`).
-   Otra carpeta de datos: agregar `--domina.datos=/ruta` dentro de las
    mismas comillas.
-   La caja elegida en esta PC no cambia; hoy queda abierta "Caja principal".

  Usuario                       Contraseña     Rol
  ----------------------------- -------------- ---------------
  (el de la configuración)      (la elegida)   ADMINISTRADOR
  `josue`                       `josue123`     CAJERO
  `luis`                        `luis123`      COMPRAS
  `alison`                      `alison123`    ADMINISTRADOR
  `camila`                      `camila123`    ALMACEN

Detalle de lo que carga, `--forzar` y cómo se manejan fechas y caja:
`DOCUMENTACION/Scripts/README.md`.

## Consulta RENIEC/SUNAT (Factiliza)

Opcional: autocompleta clientes y proveedores por DNI o RUC. Sin token la
app funciona igual (todo a mano) y el botón de búsqueda queda desactivado.

-   Variable de entorno: `export FACTILIZA_TOKEN=...` (Linux) o
    `setx FACTILIZA_TOKEN "..."` (Windows, abrir una terminal nueva) y
    ejecutar normalmente.
-   Archivo local: copiar `config/local.properties.example` a
    `config/local.properties` (en la carpeta desde la que se ejecuta la app;
    en la entrega, junto al jar) y descomentar
    `domina.consulta.factiliza.token=...`. Ese archivo está en `.gitignore`.
-   Opcionales: `domina.consulta.factiliza.timeout=5s`,
    `domina.consulta.cache-minutos=60` (0 desactiva la caché).
-   Al arrancar, el log indica `Consulta RENIEC/SUNAT no configurada` o
    `activa`. El token nunca se escribe en el log ni se sube a Git.

## Archivos adjuntos (comprobantes)

Las fotos y PDF que se adjuntan (p. ej. la factura de una compra) se
guardan en `~/.domina-erp/archivos/` (o `domina.archivos.carpeta`); la BD
solo guarda su clave. Se aceptan PDF, PNG y JPG de hasta 10 MB
(`domina.archivos.tamano-maximo=10MB`).

-   No hay que configurar nada para trabajar en una sola PC.
-   Cuando la BD pase a Supabase con varias cajas, los archivos irán a
    **Cloudflare R2**: definir `DOMINA_ARCHIVOS_ALMACEN=r2`, `R2_ACCOUNT_ID`,
    `R2_ACCESS_KEY_ID`, `R2_SECRET_ACCESS_KEY` y `R2_BUCKET` como variables
    de entorno o en `config/local.properties` (ver el `.example`). Si
    falta alguna, el log lo indica y se sigue usando la carpeta local.
    Detalles en `Guia_postgresql.md` §5.
-   Las llaves de R2 nunca se escriben en el log ni se suben a Git.

## 5. PC de la universidad

Antes de cada demo, abrir una terminal y ejecutar `java -version`.

-   21 o más: copiar la carpeta de entrega y ejecutar el script.
-   Menor o sin Java: pedir que instalen Temurin 21 o presentar desde una
    laptop del equipo.

  Fecha        PC / laboratorio   `java -version`   Resultado
  ------------ ------------------ ----------------- -----------
  (pendiente)

## 6. Problemas comunes

  Problema                                     Solución
  -------------------------------------------- --------------------------------------------------
  "JavaFX runtime components are missing"      Se ejecutó la clase equivocada: usar `Launcher` o el jar
  "La base de datos está en uso"               Ya hay otra ventana de Domina ERP abierta
  Letra pequeña en Linux (HiDPI)               Agregar `-Dglass.gtk.uiScale=1.5` (en `ejecutar.sh`)
  Aviso "Unsupported JavaFX configuration"     Normal al correr por classpath; no afecta
  "Se necesita Java 21 o superior"             Instalar Java 21 (sección 1)
