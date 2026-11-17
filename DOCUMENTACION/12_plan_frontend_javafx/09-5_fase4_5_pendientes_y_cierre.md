# 09-5 · Fases 4 y 5 — Etapas pendientes del sistema y cierre

**Objetivo:** construir lo que falta del ERP (etapas 7 a 13 del doc 9),
backend y UI juntos, directamente en JavaFX con los componentes de la
Fase 1.

**Referencias:**

-   Qué construir y criterio de terminado de cada etapa: **doc 9** §5
    (etapas 7–13) y su columna "Qué consultar" (docs 3, 4, 5, 6, 7).
-   Diseño de pantallas: doc [07](07_pantallas_y_plantillas.md) §8.
-   Tablas y acciones: doc [06](06_tablas_y_acciones_por_fila.md) §4.2.
-   Resumen de pendientes y decisiones abiertas: doc
    [08](08_pendientes_del_sistema.md).

------------------------------------------------------------------------

# Patrón de trabajo para cada etapa (backend + UI)

Seguir **el mismo orden y convenciones que las etapas 2–6** (doc 10 §3):

  Paso   Qué                                                                                       Dónde
  ------ ----------------------------------------------------------------------------------------- -------------------------------------------------
  A      Migración Flyway con las tablas (copiar del doc 6 / `domina-erp-h2.sql`)                  `resources/db/migration/h2/V<n>__<nombre>.sql` (si el esquema V1 ya las trae, saltar)
  B      Entidades JPA con Lombok `@Getter @Setter @NoArgsConstructor` (no `@Data`); `OffsetDateTime` en fechas | `<modulo>/entity`
  C      Repositorios Spring Data con los filtros necesarios (y `Page` para búsqueda en vivo)       `<modulo>/repository`
  D      DTOs `record`: `*Request` (con Jakarta Validation), `*Response`, `*Filtro`; `LocalDateTime` en fechas | `<modulo>/dto`
  E      Service con `@Transactional`, `SesionUsuario.requerirRol(...)` según matriz del doc 7 §27.2, reglas del doc 7; excepciones `NegocioException` con códigos del doc 7 | `<modulo>/service`
  F      Controller delgado (`@Component`) que delega en el Service                                `<modulo>/controller`
  G      Tests de Service (H2 en memoria) cubriendo cada punto de "Terminado cuando" del doc 9     `src/test/.../<modulo>/service`
  H      Registrar en `Estados` los enums nuevos (texto, tono, ícono)                              `ui/componentes/basicos/Estados.java`
  I      Pantallas con plantillas y componentes, anotadas con `@Pantalla`                           `ui/modulos/<modulo>`
  J      Verificar checklist del doc 09 §5, escribir/actualizar historias de usuario de la etapa, actualizar doc 10 | —

**Antes de empezar una etapa:** revisar si hay **decisiones abiertas**
(doc 08 §4) que la bloqueen y resolverlas con el equipo.

------------------------------------------------------------------------

# Fase 4

## Tarea 4.1 — Etapa 7: Clientes y proveedores (CU-16, CU-11)

**Backend (pasos A–G):**

-   Paquete sugerido: `com.domina.erp.terceros` (o `clientes` y
    `compras`, según doc 8 §5; decidir y anotar en doc 10).
-   Entidades `Cliente` y `Proveedor` según doc 6 §5 y §13 (incluye CHECK
    PERSONA/EMPRESA).
-   Filtros: `ClienteFiltro(buscar, estado, tipo)`,
    `ProveedorFiltro(buscar, estado)`; `buscar` busca en nombres,
    apellidos, razón social y número de documento.
-   Métodos: `listar(filtro, pageable)` → `Page`, `obtener`, `crear`,
    `actualizar`, `cambiarEstado`.
-   Reglas (doc 9 etapa 7): PERSONA exige nombres y apellidos; EMPRESA
    exige razón social; documento opcional pero único si existe.
