# 07 · Pantallas y plantillas

Problema actual: todas las pantallas son "título + botones + tabla" y
por eso se sienten iguales y aburridas. Solución: **mismos componentes,
distinta plantilla según el propósito** de cada pantalla. Coherentes
en estilo, distintas en forma.

Los permisos por rol de cada página son los del doc 11 / `PaginaMenu`.
Las columnas y acciones de cada tabla están en el doc 06.

------------------------------------------------------------------------

# 1. Shell (marco de la app)

``` text
┌───────────┬──────────────────────────────────────────────────────────┐
│  ☕ Domina │  Inventario › Insumos            [⌘K Buscar…]  ☀  (JC)▾ │
│           ├──────────────────────────────────────────────────────────┤
│ ⌂ Inicio  │                                                          │
│ VENTAS    │                    contenido de la página                │
│  🛒 POS    │                                                          │
│ INVENTARIO│                                                          │
│ ▍📦 Insumos│                                                          │
│  ↻ Movim. │                                                          │
│ …         │                                                          │
│ ───────── │                                                          │
│ « Colapsar│                                                          │
└───────────┴──────────────────────────────────────────────────────────┘
```

-   **Sidebar** `-dm-sidebar` (café oscuro en ambos modos): logo, grupos
    por módulo en acordeón, ítem activo con indicador lateral animado,
    botón colapsar (solo íconos + tooltips), estado de caja abajo para el
    cajero (punto verde "Caja abierta").
-   **Topbar**: breadcrumb, botón de paleta (`Ctrl+K`), sol/luna, menú de
    usuario (avatar → nombre, rol, Cambiar contraseña, Reducir
    animaciones, Cerrar sesión).
-   **Contenido**: fondo `-dm-fondo`, padding `XL`, páginas entran con
    animación.

------------------------------------------------------------------------

# 2. Login

