# Guía para la presentación final (PPT)

Guía para quien arme las diapositivas de la sustentación final. Resume lo
que pide la rúbrica, qué se puede reutilizar de la PPT de la semana 7, qué
hay que cambiar y de dónde sacar el material. **Todo el material ya está en
el repositorio**: no hace falta tomar capturas nuevas.

-   Nombre del archivo a entregar: `NRC4990_NombreERP_Presentacion.pptx`
-   Fuente de textos y datos: [`DOCUMENTACION/informe/informe.md`](../informe/informe.md)
    (el mismo contenido del informe en Word, ya revisado).
-   Imágenes: [`DOCUMENTACION/img/`](../img/).

------------------------------------------------------------------------

## 1. Qué pide la rúbrica

**Contenido mínimo de la PPT:**

1.  Portada: nombre del ERP, integrantes, asignatura y docente.
2.  Contexto de la empresa.
3.  Sistema ERP y módulos, y su relación con CRM, SCM u otros.
4.  **Al menos dos procesos** de negocio con: áreas, módulos, entradas,
    procesamiento, resultados, reglas de negocio y aporte a la toma de
    decisiones.
5.  **Demostración en vivo**: módulos integrados, seguridad, validaciones y
    persistencia.

**Criterios de nota (4 puntos cada uno):**

| Criterio | Qué debe verse en la PPT |
|---|---|
| 1. Contexto, problema y justificación | Empresa, problema concreto y por qué un ERP |
| 2. Metodología XP | Roles, iteraciones, historias de usuario, pruebas, evidencias |
| 3. Procesos y flujo de información | Procesos automatizados, reglas y aporte a decisiones |
| 4. Funcionamiento e integración | Módulos conectados, persistencia, validaciones, acceso por rol |
| 5. Sustentación técnica y pruebas | Arquitectura, base de datos, pruebas y entregables |

------------------------------------------------------------------------

## 2. Qué sirve de la PPT de la semana 7

| Lámina (semana 7) | Qué hacer | Motivo |
|---|---|---|
| 1. Portada | **Reutilizar** | Solo revisar el título: el sistema ahora se llama **Domina ERP** |
| 2. ¿Dónde se aplicará el sistema? | **Reutilizar** | El contexto de la empresa no cambió |
| 3. Problema identificado | **Reutilizar** | El problema sigue igual |
| 4. Tipo de sistema empresarial | **Actualizar** | Decía "incorporar progresivamente ventas, compras y caja": ya están hechas |
| 5. Metodología ágil (XP) | **Actualizar** | Decía "etapas 0 a 6" y "62 pruebas" |
| 6. Historias de usuario | **Actualizar** | Eran 15 (HU-07, HU-10) y las capturas son de la interfaz vieja |
| 7. Evidencia de diseño: arquitectura | **Actualizar** | Dice "Java Swing" |
| 8. Diseño del sistema: capas | **Actualizar** | Dice "Java Swing" y "H2 (inicial)"; el árbol muestra 6 módulos |
| 9, 10, 11. Evidencias 1, 2 y 3 | **Reemplazar** | Todas las capturas son de Swing, con "Punto de Venta pendiente" y el usuario `admin`, que ya no existe |
| 12. ¡Gracias! | **Reutilizar** | — |

------------------------------------------------------------------------

## 3. Qué cambió en el sistema (para no repetir datos viejos)

| Tema | Semana 7 | Versión final |
|---|---|---|
| Interfaz | Java Swing | **JavaFX 23 + AtlantaFX**, tema claro y oscuro |
| Módulos operativos | Seguridad, catálogos, productos, recetas, inventario | Además: **clientes, proveedores, compras, caja, ventas (POS y ticket), reportes, inicio por rol, configuración inicial** |
| Historias de usuario | 15 (10 hechas, 5 pendientes) | **56, todas implementadas** (9 módulos) |
| Iteraciones | Etapas 0 a 6 | **15 iteraciones**, del 06/10/2026 al 06/12/2026 |
| Pruebas automatizadas | 62 | **631, sin fallos** (109 clases) |
| Usuario inicial | `admin` / `admin123` | **No hay usuario de fábrica**: el primer administrador se crea en "Configuración inicial" |
| Base de datos | H2; PostgreSQL "previsto" | H2 por defecto y **PostgreSQL verificado**; 21 tablas en **una sola migración** |
| Tipo de sistema | ERP con enfoque TPS | ERP con núcleo **TPS**, **CRM básico** (clientes) y **SCM básico** (proveedores y compras) |
| Datos de prueba | Script SQL manual | Comando `--datos-demo`: 30 días de ventas, compras, caja y alertas |

------------------------------------------------------------------------

## 4. Material disponible

Todas las imágenes están en `DOCUMENTACION/img/`. Son de la versión final,
tomadas con los datos de prueba.

**Diagramas**

| Archivo | Para qué lámina |
|---|---|
| `proceso-ventas.png` | Proceso de ventas |
| `proceso-compras.png` | Proceso de compras |
| `integracion-modulos.png` | Integración y flujo de información |
| `arquitectura.png` | Arquitectura por capas |
| `modelo-entidad-relacion.png` | Base de datos |

**Capturas**

