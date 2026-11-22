# 08 · Pendientes del sistema

Todo lo que falta para terminar Domina ERP, según el doc 9 (orden de
implementación) y el doc 10 (estado). Las etapas pendientes **se
construyen directamente con la UI nueva en JavaFX**; nunca en Swing.

Para el detalle de reglas, tablas y métodos de cada etapa, ver la
columna "Qué consultar" de cada etapa en el **doc 9**. Para el diseño de
sus pantallas, ver el **doc 07 §8** y para sus tablas el **doc 06 §4.2**.

------------------------------------------------------------------------

# 1. Estado general

  Etapa   Contenido                                  Backend       UI
  ------- ------------------------------------------ ------------- --------------------------------
  0       Proyecto y arranque                        Hecho         Reescribir (arranque JavaFX)
  1       Base técnica compartida                    Hecho         Reescribir (infraestructura UI)
  2       Seguridad (CU-01, CU-02)                   Hecho         Reescribir: Login, Usuarios, Roles
  3       Catálogos base                             Hecho         Reescribir: Categorías, Unidades, Medios de pago
  4       Insumos (CU-04)                            Hecho         Reescribir: Insumos
  5       Productos, variantes, recetas (CU-03, CU-05) Hecho       Reescribir: Productos, Recetas
  6       Inventario (CU-13, CU-14, CU-15)           Hecho         Reescribir: Movimientos, Mermas y ajustes
  **7**   Clientes y proveedores (CU-16, CU-11)      **Pendiente** **Pendiente**
  **8**   Compras (CU-12)                            **Pendiente** **Pendiente**
  **9**   Caja (CU-09, CU-10)                        **Pendiente** **Pendiente**
  **10**  Ventas (CU-06, CU-07, CU-08)               **Pendiente** **Pendiente**
  **11**  Reportes (CU-17, CU-18)                    **Pendiente** **Pendiente**
  **12**  Pruebas integrales con H2                  **Pendiente** —
  **13**  Migración a PostgreSQL                     **Pendiente** —

------------------------------------------------------------------------

# 2. Detalle de lo pendiente

## Etapa 7 — Clientes y proveedores

-   Backend: entidades `Cliente` y `Proveedor`, repositorios, DTOs,
    Services y Controllers con filtros (`buscar`, `estado`,
    `numeroDocumento`) y paginación (para búsqueda en vivo).
-   UI: `PantallaLista` para ambos; modal con PERSONA/EMPRESA.
-   Terminado cuando: PERSONA exige nombres y apellidos; EMPRESA exige
    razón social; documento opcional pero único; búsqueda por nombre o
    documento.
-   Nuevo: agregar `ComboBuscable` de clientes (para POS) y de
    proveedores (para compras).

## Etapa 8 — Compras

-   Backend: `Compra`, `DetalleCompra`; `CompraController/Service` con
    `crear`, `actualizar`, `listar`, `obtener`, `confirmar`; conversión de
    unidades (cantidad de compra → cantidad base); uso de
    `InventarioService.registrarMovimiento` para `ENTRADA_COMPRA`.
-   UI: listado (`PantallaLista`) + documento (`PantallaDocumento` con
    `EditorLineas`).
-   Terminado cuando: totales y cantidad base los calcula el Service;
    unidades de magnitud distinta → `UNIDAD_INCOMPATIBLE`; al confirmar
    pasa a CONFIRMADA, genera `ENTRADA_COMPRA` y sube stock en una sola
    transacción; compra confirmada no editable.
-   Llamadas de confirmar con `Tareas` + botón bloqueado (sin doble clic).

## Etapa 9 — Caja

-   Backend: `Caja`, `SesionCaja`, `MovimientoCaja`;
    `CajaController/Service` (estado, sesión actual, abrir, cerrar,
    movimientos manuales).
-   UI: tarjeta de estado, apertura, movimientos, `Wizard` de cierre.
-   Terminado cuando: no se puede abrir una segunda sesión
    (`CAJA_YA_ABIERTA`, también bloqueado en BD); al cerrar se calcula
    monto esperado y diferencia; los pagos de ventas no se duplican como
    movimientos manuales.
-   ⚠️ **Decisión pendiente antes de implementar el cierre:** fórmula
    exacta del monto esperado (qué pagos y movimientos cuentan, si solo
    efectivo). Ver doc 3 §6 punto 2.
-   Indicador de estado de caja en el sidebar y en Inicio del cajero.

## Etapa 10 — Ventas (la más importante)

-   **10A Crear y editar venta:** `Venta`, `DetalleVenta`; `crear`,
    `actualizar` (solo EN_PROCESO), `listar`, `obtener`; el Service toma el
    precio vigente y calcula subtotales y total. UI: **POS**.
-   **10B Confirmar con pagos:** `Pago`; `confirmar(id,
    ConfirmarVentaRequest)` con pago mixto y vuelto; descuento de insumos
    por receta (PREPARADO) y de insumo asociado (REVENTA); bloqueo
    `PESSIMISTIC_WRITE`. UI: modal de cobro.
-   **10C Ticket y consulta:** `obtenerTicket` (solo confirmada); vista e
    **impresión** del ticket (`javafx.print.PrinterJob`); historial con
    filtros.
