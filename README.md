# Domina ERP

ERP de escritorio para una cafetería: ventas en punto de venta, recetas que
descuentan insumos, inventario con kardex, compras a proveedores, caja con
arqueo, clientes y reportes, con control de acceso por roles.

![Inicio del ERP con indicadores del día](DOCUMENTACION/img/inicio.png)

| Punto de venta | Reporte de ventas |
|---|---|
| ![Punto de venta con una venta en curso](DOCUMENTACION/img/punto-de-venta.png) | ![Reporte de ventas con ganancia y margen](DOCUMENTACION/img/reporte-ventas.png) |

------------------------------------------------------------------------

## Integrantes

| Integrante | Usuario de demostración |
|---|---|
| Alva Alvarez, Camila Luciana | `camila` (ALMACEN) |
| Cipriano Gómez, Alison | `alison` (ADMINISTRADOR) |
| Cusquisiban Alcantara, Josue | `josue` (CAJERO) |
| Ibañez Araujo, Luis Piero | `luis` (COMPRAS) |

Curso: Sistemas Empresariales · Universidad Privada Antenor Orrego.

------------------------------------------------------------------------

## Módulos disponibles

| Módulo | Pantallas | Qué resuelve | Roles |
|---|---|---|---|
| Inicio | Panel del día | Vendido hoy, ventas de la semana, más vendidos, cajas abiertas, insumos por reponer | Todos |
| Ventas | Punto de Venta, Historial de Ventas | Venta con cálculo de total y vuelto, varios medios de pago, ticket; descuenta los insumos de la receta | Cajero, Administrador |
| Caja | Apertura y Cierre, Movimientos de Caja | Sesión de caja con monto inicial, ingresos/egresos y arqueo (esperado vs. contado) | Cajero, Administrador |
| Catálogo | Categorías, Productos y Variantes, Recetas | Productos preparados (con receta) o de reventa, tamaños y precios | Administrador (Cajero consulta) |
| Inventario | Insumos, Unidades de Medida, Movimientos, Mermas y Ajustes | Stock por insumo, costo promedio, kardex, alertas de bajo stock | Almacén, Administrador (Compras consulta insumos) |
| Compras | Proveedores, Compras | Compra en borrador o confirmada; al confirmar sube el stock y recalcula el costo promedio; comprobante adjunto | Compras, Administrador |
| Clientes | Clientes | Clientes persona o empresa, autocompletado por DNI/RUC (opcional) | Cajero, Administrador |
| Reportes | Ventas, Inventario, Compras | Ganancia y margen, ventas por día/hora/medio de pago, inventario valorizado; exportación a PDF y CSV | Administrador (Almacén y Compras ven el suyo) |
| Seguridad | Usuarios, Roles | Cuentas con contraseña cifrada (BCrypt) y un rol por usuario | Administrador |
| Configuración | Medios de Pago, Cajas | Efectivo, Yape, Plin, tarjeta; cajas del local | Administrador |

Los permisos se validan dos veces: el menú solo muestra lo que el rol puede
usar y cada Service vuelve a verificar el rol antes de operar.

------------------------------------------------------------------------

## Tecnologías y versiones

| Componente | Versión |
|---|---|
| JDK | 21 o superior |
| Maven | 3.9.16, incluido con el wrapper `mvnw` (no hay que instalarlo) |
| Spring Boot | 4.1.1 (Spring Framework 7.0.9), sin servidor web: solo inyección, transacciones y configuración |
| JavaFX | 23.0.2 (lo descarga Maven) |
| AtlantaFX | 2.1.0 (tema de la interfaz) e Ikonli 12.4.0 (íconos) |
| Persistencia | Spring Data JPA, Hibernate 7.4.5, Flyway 12.4.0 |
| Base de datos | H2 2.4.240 en archivo (por defecto) o PostgreSQL 14+ (driver 42.7.13) |
| Seguridad | Spring Security Crypto 7.1.1 (BCrypt) |
| Otros | Apache PDFBox 3.0.8 (PDF), Lombok 1.18.46, AWS SDK S3 2.57.13 (Cloudflare R2, opcional) |
| Pruebas | JUnit 6.0.3 sobre H2 en memoria |
| IDE | Cualquiera con soporte Maven; probado con IntelliJ IDEA |

Sistemas operativos: Windows y Linux.

------------------------------------------------------------------------

## Instalación paso a paso