-   Pantalla dividida 50/50 (en ventanas angostas solo el formulario):
    -   **Izquierda**: fondo café con degradado o foto/ilustración de café,
        logo grande, frase corta ("Gestión de tu cafetería de
        especialidad").
    -   **Derecha**: tarjeta con "Bienvenido", Usuario, Contraseña (con
        mostrar/ocultar y aviso Bloq Mayús), "Recordar usuario", botón
        **Ingresar** grande.
-   Comportamiento: doc 04 §8. Animaciones: doc 03.

------------------------------------------------------------------------

# 3. Inicio (página nueva, por rol)

Plantilla **`PantallaDashboard`**. Saludo "Buenos días, Ana" + fecha.

  Rol             Contenido
  --------------- -----------------------------------------------------------------------------------
  ADMINISTRADOR   KPIs: ventas de hoy, ticket promedio, insumos bajo stock, caja (abierta/cerrada). Gráfico de ventas últimos 7 días. Lista "Insumos por reponer". Accesos rápidos.
  CAJERO          Tarjeta grande de **estado de caja** (abrir / ir a POS). Ventas de hoy (mías). Botón grande "Nueva venta".
  COMPRAS         Insumos bajo stock (con acción "Registrar compra"). Compras en borrador.
  ALMACEN         KPIs de stock (bajo stock, sin stock). Últimos movimientos. Accesos a Mermas y Kardex.

Mientras las etapas de ventas/caja/compras no existan, esas tarjetas
muestran "Disponible próximamente" o no se muestran. Requiere agregar
`INICIO` a `PaginaMenu` (todos los roles) y, para los KPIs, consultas
de solo lectura en los Services (algunas llegarán con la etapa 11).

------------------------------------------------------------------------

# 4. Seguridad

## 4.1 Usuarios — `PantallaLista`

-   Encabezado "Usuarios · 12" + **Nuevo usuario**.
-   Filtros: búsqueda (nombre/username), estado.
-   Tabla con avatar (doc 06).
-   Nuevo/Editar en **modal**: Nombres, Apellidos, Usuario (solo al crear),
    Contraseña (solo al crear, con indicador de fortaleza), Rol (combo).
-   "Cambiar contraseña" en modal propio (contraseña nueva + confirmar).
-   HU: SEG-03 a SEG-06, SEG-10.

## 4.2 Roles — `PantallaTarjetas`

-   Tarjeta por rol: ícono escudo, nombre, descripción, estado. (Si se
    agrega al backend, "N usuarios" con este rol.)
-   Nuevo/Editar en modal (nombre, descripción).
-   HU: SEG-07 a SEG-09.

------------------------------------------------------------------------

# 5. Catálogo

## 5.1 Categorías — `PantallaLista` (local)

-   Tabla simple; acción contextual "Ver productos" (navega filtrado).
-   Modal: nombre, descripción.
-   HU: CAT-01, CAT-02.

## 5.2 Productos y variantes — `PantallaMaestroDetalle`

``` text
┌────────────────────────┬─────────────────────────────────────────────┐
│ 🔍 Buscar producto…     │  Capuccino                    [PREPARADO]   │
│ [Categoría▾][Tipo▾]    │  Bebidas calientes · Activo      Editar  ⋯  │
│────────────────────────│─────────────────────────────────────────────│
│ ▍Capuccino   PREPARADO │  [ Variantes ]  [ Receta ]                  │
│  Bebidas calientes     │                                             │
│  Latte       PREPARADO │  Variante   Precio   Vendible     Estado    │
│  Agua mineral REVENTA  │  Chico      S/ 8.00  ✔ Vendible   Activo ✎ ⋯│
│  …                     │  Grande     S/ 10.00 ⚠ Sin receta Activo ✎ ⋯│
│                        │                           [+ Nueva variante]│
│ [+ Nuevo producto]     │                                             │
└────────────────────────┴─────────────────────────────────────────────┘
```

-   Izquierda: lista con búsqueda en vivo y filtros (categoría, tipo,
    estado).
-   Derecha: ficha del producto con pestañas **Variantes** y **Receta**
    (la pestaña Receta solo para PREPARADO; permite elegir la variante y
    editar su receta con `EditorLineas`).
-   Producto nuevo/editar en **drawer** (categoría, nombre, descripción,
    tipo — el tipo **no se puede cambiar** al editar, CAT-04).
-   Variante en **modal** (nombre, precio, insumo asociado si REVENTA con
    `ComboBuscable`). "Guardar y crear otra".
-   Indicador "Sin receta" visible y con acción directa para crearla
    (CAT-10).
-   HU: CAT-03 a CAT-10.

## 5.3 Recetas — `PantallaLista`

-   Lista de variantes PREPARADAS con su estado vendible; filtro "Solo sin
    receta" activado por defecto si hay alguna sin receta.
-   "Editar receta" abre **drawer** con `EditorLineas` (insumo, cantidad,
    unidad) y botón Guardar receta.
-   Es un acceso directo a lo mismo que la pestaña Receta de Productos
    (reutiliza el mismo componente `EditorReceta`).
-   HU: CAT-09, CAT-10.

------------------------------------------------------------------------

# 6. Inventario

## 6.1 Insumos — `PantallaLista` + KPIs

``` text
 Insumos                                                   [+ Nuevo insumo]
 ┌────────────┐ ┌────────────┐ ┌────────────┐
 │ 📦 48       │ │ ⚠ 5         │ │ ⛔ 1        │   ← clic = filtra
 │ Insumos    │ │ Bajo stock  │ │ Sin stock  │
 └────────────┘ └────────────┘ └────────────┘
 🔍 Buscar insumo…   [Estado: Activo ✕]  [ ] Solo bajo stock
 Insumo            Unidad  Stock                    Mínimo  Estado
 Leche entera      L       ███████░░  12.5 L         5 L    Activo   ✎ ⇄ ⋯
 Café en grano     kg      ██░░░░░░░   1.2 kg        2 kg   Activo   ✎ ⇄ ⋯
```

-   Modal: unidad base (combo), nombre, descripción, stock mínimo. **El
    stock no se edita** (INV-04); se muestra como texto informativo al
    editar.
-   HU: INV-03 a INV-07.

## 6.2 Unidades de medida — `PantallaTarjetas`

-   Tarjetas agrupadas por magnitud (secciones "Masa", "Volumen",
    "Unidad"), con símbolo grande y equivalencia.
-   Modal: nombre, símbolo, magnitud (`SegmentedControl`), factor base
    (con ayuda: "¿Cuántas unidades base equivale?" y vista previa "1 kg =
    1000 g").
-   HU: INV-01, INV-02.

## 6.3 Movimientos (kardex) — `PantallaLista` de solo consulta

-   Filtros: rango de fechas con atajos (por defecto "Últimos 7 días"),
    tipo, insumo.
-   Resumen arriba del filtro aplicado: Entradas +X · Salidas −Y (si el
    backend lo permite; si no, se omite).
-   Tabla con cantidades con signo y color; clic → drawer de detalle.
-   HU: INV-10.

## 6.4 Mermas y ajustes — `PantallaOperacion`

``` text
 Registrar merma o ajuste
 ┌─────────────────────────────────────┐  ┌──────────────────────────┐
 │ Insumo   [🔍 Leche entera        ▾] │  │ Stock actual   12.5 L    │
 │ Tipo     [ Merma | Ajuste + | Ajuste − ] │ Cambio         −0.5 L    │
 │ Cantidad [ 0.5 ] L                  │  │ Stock final    12.0 L    │
 │ Motivo   [ Se cortó              ]  │  │ (rojo si queda < mínimo) │
 │                    [Registrar]      │  └──────────────────────────┘
 └─────────────────────────────────────┘
 Últimos movimientos de Leche entera  (tabla pequeña, solo lectura)
```

-   Vista previa del stock resultante en vivo (provisional; el Service
    rechaza stock negativo con `STOCK_INSUFICIENTE`, que se muestra en el
    campo Cantidad).
-   Se puede llegar con el insumo ya elegido desde Insumos (acción
    contextual).
-   HU: INV-08, INV-09.

------------------------------------------------------------------------

# 7. Configuración

## 7.1 Medios de pago — `PantallaTarjetas`

-   Tarjeta por medio con ícono según tipo, nombre, tipo, estado.
-   Modal: nombre, tipo (`SegmentedControl` o combo).

------------------------------------------------------------------------

# 8. Pendientes (diseño a aplicar cuando se construyan)

## 8.1 Clientes y Proveedores — `PantallaLista`

-   Modal con selector **PERSONA / EMPRESA** (`SegmentedControl`) que
    muestra nombres+apellidos o razón social con animación.
-   Documento opcional pero único (error en campo si se repite).

## 8.2 Registrar compra — `PantallaDocumento`

``` text
 Compra N.º 0012                         [BORRADOR]   [Guardar] [Confirmar compra]
 Proveedor [🔍 Distribuidora X ▾]   Fecha [17/11/2026]
 ┌──────────────────────────────────────────────────────────────┐ ┌──────────────┐
 │ + Agregar insumo [🔍 …]                                        │ │ Ítems    4   │
 │ Insumo        Cantidad  Unidad   Costo unit.  Subtotal       │ │ Total S/ 320 │
 │ Leche entera  12        L        S/ 4.50      S/ 54.00   🗑   │ │              │
 └──────────────────────────────────────────────────────────────┘ └──────────────┘
```

-   Listado de compras como `PantallaLista` (doc 06) desde donde se abre
    el documento.
-   Confirmar: `Confirmacion` que explica la consecuencia; luego el
    documento pasa a solo lectura con badge CONFIRMADA (animación).

## 8.3 Caja — tarjeta de estado + `Wizard`

-   **Apertura y cierre**: tarjeta grande con estado.
    -   Cerrada: "Caja cerrada" + monto inicial + **Abrir caja**.
    -   Abierta: desde qué hora, quién, monto inicial, ventas en efectivo,
        movimientos, **esperado**; botones **Registrar ingreso/egreso** y
        **Cerrar caja**.
-   **Cierre** con `Wizard`: 1) contar efectivo (opcional: por
    denominación) → 2) ver esperado vs contado y diferencia (cuenta
    animada, verde/rojo) → 3) confirmar.