-   Tests: una prueba por regla + búsqueda por nombre y por documento.

**UI (paso I):**

-   `PantallaClientes` y `PantallaProveedores` (`PantallaLista`, origen
    servidor). Columnas y acciones: doc 06 §4.2.
-   Formulario modal con `SegmentedControl` PERSONA/EMPRESA al inicio;
    campos condicionales con `visibleSi`: PERSONA → nombres, apellidos;
    EMPRESA → razón social. Documento (tipo + número), teléfono, correo,
    dirección según doc 6.
-   Componentes de apoyo para etapas siguientes:
    `ComboClientes` y `ComboProveedores` (`ComboBuscable` con
    `buscarCon` al Controller), en `ui/modulos/terceros/`.

**Terminado cuando:** criterio del doc 9 etapa 7 + checklist de pantalla.

------------------------------------------------------------------------

## Tarea 4.2 — Etapa 8: Compras (CU-12)

**Backend (pasos A–G):** doc 9 etapa 8; doc 5 §8.2, §8.3, §18, §20; doc 6
§14–15; doc 7 §16 y §28.

-   `Compra`, `DetalleCompra`, enum de estado de compra (según doc 6).
-   `CompraController/Service`: `crear`, `actualizar` (solo en borrador),
    `listar(filtro, pageable)`, `obtener`, `confirmar`.
-   Conversión de unidades: cantidad de compra × `factorBase` de la
    unidad de compra / `factorBase` de la unidad base del insumo; magnitud
    distinta → `UNIDAD_INCOMPATIBLE`.
-   `confirmar`: en una transacción, cambia a CONFIRMADA y por cada línea
    llama `InventarioService.registrarMovimiento(...)` con
    `ENTRADA_COMPRA` (sube stock).
-   Los totales y la cantidad base los calcula el Service.
-   Tests: cálculo, conversión, unidad incompatible, confirmación sube
    stock y crea movimientos, compra confirmada no editable, rollback si
    falla una línea.

**UI:**

1.  **Crear `PantallaDocumento`** en `ui/plantillas/` (pendiente desde
    1.11): cabecera de documento (número, badge de estado, acciones de
    estado a la derecha), zona de campos de cabecera, `EditorLineas` en
    el centro, panel de totales fijo a la derecha, modo solo lectura
    cuando el documento no es editable. Agregarla a la Galería.
2.  `PantallaCompras` (`PantallaLista`, origen servidor): columnas y
    acciones doc 06 §4.2; filtros: `RangoFechas`, proveedor, estado.
    **Nueva compra** y "Editar/Ver" abren el documento.
