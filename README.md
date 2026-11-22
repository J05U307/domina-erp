# Domina ERP — Café de Especialidad

ERP de escritorio (Java 21 + JavaFX + Spring Boot, H2 hoy y PostgreSQL más
adelante). Instalación, ejecución y entrega: `DOCUMENTACION/Guia_ejecucion.md`.

-   Ejecutar: `./mvnw spring-boot:run` (Windows: `.\mvnw.cmd spring-boot:run`).
-   Pruebas: `./mvnw test`.
-   Reglas para agentes: `DOCUMENTACION/12_plan_frontend_javafx/CONTEXTO_AGENTES.md`.

## Datos de prueba

Carga una cafetería de ejemplo (categorías, insumos, productos con recetas,
proveedores, clientes, ~45 días de compras, 30 días de ventas con caja,
mermas y alertas de stock) a través de los Services, muestra un resumen y
**se cierra sin abrir ventanas**.

**Requisitos:** haber abierto la app y creado el **administrador** en la
pantalla "Configuración inicial", y tener la app **cerrada**.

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

| Usuario | Contraseña | Rol |
|---|---|---|
| (el de la configuración inicial) | (la elegida) | ADMINISTRADOR |
| `josue` | `josue123` | CAJERO |
| `luis` | `luis123` | COMPRAS |
| `alison` | `alison123` | ADMINISTRADOR |
| `camila` | `camila123` | ALMACEN |

Detalle (qué carga, fechas, caja): `DOCUMENTACION/Scripts/README.md`.