-   **Movimientos de caja**: `PantallaLista` de solo consulta + botón
    registrar movimiento manual (modal).

## 8.4 Punto de venta — plantilla propia (`PantallaPOS`)

``` text
 ┌────────────────────────────────────────────┬──────────────────────────┐
 │ 🔍 Buscar producto (F3)                     │ Venta en curso           │
 │ [Todos][Calientes][Fríos][Postres][Otros]  │ Cliente [🔍 Opcional ▾]  │
 │ ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐ │ Capuccino G   − 2 +  20.00│
 │ │Capuccino│ │ Latte  │ │Americano│ │ Agua  │ │ Brownie       − 1 +   7.00│
 │ │ S/ 8–10 │ │ S/ 9   │ │ S/ 6    │ │ S/ 3  │ │──────────────────────────│
 │ └────────┘ └────────┘ └────────┘ └────────┘ │ Total          S/ 27.00  │
 │  (clic en producto con varias variantes →   │ [   Cobrar  (F2)   ]     │
 │   popover para elegir variante)             │                          │
 └────────────────────────────────────────────┴──────────────────────────┘
```

-   Tarjetas grandes (aptas para pantalla táctil), pestañas por
    categoría, búsqueda en vivo.
-   Solo muestra variantes **vendibles**.
-   Sin caja abierta: banner "Abre la caja para vender" y **Cobrar
    deshabilitado** (doc 8 §9 regla 6).
