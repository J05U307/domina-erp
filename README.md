# Domina ERP — Café de Especialidad

ERP de escritorio (Java 21 + JavaFX + Spring Boot, H2 hoy y PostgreSQL más
adelante). Guía completa de instalación, ejecución y entrega:
`DOCUMENTACION/Guia_ejecucion.md`. Reglas para agentes:
`DOCUMENTACION/12_plan_frontend_javafx/CONTEXTO_AGENTES.md`.

**Requisito:** Java **21 o superior** (`java -version`). Todos los comandos se
ejecutan desde la **carpeta raíz del proyecto** (donde está `mvnw`).

------------------------------------------------------------------------

## 1. Levantar la aplicación

| Sistema | Comando |
|---|---|
| Linux | `./mvnw spring-boot:run` |
| Windows PowerShell | `.\mvnw.cmd spring-boot:run` |
| Windows CMD | `mvnw.cmd spring-boot:run` |

**Primer arranque:** si la base de datos está vacía (no existe ningún
administrador), en lugar del login aparece **"Configuración inicial"** para
crear el primer administrador. Al guardar pasa al login. Las siguientes veces
sale directo el login.

------------------------------------------------------------------------

## 2. Cargar los datos de prueba

Carga una cafetería de ejemplo (categorías, insumos, productos con recetas,
proveedores, clientes, ~45 días de compras, 30 días de ventas con caja,
mermas y alertas de stock) a través de los Services, muestra un resumen y
**se cierra sin abrir ventanas**.

**Antes:** haber levantado la app una vez, creado el **administrador** en
"Configuración inicial" y tener la app **cerrada**.

| Sistema | Con Maven (raíz del proyecto) | Con el jar (carpeta de la entrega) |
|---|---|---|
| Linux | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--datos-demo` | `./ejecutar.sh --datos-demo` o `java -jar domina-erp-linux.jar --datos-demo` |
| Windows PowerShell | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo"` | `.\ejecutar.bat --datos-demo` o `java -jar domina-erp-windows.jar --datos-demo` |
| Windows CMD | `mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo"` | `ejecutar.bat --datos-demo` o `java -jar domina-erp-windows.jar --datos-demo` |

-   Si la BD ya tiene productos, insumos, compras o ventas, **no carga nada**.
    `--forzar` agrega solo lo que falta y **nunca borra** (compras y ventas
    solo se generan si aún no hay ninguna). Con Maven va en las mismas
    comillas: `"-Dspring-boot.run.arguments=--datos-demo --forzar"`; con el jar,
    al final: `--datos-demo --forzar`.
-   Otra carpeta de BD: agregar `--domina.datos=/ruta` (igual que `--forzar`).
-   Códigos de salida: 0 cargado, 1 error, 2 falta el administrador, 3 ya había datos.

**Usuarios** (usuario = nombre en minúsculas; contraseña = usuario + `123`):

| Usuario | Contraseña | Rol |
|---|---|---|
| (el de la configuración inicial) | (la elegida) | ADMINISTRADOR |
| `alison` | `alison123` | ADMINISTRADOR |
| `josue` | `josue123` | CAJERO |
| `luis` | `luis123` | COMPRAS |
| `camila` | `camila123` | ALMACEN |

Detalle (qué carga, fechas, caja): `DOCUMENTACION/Scripts/README.md`.

------------------------------------------------------------------------

## 3. Borrar la base de datos (empezar de cero)

Los datos viven **fuera del proyecto**, en la carpeta oculta `.domina-erp`
de tu carpeta personal (Linux: `/home/<usuario>/.domina-erp`; Windows:
`C:\Users\<usuario>\.domina-erp`). Contiene la base H2 (`domina_erp.mv.db`),
los comprobantes adjuntos (`archivos/`) y la venta en curso del POS (`pos/`).
**Borrarla no toca el código.** Cierra la app antes.

| Sistema | Borrar todo (BD + adjuntos) | Borrar solo la BD |
|---|---|---|
| Linux | `rm -rf ~/.domina-erp` | `rm -f ~/.domina-erp/domina_erp.mv.db` |
| Windows PowerShell | `Remove-Item -Recurse -Force "$env:USERPROFILE\.domina-erp"` | `Remove-Item -Force "$env:USERPROFILE\.domina-erp\domina_erp.mv.db"` |
| Windows CMD | `rmdir /s /q "%USERPROFILE%\.domina-erp"` | `del /q "%USERPROFILE%\.domina-erp\domina_erp.mv.db"` |

Ver qué hay antes de borrar: `ls -la ~/.domina-erp` (Linux) o
`dir "%USERPROFILE%\.domina-erp"` (Windows).

Al volver a levantar la app se crea la carpeta, se aplican las migraciones y
aparece la "Configuración inicial". La caja elegida por esta PC se guarda
aparte (preferencias del sistema); si esa caja no existe en la BD nueva, la
app pide elegirla otra vez.

------------------------------------------------------------------------

## 4. Otros comandos

| Qué | Linux | Windows (PowerShell) |
|---|---|---|
| Pruebas | `./mvnw test` | `.\mvnw.cmd test` |
| Galería de componentes | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--galeria` | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--galeria"` |