3.  `DocumentoCompra` (`PantallaDocumento`): proveedor
    (`ComboProveedores`), fecha (`CampoFecha`, hoy por defecto), líneas
    (insumo, cantidad, unidad de compra — combo limitado a unidades de
    la misma magnitud que el insumo —, costo unitario, subtotal
    provisional). Botones: Guardar (borrador) y **Confirmar compra**
    (`Confirmacion` con consecuencia "Se sumará el stock de N insumos. La
    compra ya no podrá editarse."). Tras confirmar: badge CONFIRMADA con
    animación, documento en solo lectura, toast.
4.  Inicio (COMPRAS): tarjeta "Compras en borrador" y acción "Registrar
    compra" desde insumos bajo stock.

**Terminado cuando:** criterio del doc 9 etapa 8 + checklist.

------------------------------------------------------------------------

## Tarea 4.3 — Etapa 9: Caja (CU-09, CU-10)

**Bloqueante:** definir la **fórmula del monto esperado** (doc 9 etapa
9, doc 3 §6 punto 2). Escribir la decisión en el doc 10 antes de
codificar el cierre.

**Backend:** doc 9 etapa 9; doc 3 RN-19 a RN-22; doc 4 §9; doc 5 §10; doc
6 §16, §17, §23; doc 7 §17.

-   `Caja`, `SesionCaja`, `MovimientoCaja` (+ enums de estado y tipo).
-   `CajaController/Service`: `estado()`, `sesionActual()`,
    `abrir(montoInicial)`, `registrarMovimiento(tipo, monto, concepto)`,
    `cerrar(montoContado)` → devuelve esperado y diferencia,
    `listarMovimientos`, `listarSesiones`.
-   Reglas: una sola sesión abierta (`CAJA_YA_ABIERTA`, también por BD);
    los pagos de ventas no se duplican como movimientos manuales.
-   Tests de cada regla y del cálculo del esperado.

**UI:**

1.  `PantallaCaja` (`CAJA_APERTURA`): tarjeta grande de estado (doc 07
    §8.3). Cerrada → `CampoMoneda` monto inicial + **Abrir caja**.
    Abierta → datos de la sesión, KPIs (inicial, ventas en efectivo,
    ingresos, egresos, **esperado** con `Movimiento.contar`), botones
    **Registrar ingreso/egreso** (modal: tipo, monto, concepto) y
    **Cerrar caja**.
2.  **Cierre** con `Wizard`: paso 1 contar efectivo (`CampoMoneda`; opción
    "contar por denominaciones" con tabla de billetes/monedas que suma
    sola); paso 2 resumen esperado vs contado y diferencia (verde si 0,
    ámbar si sobra, rojo si falta, animada); paso 3 confirmar.
3.  `PantallaMovimientosCaja` (`PantallaLista` solo consulta, doc 06
    §4.2).
4.  Indicador de caja en el `Sidebar` (punto verde/gris + "Caja abierta
    desde 08:00") y tarjeta en Inicio del CAJERO (quitar los
    comentarios `// ETAPA 9`).

**Terminado cuando:** criterio del doc 9 etapa 9 + checklist.

------------------------------------------------------------------------

## Tarea 4.4 — Etapa 10A/10B: Ventas y POS (CU-06, CU-07)

**Backend:** doc 9 etapa 10; doc 3 (ventas y pagos); doc 4 §11, §16; doc
5 §11, §12, §17, §20; doc 6 §18, §19, §21, §27, §28; doc 7 §19–21.

-   10A: `Venta`, `DetalleVenta`; `crear`, `actualizar` (solo
    EN_PROCESO), `listar`, `obtener`; el Service toma el **precio
    vigente** de la variante y calcula subtotales y total.
-   10B: `Pago`; `confirmar(id, ConfirmarVentaRequest)` con pago mixto;
    suma de pagos = total; vuelto calculado en el Service; descuenta
    insumos por receta (PREPARADO) y el insumo asociado (REVENTA) con
    `InventarioService.registrarMovimiento(SALIDA_VENTA)`; bloqueo
    `PESSIMISTIC_WRITE` de insumos; sin caja abierta → `CAJA_CERRADA`;
    stock insuficiente → `STOCK_INSUFICIENTE` con detalle (insumo,
    requerido, disponible) **sin cambiar nada**; venta confirmada
    inmutable; rollback total ante fallo.
-   Tests: cada punto anterior, incluido un test de concurrencia básico
    (dos confirmaciones que compiten por el mismo stock).

**UI — `PantallaPOS`** (plantilla propia, doc 07 §8.4; crearla en
`ui/plantillas/` o dentro del módulo si solo la usa el POS):

1.  Izquierda: `CampoBusqueda` (F3) + pestañas por categoría + rejilla de
    tarjetas grandes de producto (nombre, rango de precio, ícono/imagen);
    solo variantes **vendibles** y activas. Clic: si el producto tiene
    una variante → agrega; si tiene varias → popover para elegir
    (Chico/Grande con precio). `Movimiento.pulso` en la tarjeta.
2.  Derecha: "Venta en curso": `ComboClientes` (opcional), carrito con
    `EditorLineas` (stepper − / +, papelera), total grande
    (`Movimiento.contar`), botón **Cobrar (F2)** de ancho completo.
3.  Sin caja abierta: banner "Abre la caja para vender" con botón que
    lleva a Caja; **Cobrar deshabilitado** (doc 8 §9 regla 6).
4.  La venta se crea en el backend con el primer ítem (EN_PROCESO) y se
    actualiza en cada cambio (o se arma en memoria y se crea al cobrar:
    **decidir según doc 7 §19** y anotarlo en doc 10). Si la app se
    cierra con una venta EN_PROCESO, al volver se ofrece "Continuar
    venta en curso".
5.  **Modal de cobro:** total arriba; medios de pago activos como botones
    grandes (con su ícono); cada pulsación agrega una línea de pago
    (`EditorLineas` medio + monto); botón "Monto exacto" para completar
    lo que falta; Pagado, Falta y **Vuelto** grandes (provisionales).
    **Confirmar venta** con botón en carga y bloqueo de doble clic.
6.  Errores: `STOCK_INSUFICIENTE` → alerta en el modal con la lista de
    insumos (requerido / disponible); `CAJA_CERRADA` → alerta con enlace a
    Caja.
7.  Éxito: animación de check + vuelto en grande + pasa a la vista del
    ticket (tarea 4.5) con **Imprimir** y **Nueva venta** (Enter).
8.  Atajos: F3 buscar, F2 cobrar, `+`/`-` sobre la línea seleccionada,
    Supr quitar línea, Esc cerrar modal. Registrar en la paleta "Nueva
    venta".

**Terminado cuando:** criterio del doc 9 etapa 10 (10A y 10B) +
checklist. Probar una venta completa en menos de ~15 segundos solo con
teclado.

------------------------------------------------------------------------

## Tarea 4.5 — Etapa 10C: Ticket e historial (CU-08)

**Bloqueante:** decidir formato del ticket (58/80 mm térmico o A4/PDF) e
impresora disponible para la demo (doc 08 §4).

**Backend:** `obtenerTicket(idVenta)` (solo venta confirmada), con datos
de doc 6 §30; `listar` con filtros (fechas, estado, cajero, número,
cliente).

**UI:**

1.  `VistaTicket` (componente del módulo ventas): `VBox` con el formato
    del ticket (logo, datos del negocio, número, fecha, cajero, cliente,
    líneas, total, pagos, vuelto), con fuente monoespaciada solo en las
    líneas de importes.
2.  Imprimir con `javafx.print.PrinterJob`: `createPrinterJob()`,
    `showPrintDialog(ventana)`, escalar el nodo al ancho de papel,
    `printPage(nodo)`, `endJob()`. Probar en Windows y en Linux (CUPS).
    Si no hay impresora, ofrecer "Guardar como imagen" (`snapshot` →
    PNG) como respaldo.
3.  `PantallaHistorialVentas` (`PantallaLista`, servidor): columnas y
    acciones doc 06 §4.2; "Ver ticket" en `Drawer` con `VistaTicket` e
    Imprimir; "Continuar" en ventas EN_PROCESO abre el POS con esa venta.
4.  Inicio del CAJERO: "Mis ventas de hoy" (cantidad y total).

**Terminado cuando:** criterio del doc 9 etapa 10C + checklist; ticket
impreso en la impresora de la demo (o PNG si no hay).

------------------------------------------------------------------------

## Tarea 4.6 — Etapa 11: Reportes (CU-17, CU-18)

**Bloqueante:** decidir formato de exportación (CSV mínimo; PDF opcional
con OpenPDF).

**Backend:** `ReporteController/Service` de solo lectura (doc 7 §22):
ventas por periodo (por día, por medio de pago), productos vendidos
(top N), compras por periodo, inventario (stock actual, bajo stock),
sesiones de caja. Solo ADMINISTRADOR para ventas e inventario. Tests que
comparan números con la operación (crear ventas/compras de prueba y
verificar totales).

**UI (`PantallaDashboard`):**

1.  `PantallaReporteVentas`: `RangoFechas` (por defecto "Este mes"); KPIs
    (total vendido, n.º de ventas, ticket promedio, productos vendidos);
    `LineChart`/`BarChart` ventas por día; `PieChart` por medio de pago;
    tabla top productos; tabla de sesiones de caja (doc 06 §4.2).
2.  `PantallaReporteInventario`: KPIs de stock; tabla de insumos con
    `BarraStock`; filtro bajo stock; tabla de compras del periodo.
3.  **Exportar** (acción de página): CSV con separador `;` y UTF-8 con
    BOM (para que Excel en Windows muestre bien las tildes) usando
    `FileChooser` para elegir dónde guardar.
4.  Completar Inicio del ADMINISTRADOR con KPIs de ventas del día y
    gráfico de 7 días (quitar comentarios `// ETAPA 11`).
5.  Estilo de gráficos en `componentes.css`: colores de series desde
    tokens, sin bordes duros, leyenda abajo, tooltips con valor al pasar
    el mouse.

**Terminado cuando:** criterio del doc 9 etapa 11 + checklist.

------------------------------------------------------------------------

# Fase 5 — Cierre

## Tarea 5.1 — Etapa 12: pruebas integrales con H2

1.  Ejecutar el **recorrido completo** del doc 9 etapa 12 en la UI nueva,
    con BD limpia (borrar `~/.domina-erp/` o usar `--domina.datos=` con
    otra carpeta).
2.  Verificar todas las historias de usuario (30 de semana 10 + las de
    etapas 7–11).
3.  Registrar resultados en el doc 10 (tabla: paso, resultado, defecto
    encontrado). Cada defecto → tarea de corrección.

## Tarea 5.2 — Etapa 13: migración a PostgreSQL

1.  Migraciones Flyway para PostgreSQL
    (`resources/db/migration/postgresql/`) a partir de
    `DOCUMENTACION/domina_erp.sql`.
2.  `application-postgresql.properties` con URL, usuario y contraseña
    tomados de variables de entorno o de un `application.properties`
    externo junto al jar (no subir contraseñas al repositorio).
3.  Repetir el recorrido de 5.1 con PostgreSQL.
4.  Documentar en `Guia_ejecucion.md` cómo apuntar el jar a PostgreSQL.

## Tarea 5.3 — Jars finales

1.  `./mvnw -Pwindows clean package` y `./mvnw -Plinux clean package`.
2.  Armar dos carpetas de entrega: `domina-erp-windows/` (jar +
    `ejecutar.bat` + `LEEME.txt`) y `domina-erp-linux/` (jar +
    `ejecutar.sh` + `LEEME.txt`), comprimidas en `.zip` y `.tar.gz`.
3.  Probar cada una en su sistema desde una carpeta distinta a la del
    proyecto.

## Tarea 5.4 — Prueba en la universidad

1.  Llevar el `.zip` de Windows (y el de Linux si las PC usan Linux).
2.  `java -version` en la PC (debe ser 21+; si no, ver doc 01 §6.3).
3.  Ejecutar el recorrido corto de demo: login → Inicio → POS (venta) →
    ticket → reportes. Verificar fluidez de animaciones y tamaño de letra.
4.  Anotar problemas y resolverlos antes de la sustentación.

## Tarea 5.5 — Documentación final

-   Docs 8, 10 y 11 al día; `Guia_ejecucion.md` completa.
-   Capturas finales (claro/oscuro) de todas las pantallas para informe
    y PPT.
-   Marcar este plan (doc 12) como **completado** en su README con la
    fecha.

## Cierre del proyecto

-   [ ] Etapas 7–13 terminadas con sus criterios del doc 9.
-   [ ] Todas las HU verificadas.
-   [ ] Jars de Windows y Linux probados, incluida una PC de la
        universidad.
-   [ ] Documentación actualizada.
