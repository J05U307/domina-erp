# 06 · Tablas y acciones por fila

Todas las tablas de la app son **`TablaDatos<T>`** (o `EditorLineas<T>`
si son editables). Mismo estilo, mismo comportamiento. Lo que cambia
entre tablas es **qué columnas y qué acciones** tiene cada una, según
la información que muestra (§4).

------------------------------------------------------------------------

# 1. Estilo único de tabla

-   Contenedor `Tarjeta` con radio `radio-lg`, borde `-dm-borde`, sin
    líneas verticales entre columnas.
-   Encabezado: texto `.texto-etiqueta`, color `-dm-texto-secundario`,
    fondo `-dm-superficie-alta`, fijo al hacer scroll. Ícono de orden al
    pasar el mouse.
-   Filas de altura cómoda (~44 px), separador horizontal muy suave,
    **hover** con `-dm-superficie-alta` (transición CSS), **seleccionada**
    con `-dm-primario-suave` y barra lateral `-dm-primario`.
-   Sin filas alternadas de color (el hover y los separadores bastan; se
    ve más limpio). *Decisión revisable en la Galería.*
-   Alineación: texto a la izquierda; **números, montos y cantidades a
    la derecha**; badges e íconos centrados.
-   Texto largo truncado con "…" y tooltip con el texto completo.
-   Filas inactivas: texto en `-dm-texto-muted` (además del badge).
-   Estados integrados: esqueleto al cargar, estado vacío, estado de
    error con "Reintentar".

------------------------------------------------------------------------

# 2. Tipos de columna

  Método                         Muestra                                              Alineación
  ------------------------------ ---------------------------------------------------- ----------
  `.texto(titulo, fn)`           Texto; `.principal()` = negrita; `.secundaria()` = muted | Izq.
  `.dobleLinea(titulo, fn1, fn2)` Texto principal + texto secundario pequeño debajo   Izq.
  `.avatar(titulo, nombre, sub)` Avatar con iniciales + nombre + subtexto            Izq.
  `.moneda(titulo, fn)`          `S/ 12.50` con `Formato.moneda`                      Der.
  `.cantidad(titulo, fn, unidad)` `250 g` con `Formato.cantidad` + símbolo           Der.
  `.cantidadConSigno(...)`       `+5 kg` verde / `−2 kg` rojo (movimientos)           Der.
  `.fecha(titulo, fn)` / `.fechaHora(...)` `17/11/2026` / `17/11/2026 09:30`          Izq.
  `.estado(titulo, fn)`          `EstadoBadge`                                        Centro
  `.badge(titulo, fn, mapa)`     Badge de cualquier enum (tipo producto, tipo movimiento…) | Centro
  `.booleano(titulo, fn, siTexto, noTexto)` Badge sí/no (ej. "Vendible" / "Sin receta") | Centro
  `.stock(titulo, actual, minimo, unidad)` `BarraStock` + número                       Izq.
  `.personalizada(titulo, fabricaCelda)` Escape para casos especiales (justificar)  —

Cada columna admite: `.prioridad(1|2|3)` (las de prioridad 3 se ocultan
primero en ventanas angostas), `.ancho(...)`, `.ordenable()`.

------------------------------------------------------------------------

# 3. Acciones por fila (estándar decidido)

## 3.1 Reglas

1.  **Columna "Acciones" fija a la derecha** con **máximo 2 botones de
    ícono** visibles (con tooltip):
    -   **Acción principal**: normalmente *Editar* (o *Ver* si el rol solo
        lee, o lo que sea más usado en esa tabla).
    -   **Acción contextual** (opcional): la segunda más útil para *esa*
        tabla (ej. *Receta*, *Kardex*, *Confirmar*).
2.  **Menú "⋯"** con el resto. Acciones de riesgo en rojo, separadas
    abajo.
3.  **Doble clic** en la fila = acción principal. **Clic derecho** = mismo
    menú que "⋯". **Enter** = acción principal. **Supr** = desactivar /
    quitar (si existe).
4.  **El estado no es un botón**: se ve como badge en su columna; se
    cambia desde "⋯" (con deshacer).
5.  **Acciones que el rol no puede ejecutar no se muestran.** Si la
    tabla queda sin acciones, la columna desaparece.
6.  **Acciones que dependen de la fila** se muestran u ocultan por fila
    (ej.: *Confirmar* solo si la compra está en BORRADOR; *Activar* si
    está inactivo, *Desactivar* si está activo).
7.  Tablas **solo de consulta** (kardex, movimientos de caja, reportes)
    no tienen columna de acciones: clic en la fila abre el **detalle en
    un drawer** de solo lectura.