1.  **Instalar Java 21 o superior** y comprobarlo con `java -version`.

    | Sistema | Comando |
    |---|---|
    | Windows | `winget install EclipseAdoptium.Temurin.21.JDK` (o el instalador de https://adoptium.net) |
    | Ubuntu | `sudo apt install openjdk-21-jdk` |
    | Arch | `sudo pacman -S jdk21-openjdk` |

2.  **Obtener el proyecto**: descomprimir el ZIP o clonar el repositorio.

    ```bash
    git clone https://github.com/J05U307/domina-erp.git
    cd domina-erp
    ```

3.  **Levantar la aplicación** desde la carpeta raíz (donde está `mvnw`). La
    primera vez Maven descarga las dependencias.

    | Sistema | Comando |
    |---|---|
    | Linux | `./mvnw spring-boot:run` |
    | Windows PowerShell | `.\mvnw.cmd spring-boot:run` |
    | Windows CMD | `mvnw.cmd spring-boot:run` |

4.  **Crear el administrador.** Con la base vacía aparece la pantalla
    **Configuración inicial**: registrar nombres, apellidos, usuario y
    contraseña. Al guardar pasa al login. El sistema no trae ningún usuario
    ni contraseña de fábrica.

5.  **Cargar los datos de prueba** (opcional, recomendado para la
    demostración). Cerrar la aplicación y ejecutar:

    | Sistema | Comando |
    |---|---|
    | Linux | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--datos-demo` |
    | Windows PowerShell | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo"` |
    | Windows CMD | `mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo"` |

    Crea una cafetería de ejemplo pasando por las mismas reglas de negocio
    del sistema: 4 usuarios, 7 categorías, 31 insumos, 25 productos con
    recetas, 6 proveedores, 16 clientes, unas 45 compras, 30 días de ventas
    con sus sesiones de caja, mermas, ajustes y alertas de stock. Las fechas
    se calculan desde el día en que se ejecuta. Muestra un resumen y se
    cierra sin abrir ventanas.

    -   Si la base ya tiene productos, insumos, compras o ventas no carga
        nada; `--forzar` agrega solo lo que falta y nunca borra (con Maven:
        `"-Dspring-boot.run.arguments=--datos-demo --forzar"`).
    -   Códigos de salida: 0 cargado, 1 error, 2 falta el administrador,
        3 ya había datos.
    -   Detalle: `DOCUMENTACION/Scripts/README.md`.

6.  **Volver a levantar la aplicación** (paso 3) e ingresar con alguno de
    los usuarios de demostración.

------------------------------------------------------------------------

## Usuarios de demostración

Solo existen después del paso 5. Son credenciales de prueba, no reales.

| Usuario | Contraseña | Rol |
|---|---|---|
| (el de la configuración inicial) | (la elegida) | ADMINISTRADOR |
| `alison` | `alison123` | ADMINISTRADOR |
| `josue` | `josue123` | CAJERO |
| `luis` | `luis123` | COMPRAS |
| `camila` | `camila123` | ALMACEN |

------------------------------------------------------------------------

## Base de datos y conexión

**H2 (por defecto, no requiere configuración).** La base vive fuera del
proyecto, en la carpeta `.domina-erp` del usuario (Linux:
`/home/<usuario>/.domina-erp`; Windows: `C:\Users\<usuario>\.domina-erp`).
Ahí también quedan los comprobantes adjuntos (`archivos/`) y la venta en
curso del punto de venta (`pos/`). Para usar otra carpeta se agrega
`--domina.datos=/ruta` a los argumentos.

**Esquema.** Flyway crea las 21 tablas, claves, restricciones, índices y
datos base (roles, unidades de medida, caja principal y medios de pago) al
primer arranque, desde una única migración por motor:
`src/main/resources/db/migration/{h2,postgresql}/V1__esquema_inicial.sql`.
No hay que ejecutar scripts a mano. La carpeta [`database/`](database/)
tiene copias de esos scripts para revisarlos o aplicarlos fuera de la app.

**PostgreSQL (opcional).** Crear la base y arrancar con el perfil
`postgresql`:

```bash
createdb domina_erp
export DOMINA_DB_PASSWORD='...'   # obligatoria
# opcionales: DOMINA_DB_HOST (localhost), DOMINA_DB_PORT (5432),
#             DOMINA_DB_NAME (domina_erp), DOMINA_DB_USER (domina)
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgresql
```

Guía completa: `DOCUMENTACION/Guia_postgresql.md`.

**Empezar de cero.** Cerrar la aplicación y borrar la carpeta de datos (no
toca el código). Al volver a levantar se aplica la migración y aparece la
Configuración inicial.

| Sistema | Comando |
|---|---|
| Linux | `rm -rf ~/.domina-erp` |
| Windows PowerShell | `Remove-Item -Recurse -Force "$env:USERPROFILE\.domina-erp"` |
| Windows CMD | `rmdir /s /q "%USERPROFILE%\.domina-erp"` |

------------------------------------------------------------------------

## Ejecución

| Qué | Linux | Windows (PowerShell) |
|---|---|---|
| Aplicación | `./mvnw spring-boot:run` | `.\mvnw.cmd spring-boot:run` |
| Pruebas automáticas | `./mvnw test` | `.\mvnw.cmd test` |
| Galería de componentes | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--galeria` | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--galeria"` |
| Jar de entrega | `./mvnw -Plinux clean package` | `.\mvnw.cmd -Pwindows clean package` |

-   **Clase principal:** `com.domina.erp.ui.app.Launcher`. Desde el IDE
    también sirve `com.domina.erp.DominaErpApplication`, que delega en ella.
    No ejecutar `DominaFxApp` directamente.
-   **Jar:** el comando genera `target/domina-erp-linux.jar` o
    `target/domina-erp-windows.jar`, que se ejecuta con
    `java -jar <jar>` o con los scripts de `distribucion/`
    (`ejecutar.sh`, `ejecutar.bat`), que antes verifican la versión de Java.

Configuración opcional (la app funciona sin ella): consulta de DNI/RUC con
Factiliza y almacenamiento de comprobantes en Cloudflare R2. Se define con
variables de entorno o en `config/local.properties` (plantilla:
`config/local.properties.example`); ver `DOCUMENTACION/Guia_ejecucion.md`.

------------------------------------------------------------------------

## Organización del código

Arquitectura por capas dentro de cada módulo:
**UI (JavaFX) → Controller → Service → Repository → Entity**. La interfaz
solo usa DTO; las reglas de negocio, los permisos y las transacciones
(`@Transactional`) están en los Service.

```
src/main/java/com/domina/erp
├── DominaErpApplication     configuración de Spring Boot
├── seguridad                usuarios, roles, inicio de sesión
├── instalacion              configuración inicial (primer administrador)
├── catalogo                 categorías, productos, variantes, recetas
├── inventario               unidades, insumos, movimientos, mermas y ajustes
├── terceros                 clientes, proveedores y consulta DNI/RUC
├── compras                  compras y confirmación con entrada de inventario
├── caja                     cajas, sesiones, movimientos y arqueo
├── ventas                   ventas, pagos, ticket
├── reportes                 reportes de ventas, inventario y compras
├── configuracion            medios de pago
├── demo                     cargador de datos de prueba (--datos-demo)
├── shared                   excepciones, sesión, validación, archivos adjuntos
└── ui
    ├── app                  arranque de JavaFX (Launcher)
    ├── shell                login, menú lateral, barra superior
    ├── modulos              pantallas de cada módulo
    ├── componentes          componentes reutilizables (tablas, formularios, modales)
    ├── plantillas, tema     plantillas de pantalla y sistema de diseño
    └── infra, galeria       exportación PDF/CSV y galería de componentes
```

Cada módulo de negocio tiene los subpaquetes `controller`, `dto`, `entity`,
`repository` y `service`.

| Carpeta | Contenido |
|---|---|
| `src/main/resources` | `application*.properties`, migraciones Flyway, estilos e imágenes de la UI |
| `src/test` | Pruebas automáticas de los Service y componentes |
| `database/` | Scripts de creación de la base (H2 y PostgreSQL) |
| `DOCUMENTACION/` | Casos de uso, modelos de datos, arquitectura, guías e imágenes |
| `distribucion/` | Scripts para ejecutar el jar en Windows y Linux |
| `pom.xml` | Dependencias y perfiles de empaquetado |

------------------------------------------------------------------------

## Limitaciones

-   No emite comprobantes electrónicos ante SUNAT: el ticket es interno.
-   Una venta o compra confirmada no se anula ni se edita.
-   Cada usuario tiene un solo rol.
-   Con H2, la base es de un solo equipo y no se puede abrir la aplicación
    dos veces a la vez. Para varias cajas en red se usa PostgreSQL.
-   La consulta de DNI/RUC necesita un token de Factiliza; sin él, los datos
    se escriben a mano.

------------------------------------------------------------------------

## Repositorio y documentación

-   Repositorio: https://github.com/J05U307/domina-erp
-   Guía de ejecución y problemas comunes: `DOCUMENTACION/Guia_ejecucion.md`
-   Base de datos en PostgreSQL: `DOCUMENTACION/Guia_postgresql.md`
-   Casos de uso, modelos y arquitectura: `DOCUMENTACION/`
-   Informe final: `DOCUMENTACION/informe/informe.md`. Se convierte a Word y
    PDF con `DOCUMENTACION/informe/generar_word.py` (instrucciones al inicio
    del script; el PDF necesita ONLYOFFICE).