| Archivo | Qué muestra |
|---|---|
| `login.jpg` | Inicio de sesión |
| `configuracion-inicial.jpg` | Creación del primer administrador (sin usuario de fábrica) |
| `inicio.png` | Inicio del administrador: indicadores y alertas |
| `inicio-cajero.png` | Inicio del cajero: menú reducido por rol |
| `punto-de-venta.png` | Punto de venta con una venta en curso |
| `cobro.jpg` | Cobro en efectivo con vuelto |
| `ticket.jpg` | Ticket de la venta |
| `venta-en-curso.jpg` | Recuperación de una venta sin cobrar |
| `stock-insuficiente.jpg` | Validación: venta rechazada por falta de stock |
| `historial-ventas.png` | Historial de ventas |
| `caja.png` | Caja abierta con efectivo esperado |
| `receta.jpg` | Receta de una bebida |
| `insumos.png` | Insumos con bajo stock |
| `kardex.png` | Movimientos de inventario |
| `compras.png` | Compras (borrador y confirmadas) |
| `reporte-ventas.png` | Reporte de ventas: ganancia y margen |
| `reporte-inventario.png` | Reporte de inventario valorizado |
| `reporte-compras.png` | Reporte de compras por proveedor |
| `usuarios.png` | Usuarios y roles |
| `permisos-rol.jpg` | Permisos del rol cajero |

**Textos y tablas** (en `DOCUMENTACION/informe/informe.md`)

| Sección del informe | Para qué lámina |
|---|---|
| 2. Contexto (tablas 2 y 3) | Contexto y áreas |
| 3. Sistemas empresariales (tablas 4 y 5) | ERP, TPS, CRM, SCM |
| 4.3 Iteraciones (tabla 8) | Línea de tiempo XP |
| 4.4 y 4.5 Historias de usuario | Resumen y 1 o 2 historias detalladas |
| 5.2 y 5.3 (tablas 11 y 12) | Procesos: entradas, procesamiento, resultados, reglas, decisiones |
| 9. Integración (tabla 19) | Flujo de información entre módulos |
| 11.2 Matriz de permisos (tabla 20) | Seguridad por rol |
| 11.3 Validaciones (tabla 21) | Validaciones |
| 12. Pruebas (tablas 22 y 23) | Pruebas automatizadas y funcionales |

------------------------------------------------------------------------

## 5. Estructura sugerida (unas 16 láminas)

1.  **Portada**: Domina ERP, integrantes, curso, docente.
2.  **Contexto de la empresa** (se reutiliza).
3.  **Problema y justificación** (se reutiliza y se agrega por qué un ERP).
4.  **Domina ERP y sus módulos**: los 10 módulos y la relación ERP / TPS /
    CRM / SCM.
5.  **Metodología XP**: roles, prácticas y línea de iteraciones con fechas.
6.  **Historias de usuario**: 56 por módulo y 1 o 2 detalladas (por ejemplo,
    VEN-02 cobrar o COM-03 confirmar compra).
7.  **Proceso de ventas**: `proceso-ventas.png` y un resumen de la tabla 11.
8.  **Proceso de compras**: `proceso-compras.png`, resumen de la tabla 12 y
    la fórmula del costo promedio.
9.  **Integración y flujo de información**: `integracion-modulos.png`. Mensaje
    clave: *una venta actualiza stock, caja y reportes en una sola
    transacción; si algo falla, no se guarda nada*.
10. **Arquitectura**: `arquitectura.png` (JavaFX → Controller → Service →
    Repository → Entity → H2/PostgreSQL).
11. **Base de datos**: `modelo-entidad-relacion.png`, 21 tablas, una sola
    migración, H2 o PostgreSQL.
12. **Seguridad y validaciones**: 4 roles, matriz de permisos,
    `permisos-rol.jpg` y `stock-insuficiente.jpg`.
13. **Reportes y toma de decisiones**: `reporte-ventas.png` y
    `reporte-inventario.png`.
14. **Pruebas**: 631 automatizadas sin fallos y las pruebas funcionales.
15. **Demostración en vivo** (ver sección 6).
16. **Conclusiones / ¡Gracias!**

Cada proceso (láminas 7 y 8) debe mencionar explícitamente las **áreas, los
módulos, las entradas, el procesamiento, los resultados, las reglas de
negocio y el aporte a las decisiones**, porque la rúbrica lo pide así.

------------------------------------------------------------------------

## 6. Guion de la demostración en vivo

Antes de presentar: cargar los datos de prueba **el mismo día** (las fechas
se calculan desde el día de la carga). Ver el `README.md`, paso 5.

1.  Entrar como `josue` / `josue123` (cajero): el menú solo muestra sus
    módulos → **seguridad por rol**.
2.  Punto de venta: agregar productos, cobrar con efectivo (F2) y mostrar el
    vuelto y el ticket.
3.  Agregar un **Iced latte de avellana** y cobrar: el sistema rechaza la
    venta por falta de jarabe de avellana → **validación**.
4.  Cerrar sesión y entrar como `alison` / `alison123` (administradora):
    mostrar la venta en el kardex (`SALIDA_VENTA`), en el efectivo esperado
    de la caja y en el reporte de ventas → **integración y persistencia**.
5.  Compras: confirmar una compra en borrador y ver que sube el stock del
    insumo → **proceso de compras**.