8.  Tablas **editables** (`EditorLineas`) usan acciones en línea: − / +,
    edición en celda y papelera.

## 3.2 Definición: `AccionFila<T>`

Se define una sola vez por acción; la tabla genera botón, menú, menú
contextual y atajo:

``` java
AccionFila.<InsumoResponse>nueva("Kardex", Iconos.KARDEX)
    .visibleSi(i -> permisos.puede(Roles.ALMACEN))          // rol
    .habilitadaSi(i -> i.estado() == Estado.ACTIVO)          // por fila
    .tipo(TipoAccion.NORMAL)                                  // o PELIGRO
    .confirmar(null)                                          // o texto de confirmación
    .ejecutar(i -> navegador.ir(PaginaMenu.MOVIMIENTOS, FiltroInsumo.de(i.id())));
```

Acciones prefabricadas reutilizables:

-   `AccionFila.editar(fn)` / `AccionFila.ver(fn)` — se intercambian solas
    según el permiso de escritura de la pantalla.
-   `AccionFila.cambiarEstado(getterEstado, fnCambiar)` — muestra
    "Activar" o "Desactivar" según la fila; ejecuta al instante; toast
    con **Deshacer**.

------------------------------------------------------------------------

# 4. Definición tabla por tabla

Leyenda de columnas: **P** = principal (negrita). Prioridad entre
paréntesis cuando no es 1.

## 4.1 Pantallas existentes (se reescriben)

**Usuarios** (`UsuarioResponse`, servidor + paginado)

-   Columnas: Usuario (avatar + "Nombres Apellidos" **P** + `@username`) ·
    Rol (badge) · Estado.
-   Principal: **Editar** (drawer/modal). Contextual: —.
-   "⋯": Cambiar contraseña · Activar/Desactivar.
-   No mostrar *Desactivar* sobre el usuario de la sesión actual
    (confirmar regla en `UsuarioService`).
-   Filtros: búsqueda, estado.

**Roles** → no es tabla: **tarjetas** (ver doc 07). Acciones por
tarjeta: Editar · "⋯" Activar/Desactivar.

**Categorías** (`CategoriaResponse`, local)

-   Columnas: Nombre **P** · Descripción (2, truncada) · Estado.
-   Principal: **Editar** (modal). Contextual: **Ver productos** (navega a
    Productos filtrado por la categoría).
-   "⋯": Activar/Desactivar.
-   Filtros: búsqueda, estado.

**Unidades de medida** → **tarjetas agrupadas por magnitud** (MASA,
VOLUMEN, UNIDAD). Cada tarjeta: símbolo grande, nombre, equivalencia
("1 kg = 1000 g" con `factorBase`), estado. Acciones: Editar · "⋯"
Activar/Desactivar.

**Medios de pago** → **tarjetas** con ícono por `TipoMedioPago`
(efectivo, tarjeta, digital…). Acciones: Editar · "⋯" Activar/Desactivar.

**Productos — lista maestra** (`ProductoResponse`, servidor)

-   Ítems de lista (no tabla ancha): Nombre **P** + categoría (muted) ·
    badge tipo (PREPARADO / REVENTA) · estado.
-   Seleccionar = abre el detalle a la derecha. "⋯": Editar producto ·
    Activar/Desactivar.
-   Filtros: búsqueda, categoría, tipo, estado.

**Productos — variantes del producto seleccionado** (`VarianteResponse`, local)

-   Columnas: Variante **P** · Precio (moneda) · Insumo asociado (solo si
    REVENTA: nombre + símbolo) · Vendible (badge "Vendible" / "Sin receta")
    · Estado.
-   Principal: **Editar** (modal). Contextual: **Receta** (solo
    PREPARADO; abre la pestaña/drawer de receta).
-   "⋯": Activar/Desactivar.

**Recetas** (variantes PREPARADAS, local)

-   Columnas: Producto · Variante **P** · Precio (2) · Vendible (badge).
-   Principal: **Editar receta** (drawer con `EditorLineas`). Sin "⋯".
-   Filtros: búsqueda, "Solo sin receta", categoría.

**Receta — detalle** (`EditorLineas<DetalleRecetaRequest>`)

-   Columnas: Insumo (combo buscable) · Cantidad (editable) · Unidad
    (símbolo, solo lectura).
-   Acciones en línea: papelera. No permite insumo repetido.

**Insumos** (`InsumoResponse`, servidor + paginado)

-   Columnas: Insumo (**P** + descripción muted) · Unidad (símbolo) · Stock
    (`BarraStock` + "1.250 g") · Mínimo (2) · Estado.
-   Principal: **Editar** (modal). Contextual: **Merma/Ajuste** (solo rol
    ALMACEN; abre la operación con el insumo ya elegido).