-   Terminado cuando: descuenta insumos por receta y por reventa; stock
    insuficiente → `STOCK_INSUFICIENTE` con detalle (insumo, requerido,
    disponible) sin cambiar nada; sin caja → `CAJA_CERRADA`; suma de
    pagos = total; vuelto calculado en el Service; venta confirmada
    inmutable; rollback total ante fallo.
-   ⚠️ **Decisiones pendientes:** formato del ticket (ancho 58/80 mm o
    A4/PDF), impresora disponible en la demo, atajos del POS.

## Etapa 11 — Reportes

-   Backend: `ReporteController/Service` de solo lectura: ventas por
    periodo, productos vendidos, compras, inventario (bajo stock),
    sesiones de caja.
-   UI: `PantallaDashboard` con filtros de fecha, KPIs, gráficos y
    exportación.
-   Terminado cuando: los números coinciden con la operación; solo
    ADMINISTRADOR accede a reportes de ventas e inventario.
-   ⚠️ **Decisión pendiente:** formato de exportación (CSV con la librería
    estándar es lo mínimo; PDF requiere librería extra, p. ej. OpenPDF).
-   Las consultas de KPIs de la página **Inicio** se apoyan en este
    Service.

## Etapa 12 — Pruebas integrales con H2

-   Recorrido completo del doc 9 (login → usuarios por rol → catálogos →
    proveedor y compra confirmada → abrir caja → venta con pago mixto →
    ticket → cierre de caja → reportes), **hecho en la UI nueva**.
-   Verificar además: las 30 historias de usuario de la semana 10 (SEG,
    CAT, INV) y las nuevas que se escriban para etapas 7–11.

## Etapa 13 — Migración a PostgreSQL

-   Migraciones Flyway para PostgreSQL, perfil `postgresql`, pruebas con
    la BD real. No afecta a la UI.
-   Revisar que el jar (doc 01 §6) pueda apuntar a PostgreSQL por
    configuración externa (archivo `application.properties` junto al jar,
    que Spring Boot lee automáticamente) sin recompilar.

------------------------------------------------------------------------

# 3. Pendientes nuevos que agrega este plan

  Pendiente                                                    Dónde
  ------------------------------------------------------------ -------------------------
  Toda la UI nueva en JavaFX (fases 0–4 del doc 09)            `ui/`
  Página `INICIO` + íconos en `PaginaMenu`                     `ui/shell`
  Consultas de KPIs para Inicio (conteos de bajo stock, etc.)  Services (lectura)
  "N usuarios por rol" en tarjetas de roles (opcional)         `RolService`
  Paginación en Controllers que se usen con búsqueda en vivo    Clientes, Proveedores, Compras, Ventas
  Jars por sistema (perfiles `windows`/`linux`) + scripts de arranque   `pom.xml`, `distribucion/`
  Actualizar docs 8, 10 y 11                                   `DOCUMENTACION/`
  Capturas nuevas para informe y PPT                           `DOCUMENTACION/`
  Cambiar la **propia** contraseña sin ser ADMINISTRADOR (ver nota)   `UsuarioService.cambiarPassword`
  Impedir renombrar/desactivar los roles base (ver nota 3.4)   `RolService`

> **Nota (tarea 2.6, pendiente de backend):** `UsuarioService.cambiarPassword`
> llama a `sesionUsuario.requerirRol(ADMINISTRADOR)`, así que CAJERO,
> COMPRAS y ALMACEN no pueden cambiar su propia contraseña (HU SEG-10
> queda solo para el administrador). Propuesta: permitir la llamada si
> `id` es el del usuario en sesión (y, opcionalmente, pedir la contraseña
> actual). Mientras tanto la UI oculta "Cambiar contraseña" en el menú de
> usuario para esos roles (`ModalCambiarPassword.disponiblePara`); al
> corregir el Service basta con devolver `true` ahí.


> **Nota (tarea 3.4, pendiente de backend):** `RolService` permite
> renombrar y desactivar cualquier rol, incluidos los cuatro roles base
> (ADMINISTRADOR, CAJERO, COMPRAS, ALMACEN). Los permisos se comprueban
> por nombre (`Roles.*`), así que renombrar o desactivar uno dejaría al
> sistema sin acceso para ese perfil. Propuesta: rechazar en el Service
> el cambio de nombre y el cambio de estado de esos cuatro roles. Mientras
> tanto la UI de Roles (`PantallaRoles`) bloquea el nombre y oculta
> "Desactivar" en los roles base; al corregir el Service puede
> quitarse esa restricción.

------------------------------------------------------------------------

# 4. Decisiones abiertas (resolver antes de su etapa)

1.  Fórmula del monto esperado de caja (etapa 9).
2.  Formato e impresora del ticket (etapa 10C).
3.  Formato de exportación de reportes (etapa 11).
4.  Ruta de la BD H2 al ejecutar el jar (doc 01 §6.4, tarea 0.7 del doc 09).
5.  Java instalado en las PC de la universidad (verificar `java -version` pronto, doc 01 §6.3).
6.  Valores finales de colores de tokens (se ajustan en la Galería, fase 1).
