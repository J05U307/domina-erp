# 09-4 · Fase 3 — Reescritura de las pantallas existentes

**Objetivo de la fase:** reconstruir las 10 pantallas que hoy existen en
Swing usando **solo** plantillas y componentes, y luego borrar Swing.

**Referencias:** doc [06](06_tablas_y_acciones_por_fila.md) §4.1
(columnas y acciones de cada tabla), doc
[07](07_pantallas_y_plantillas.md) §4–§7 (diseño de cada pantalla),
historias de usuario `DOCUMENTACION/TAREASEMAN-10/historias_usuario_sem10.md`.

**Importante:** **no** copiar la estructura ni el flujo de las clases
Swing (`Ventana*`, `Formulario*`). Solo se pueden consultar para saber
qué Controller se llama y qué reglas de UI existían (ej. "el stock no se
edita").

**Convenciones para todas las pantallas de esta fase:**

-   Paquete `ui/modulos/<modulo>/`, clase `Pantalla<Nombre>`, anotada con
    `@Component @Lazy @Pantalla(PaginaMenu.X)`.
-   Formularios en clases propias solo si superan ~40 líneas
    (`Formulario<Nombre>.java` que devuelve un `ModalFormulario`); si no,
    método privado en la pantalla.
-   **Claves de campos = nombres de los componentes del Request DTO**
    (así los `DetalleError` del backend caen en el campo correcto).
-   Al terminar cada pantalla: checklist del doc 09 §5 + HU indicadas.

------------------------------------------------------------------------

## Tarea 3.1 — Categorías (prototipo de referencia)

**Archivo:** `ui/modulos/catalogo/PantallaCategorias.java`
**Plantilla:** `PantallaLista<CategoriaResponse>` · **Origen:** local
`categoriaController.listar()`.

  Elemento        Definición
  --------------- ------------------------------------------------------------------------
  Encabezado      "Categorías" + contador; botón **Nueva categoría** (solo ADMINISTRADOR)
  Filtros         Búsqueda local por nombre y descripción; Estado (Todos/Activo/Inactivo, por defecto **Activo**)
  Columnas        Nombre (principal) · Descripción (prioridad 2, truncada) · Estado
  Principal       Editar (modal) / Ver si solo lectura
  Contextual      Ver productos → `Navegador.ir(PRODUCTOS, FiltroInicial.categoria(id))`
  Menú ⋯          Activar/Desactivar (`AccionFila.cambiarEstado` con `categoriaController.cambiarEstado`)
  Formulario      Modal: `nombre` (texto, obligatorio, máx. 80) · `descripcion` (área, opcional) → `new CategoriaRequest(nombre, descripcion)`; crear: `crear(req)`; editar: `actualizar(id, req)`; "Guardar y crear otra" al crear
  Vacío           "Aún no hay categorías" / "Crea la primera para organizar tus productos"

**Lectura/escritura:** lectura para ADMINISTRADOR, CAJERO, COMPRAS,
ALMACEN; escritura ADMINISTRADOR (doc 10, etapa 3).

**Esta pantalla es la referencia:** al terminarla, revisar con el
equipo que se ve y se comporta como se espera **antes** de seguir. Si
hace falta cambiar algo, se cambia en el componente/plantilla.

**HU:** CAT-01, CAT-02.
**Terminado cuando:** la clase tiene ~80 líneas o menos y cumple el
checklist.

------------------------------------------------------------------------

## Tarea 3.2 — Medios de pago

**Archivo:** `ui/modulos/configuracion/PantallaMediosPago.java`
**Plantilla:** `PantallaTarjetas<MedioPagoResponse>` · **Origen:** local
`medioPagoController.listar()`.

  Elemento        Definición
  --------------- ------------------------------------------------------------------------
  Tarjeta         Ícono según `tipo` (EFECTIVO → `EFECTIVO`, TARJETA → `TARJETA`, DIGITAL → `DIGITAL`, OTRO → genérico) · nombre · badge de tipo · `EstadoBadge`
  Filtros         Búsqueda; Estado (por defecto Activo)
  Principal       Clic en tarjeta = Editar (modal)
  Menú ⋯          Activar/Desactivar
  Formulario      `nombre` (texto, obligatorio) · `tipo` (`SegmentedControl<TipoMedioPago>`) → `new MedioPagoRequest(nombre, tipo)`
  Permisos        Lectura ADMIN/CAJERO; escritura ADMIN

**Terminado cuando:** cumple checklist.

------------------------------------------------------------------------

## Tarea 3.3 — Unidades de medida

**Archivo:** `ui/modulos/inventario/PantallaUnidadesMedida.java`
**Plantilla:** `PantallaTarjetas<UnidadMedidaResponse>` agrupada por
`magnitud` (secciones "Masa", "Volumen", "Unidad") · **Origen:** local.

  Elemento        Definición
  --------------- ------------------------------------------------------------------------
  Tarjeta         Símbolo grande (`texto-display`) · nombre · equivalencia "1 kg = 1000 g" (con `factorBase`; si factorBase = 1 → "Unidad base") · estado
  Filtros         Búsqueda; Estado
  Principal       Editar (modal)
  Menú ⋯          Activar/Desactivar
  Formulario      `nombre` · `simbolo` (máx. 10) · `magnitud` (`SegmentedControl<Magnitud>`) · `factorBase` (`CampoNumero`, > 0, ayuda "¿Cuántas unidades base equivale 1 de esta unidad?") · **vista previa** en vivo "1 <símbolo> = <factorBase> <base>" → `new UnidadMedidaRequest(nombre, simbolo, magnitud, factorBase)`
  Permisos        Lectura ADMIN/CAJERO/COMPRAS/ALMACEN; escritura ADMIN

**Regla visible:** `factorBase <= 0` lo rechaza el backend; la UI
también valida localmente (> 0) para dar feedback inmediato.

**HU:** INV-01, INV-02.

------------------------------------------------------------------------

## Tarea 3.4 — Roles

**Archivo:** `ui/modulos/seguridad/PantallaRoles.java`
**Plantilla:** `PantallaTarjetas<RolResponse>` · **Origen:** local
`rolController.listar()`.

  Elemento        Definición
  --------------- ------------------------------------------------------------------------
  Tarjeta         Ícono escudo · nombre · descripción (2 líneas máx.) · estado
  Filtros         Búsqueda; Estado
  Principal       Editar (modal)
  Menú ⋯          Activar/Desactivar
  Formulario      `nombre` · `descripcion` → `new RolRequest(nombre, descripcion)`
  Permisos        Solo ADMINISTRADOR

**Revisar** en `RolService` si los roles base (ADMINISTRADOR, CAJERO,
COMPRAS, ALMACEN) se pueden desactivar o renombrar; si el backend lo
impide, ocultar esas acciones en sus tarjetas (`visibleSi`).

**HU:** SEG-07, SEG-08, SEG-09.

------------------------------------------------------------------------

## Tarea 3.5 — Usuarios

**Archivo:** `ui/modulos/seguridad/PantallaUsuarios.java`
**Plantilla:** `PantallaLista<UsuarioResponse>` · **Origen:** servidor
`usuarioController.listar(new UsuarioFiltro(buscar, estado), pageable)`.

  Elemento        Definición
  --------------- ------------------------------------------------------------------------
  Encabezado      "Usuarios" + contador; **Nuevo usuario**
  Filtros         Búsqueda (servidor, nombre/usuario); Estado (por defecto Activo)
  Columnas        Usuario (`.avatar`: nombres + apellidos, subtexto `@username`) · Rol (badge `rol().nombre()`) · Estado
  Principal       Editar (modal)
  Menú ⋯          Cambiar contraseña · Activar/Desactivar (oculto para el usuario de la sesión actual)
  Form. crear     `nombres` · `apellidos` · `username` · `password` (con mostrar/ocultar) · `idRol` (`ComboBuscable<RolResponse>` con roles activos) → `UsuarioCreateRequest(idRol, nombres, apellidos, username, password)`
  Form. editar    `nombres` · `apellidos` · `idRol` (username visible pero deshabilitado) → `UsuarioUpdateRequest(idRol, nombres, apellidos)`
  Cambiar contr.  Modal: `passwordNueva` + confirmación local → `cambiarPassword(id, new CambioPasswordRequest(passwordNueva))`; toast "Contraseña actualizada"
  Paginación      Sí

**HU:** SEG-03, SEG-04, SEG-05, SEG-06, SEG-10.

------------------------------------------------------------------------

## Tarea 3.6 — Insumos

**Archivo:** `ui/modulos/inventario/PantallaInsumos.java`
**Plantilla:** `PantallaLista<InsumoResponse>` con KPIs · **Origen:**
servidor `insumoController.listar(new InsumoFiltro(buscar, estado, bajoStock), pageable)`.

  Elemento        Definición
  --------------- ------------------------------------------------------------------------
  KPIs            Total (activos) · Bajo stock · Sin stock — conteos con consultas `PageRequest.of(0,1)` y `getTotalElements()`; "Sin stock" requiere filtro que el backend no tiene: **mostrarlo solo si se agrega** al `InsumoFiltro`/repositorio (tarea opcional de backend), si no, solo 2 KPIs. Clic en Bajo stock = activa el filtro
  Filtros         Búsqueda; Estado (por defecto Activo); check "Solo bajo stock"
  Columnas        doc 06 §4.1 Insumos (doble línea, unidad, `stock`, mínimo, estado)
  Principal       Editar (modal)
  Contextual      Merma / ajuste (solo rol ALMACEN o ADMIN) → `Navegador.ir(MERMAS_AJUSTES, idInsumo)`
  Menú ⋯          Ver kardex → `Navegador.ir(MOVIMIENTOS, idInsumo)` · Activar/Desactivar
  Formulario      `idUnidadBase` (`ComboBuscable<UnidadMedidaResponse>` activas, texto "Kilogramo", subtexto "kg") · `nombre` · `descripcion` · `stockMinimo` (`CampoCantidad` con el símbolo de la unidad elegida; ≥ 0) → `InsumoCreateRequest` / `InsumoUpdateRequest` (mismos campos)
  Al editar       Mostrar "Stock actual: 12.5 L (se modifica con compras, mermas o ajustes)" como texto informativo, **no editable** (INV-04)
  Carga rápida    "Guardar y crear otro" al crear
  Permisos        Lectura ADMIN/COMPRAS/ALMACEN; escritura ADMIN

**`ConParametro`:** acepta `FiltroInicial.bajoStock()` desde Inicio.

**HU:** INV-03, INV-04, INV-05, INV-06, INV-07.

------------------------------------------------------------------------

## Tarea 3.7 — Productos y variantes

**Archivo:** `ui/modulos/catalogo/PantallaProductos.java` +
`ui/modulos/catalogo/FichaProducto.java` (panel derecho) +
`ui/modulos/catalogo/EditorReceta.java` (reutilizable, usado también en
3.8).
**Plantilla:** `PantallaMaestroDetalle<ProductoResponse>` · **Origen
maestro:** servidor `productoController.listar(new ProductoFiltro(buscar, estado, idCategoria, tipoProducto), pageable)` con "Cargar más".

**Lista (izquierda):** ítem = nombre (principal) + categoría (muted) +
badge tipo + estado. Filtros: búsqueda, categoría (`ComboBuscable` de
categorías activas), tipo (`ComboEnum<TipoProducto>`), estado. Botón
**Nuevo producto** abajo/arriba.

**Ficha (derecha) al seleccionar:**

-   Cabecera: nombre (`texto-titulo`), badge tipo, categoría, estado,
    descripción; botones Editar y "⋯" (Activar/Desactivar producto).
-   `Pestanas`:
    -   **Variantes**: `TablaDatos<VarianteResponse>` local
        (`productoController.listarVariantes(idProducto)`), columnas y
        acciones del doc 06 §4.1. Botón **Nueva variante**.
    -   **Receta** (solo PREPARADO): selector de variante
        (`SegmentedControl` si son ≤ 4, combo si más) + `EditorReceta`.

**Formularios:**

-   Producto (drawer): `idCategoria` (combo de categorías activas) ·
    `nombre` · `descripcion` · `tipoProducto` (`SegmentedControl`;
    **deshabilitado al editar**, con ayuda "El tipo no se puede cambiar
    después de crear", CAT-04) → `ProductoCreateRequest(idCategoria,
    nombre, descripcion, tipoProducto)` /
    `ProductoUpdateRequest(idCategoria, nombre, descripcion)`.
-   Variante (modal): `nombre` · `precio` (`CampoMoneda`, ≥ 0) ·
    `idInsumoReventa` (`ComboBuscable<InsumoResponse>` de insumos
    activos; **solo visible si el producto es REVENTA**, y obligatorio en
    ese caso) → `VarianteCreateRequest(nombre, precio, idInsumoReventa)` /
    `VarianteUpdateRequest(...)`; `crearVariante(idProducto, req)` /
    `actualizarVariante(idVariante, req)`; "Guardar y crear otra".

**`EditorReceta`** (componente de módulo, usa `EditorLineas`):

-   Carga `recetaController.obtenerPorVariante(idVariante)` (si no hay
    receta, lista vacía con `EstadoVacio` "Esta variante aún no tiene
    receta. Agrega el primer insumo.").
-   Línea: insumo (`ComboBuscable` de insumos activos), cantidad
    (`cantidadEditable`, > 0, con símbolo de unidad), unidad (solo
    lectura). `.unico(idInsumo)`.
-   Botón **Guardar receta** → `recetaController.guardar(idVariante, new RecetaRequest(detalles))`
    con `List<DetalleRecetaRequest(idInsumo, cantidad)>`. (Revisar el
    nombre exacto del componente del record `RecetaRequest`.)
-   Al guardar: toast, refrescar la tabla de variantes (cambia
    "vendible").

**Acción directa:** en variantes con "Sin receta", la acción contextual
"Receta" abre la pestaña Receta con esa variante seleccionada.

**`ConParametro`:** acepta `FiltroInicial.categoria(id)` (desde
Categorías).

**Permisos:** lectura ADMIN/CAJERO; escritura ADMIN.

**HU:** CAT-03, CAT-04, CAT-05, CAT-06, CAT-07, CAT-08, CAT-10.

------------------------------------------------------------------------

## Tarea 3.8 — Recetas

**Archivo:** `ui/modulos/catalogo/PantallaRecetas.java`
**Plantilla:** `PantallaLista<VarianteResponse>` · **Origen:** local
`productoController.listarVariantesPreparadas()`.

  Elemento        Definición
  --------------- ------------------------------------------------------------------------
  Filtros         Búsqueda (producto o variante); check "Solo sin receta" (filtro local por `!vendible()`; activado por defecto si existe alguna sin receta)
  Columnas        Producto (`productoNombre`) · Variante (principal) · Precio (prioridad 2) · Vendible (`.booleano`: "Vendible" / "Sin receta")
  Principal       Editar receta → `Drawer` con `EditorReceta` (de 3.7) y título "Receta · Capuccino Grande"
  Menú ⋯          Ninguno
  Permisos        Solo ADMINISTRADOR

**HU:** CAT-09, CAT-10.

------------------------------------------------------------------------

## Tarea 3.9 — Movimientos (kardex)

**Archivo:** `ui/modulos/inventario/PantallaMovimientos.java`
(implementa `ConParametro<Long idInsumo>`).
**Plantilla:** `PantallaLista<MovimientoInventarioResponse>` de solo
consulta · **Origen:** servidor
`insumoController.listarMovimientos(idInsumo, new MovimientoFiltro(desde, hasta, tipo), pageable)`.

  Elemento        Definición
  --------------- ------------------------------------------------------------------------
  Filtros         `RangoFechas` (por defecto "Últimos 7 días") · Tipo (`ComboEnum<TipoMovimiento>` con "Todos") · Insumo (`ComboBuscable`, opcional = todos)
  Columnas        doc 06 §4.1 Movimientos; cantidad con signo según `tipo().esEntrada()`
  Acciones        **Ninguna**. Clic en fila → `Drawer` de solo lectura con todos los datos del movimiento
  Botón página    Ninguno (no se crean movimientos aquí)
  Permisos        ADMIN/ALMACEN

**Verificar** qué pasa en el backend si `idInsumo` es `null` (¿lista
todos?). Si no lo permite, el filtro de insumo pasa a ser obligatorio y
la pantalla muestra `EstadoVacio` "Elige un insumo para ver su kardex"
hasta que se elija uno.

**HU:** INV-10.

------------------------------------------------------------------------

## Tarea 3.10 — Mermas y ajustes

**Archivo:** `ui/modulos/inventario/PantallaMermasAjustes.java`
(implementa `ConParametro<Long idInsumo>`).
**Plantilla:** `PantallaOperacion` (doc 07 §6.4).

**Formulario (izquierda):**

-   `insumo` (`ComboBuscable<InsumoResponse>` activos; al elegir carga el
    detalle con `insumoController.obtener(id)` y los últimos movimientos).
-   `tipo` (`SegmentedControl`): Merma · Ajuste de entrada · Ajuste de
    salida (enum local de la pantalla que mapea a MERMA, AJUSTE_ENTRADA,
    AJUSTE_SALIDA).
-   `cantidad` (`CampoCantidad`, > 0, símbolo de la unidad del insumo).
-   `motivo` (`CampoArea`, obligatorio).
-   Botón **Registrar** (primario; peligro si la operación resta).

**Vista previa (derecha):** tarjeta con Stock actual · Cambio (+/−) ·
Stock resultante (rojo si < 0 o ≤ mínimo, con texto "Quedará bajo el
mínimo"). Se recalcula en vivo. Es **solo informativa**.

**Registrar:**

-   Merma → `insumoController.registrarMerma(idInsumo, new MermaRequest(cantidad, motivo))`.
-   Ajuste → `insumoController.registrarAjuste(idInsumo, new AjusteInventarioRequest(tipo, cantidad, motivo))`.
-   OK → toast "Merma registrada: −0.5 L de Leche entera", refrescar
    vista previa y tabla, limpiar cantidad y motivo (insumo se mantiene).
-   `STOCK_INSUFICIENTE` → error en el campo `cantidad` con el mensaje del
    backend.

**Abajo:** tabla pequeña de solo lectura "Últimos movimientos de
<insumo>" (`listarMovimientos(idInsumo, filtro vacío, PageRequest.of(0, 5))`).

**Permisos:** registrar solo ALMACEN (y ADMIN por ser superusuario);
ADMIN y ALMACEN ven la pantalla.

**HU:** INV-08, INV-09.

------------------------------------------------------------------------

## Tarea 3.11 — Eliminar Swing

**Precondición:** 3.1–3.10 terminadas y revisadas.

**Pasos:**

1.  Mover a `ui/infra/`: `Formato.java` (ya ampliado) y la lógica de
    `Dialogos.construirMensaje` (como `Errores.construirMensaje` o
    `MensajesError`). Mover y adaptar `src/test/.../ui/comun/DialogosTest.java`
    al nuevo paquete (el test debe seguir pasando).
2.  Borrar: `ui/catalogo/`, `ui/inventario/`, `ui/seguridad/`,
    `ui/configuracion/`, `ui/comun/` completos (incluye `VentanaLogin`,
    `VentanaPrincipal`, `PantallaModulo` viejo, `menu/PaginaMenu` viejo,
    `theme/Colores|Fuentes|Metricas`, `Dialogos`).
3.  Si `ui/shell/PantallaModulo` y `ui/shell/PaginaMenu` quedaron con
    otro nombre temporal, normalizarlos.
4.  Quitar de `application.properties` lo que solo servía a Swing (si
    hay algo; `spring.main.headless=false` se mantiene).
5.  Verificar:
    `grep -rn "javax.swing\|java.awt" src/main/java` → vacío (salvo el
    uso justificado de `java.awt.Toolkit` para Bloq Mayús en
    `CampoPassword`).
6.  `./mvnw clean test` pasa; la app arranca y todas las pantallas
    funcionan.

**Terminado cuando:** no queda código Swing y todo funciona.

------------------------------------------------------------------------

## Tarea 3.12 — Documentación y revisión de historias

1.  Recorrer las **30 historias de usuario** de la semana 10 una por una
    en la UI nueva, con el rol que indica cada historia. Anotar
    resultado (cumple / no cumple + motivo) en una tabla dentro del doc
    10.
2.  Actualizar:
    -   **Doc 8**: tecnologías (Swing → JavaFX 23 + AtlantaFX + Ikonli +
        ControlsFX), §3 arranque (Launcher/DominaFxApp), §4.1 capa UI,
        §9 "Reglas específicas para JavaFX" (Tareas en vez de
        SwingWorker; hilo de UI; doble clic; sesión y caja).
    -   **Doc 10**: fases 0–3 de este plan terminadas; convenciones de UI
        (§3) apuntando al doc 12.
    -   **Doc 11**: página Inicio, íconos por página, sidebar colapsable,
        topbar con paleta y menú de usuario.
3.  Capturas nuevas de cada pantalla (claro y oscuro) para informe y PPT.

## Cierre de la Fase 3

-   [ ] 10 pantallas reescritas, cada una con su checklist.
-   [ ] 30 HU verificadas en la UI nueva.
-   [ ] Swing eliminado; `./mvnw clean test` pasa.
-   [ ] Docs 8, 10 y 11 actualizados.