-   "⋯": Ver kardex · Activar/Desactivar.
-   Filtros: búsqueda, estado, "Solo bajo stock" (también desde la
    `TarjetaKpi`).
-   Arriba: KPIs Total · Bajo stock · Sin stock (doc 07).

**Movimientos / kardex** (`MovimientoInventarioResponse`, servidor + paginado)

-   Columnas: Fecha y hora · Insumo **P** · Tipo (badge: entradas verde,
    salidas/mermas rojo/ámbar) · Cantidad (con signo y color) + unidad ·
    Motivo (2, truncado) · Usuario (3).
-   **Sin columna de acciones.** Clic en la fila → drawer de detalle de
    solo lectura.
-   Filtros: rango de fechas con atajos, tipo, insumo (combo buscable).
    `InsumoController.listarMovimientos(Long idInsumo, MovimientoFiltro, Pageable)`
    ya recibe el insumo como primer parámetro.

**Mermas y ajustes — últimos movimientos del insumo elegido**: tabla
pequeña de solo lectura (fecha, tipo, cantidad, motivo). Sin acciones.

## 4.2 Pantallas pendientes (se construyen ya en JavaFX)

**Clientes** (servidor + paginado)

-   Columnas: Cliente (ícono persona/empresa + nombre o razón social **P**)
    · Documento · Contacto (2) · Estado.
-   Principal: **Editar** (modal con campos condicionales
    PERSONA/EMPRESA). "⋯": Ver ventas (cuando exista) · Activar/Desactivar.

**Proveedores** (servidor + paginado)

-   Columnas: Proveedor **P** · Documento · Contacto (2) · Estado.
-   Principal: **Editar**. "⋯": Ver compras · Activar/Desactivar.

**Compras — listado**

-   Columnas: N.º · Fecha · Proveedor **P** · Total (moneda) · Estado
    (BORRADOR / CONFIRMADA según doc 6).
-   Principal: **Editar** si BORRADOR, **Ver** si CONFIRMADA (cambia por
    fila). Contextual: **Confirmar** (solo BORRADOR, con confirmación que
    explica que sube el stock y ya no se puede editar).
-   "⋯": según reglas del doc 7 §16 (ej. anular/eliminar borrador si existe).

**Compra — detalle** (`EditorLineas`)

-   Columnas: Insumo (combo buscable) · Cantidad · Unidad de compra
    (combo, misma magnitud que el insumo; si no, el backend responde
    `UNIDAD_INCOMPATIBLE`) · Costo unitario · Subtotal (2, provisional).
-   Acciones en línea: papelera. Totales abajo (los definitivos del
    Service).

**Historial de ventas**

-   Columnas: N.º · Fecha y hora · Cliente (2) · Cajero (3) · Total · Medios
    de pago (2, íconos) · Estado.
-   Principal: **Ver ticket** si CONFIRMADA; **Continuar** si EN_PROCESO.
    "⋯": Reimprimir ticket.
-   Filtros: rango de fechas, estado, cajero (solo ADMIN), búsqueda por
    N.º/cliente.

**POS — carrito** (`EditorLineas`)

-   Columnas: Producto · Variante **P** · Cantidad (− / +) · Precio ·
    Subtotal.
-   Acciones en línea: − / + / papelera. Sin "⋯".

**POS — pagos** (`EditorLineas` dentro del modal de cobro)

-   Columnas: Medio de pago · Monto. Acción: papelera. Abajo: Total ·
    Pagado · **Vuelto** (calculado por el Service al confirmar; provisional
    en pantalla).

**Movimientos de caja**

-   Columnas: Fecha y hora · Tipo (Ingreso/Egreso badge) · Concepto **P** ·
    Monto (con signo) · Usuario (2).
-   Sin acciones (los movimientos no se editan). Clic → detalle.

**Sesiones de caja (reporte)**

-   Columnas: Apertura · Cierre · Cajero · Monto inicial · Esperado ·
    Contado · Diferencia (verde/rojo).
-   Sin acciones; clic → detalle de la sesión.

**Reportes (ventas, productos vendidos, compras, inventario)**

-   Solo lectura, columnas según cada reporte (doc 3 CU-17/CU-18). Sin
    columna de acciones; acción de página **Exportar**.

------------------------------------------------------------------------

# 5. Criterio de terminado

-   Todas las tablas de §4 usan `TablaDatos` o `EditorLineas` y se ven
    iguales en estilo.
-   Ninguna tabla tiene más de 2 botones visibles por fila.
-   Doble clic, clic derecho, Enter y Supr funcionan en todas las tablas
    con acciones.
-   Un usuario de solo lectura no ve acciones de escritura en ninguna
    tabla.