-   **Cobrar** abre modal de pago: medios de pago como botones, monto por
    medio (pago mixto), "Monto exacto" rápido para efectivo, vuelto en
    grande. Confirmar con spinner y bloqueo de doble clic.
-   Error `STOCK_INSUFICIENTE`: alerta que lista insumo, requerido y
    disponible (detalle que envía el Service).
-   Al confirmar: animación de éxito + **ticket** (vista previa + Imprimir
    + Nueva venta).

## 8.5 Historial de ventas — `PantallaLista`

-   Filtros: rango de fechas, estado, cajero (ADMIN), búsqueda.
-   Ver ticket en drawer con botón Imprimir.

## 8.6 Reportes — `PantallaDashboard`

-   Rango de fechas con atajos arriba; KPIs; gráficos (barras por día,
    torta por medio de pago, top productos); tablas de detalle; botón
    **Exportar** (CSV; PDF opcional).
-   Reporte de inventario: KPIs de stock, tabla con `BarraStock`, filtro
    bajo stock.

------------------------------------------------------------------------

# 9. Resumen: pantalla → plantilla

  Página (`PaginaMenu`)   Plantilla                    Estado
  ----------------------- ---------------------------- ----------------
  (nuevo) INICIO          PantallaDashboard            Nuevo
  USUARIOS                PantallaLista                Reescribir
  ROLES                   PantallaTarjetas             Reescribir
  CATEGORIAS              PantallaLista                Reescribir
  PRODUCTOS               PantallaMaestroDetalle       Reescribir
  RECETAS                 PantallaLista + drawer       Reescribir
  INSUMOS                 PantallaLista + KPIs         Reescribir
  UNIDADES                PantallaTarjetas             Reescribir
  MOVIMIENTOS             PantallaLista (consulta)     Reescribir
  MERMAS_AJUSTES          PantallaOperacion            Reescribir
  MEDIOS_PAGO             PantallaTarjetas             Reescribir
  CLIENTES                PantallaLista                Pendiente
  PROVEEDORES             PantallaLista                Pendiente
  COMPRAS                 PantallaLista + PantallaDocumento   Pendiente
  CAJA_APERTURA           Tarjeta de estado + Wizard   Pendiente
  CAJA_MOVIMIENTOS        PantallaLista (consulta)     Pendiente
  POS_VENTAS              PantallaPOS                  Pendiente
  HISTORIAL_VENTAS        PantallaLista                Pendiente
  REPORTE_VENTAS          PantallaDashboard            Pendiente
  REPORTE_INVENTARIO      PantallaDashboard            Pendiente
