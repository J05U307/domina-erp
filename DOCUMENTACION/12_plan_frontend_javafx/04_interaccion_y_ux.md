# 04 · Interacción y UX

Objetivo: que usar la app sea **natural**, con la menor cantidad de
pasos posible, y que siempre quede claro qué está pasando. Estas reglas
aplican a **todas** las pantallas; los componentes del doc 05 ya las
traen implementadas, así que las pantallas las obtienen gratis.

------------------------------------------------------------------------

# 1. Búsqueda en vivo (sin botón Buscar)

-   **No existe botón "Buscar" en ninguna pantalla.**
-   El `CampoBusqueda` filtra **mientras se escribe**, con una espera
    (*debounce*) de **250 ms** desde la última tecla, para no consultar
    la base de datos en cada letra.
-   Cada búsqueda nueva **cancela la anterior** (`Tareas` con
    cancelación). Así nunca aparece el resultado de una búsqueda vieja
    encima de una nueva.
-   Mientras busca, se muestra un spinner pequeño dentro del campo (no se
    bloquea la tabla).
-   Botón "x" dentro del campo para limpiar; **Esc** también limpia.
-   **Ctrl+F** lleva el foco al buscador de la página.
-   El texto coincidente se **resalta** en la tabla (negrita o fondo
    suave) cuando la tabla es local.
-   Dos modos, transparentes para la pantalla:
    -   **Local**: listas cortas (categorías, unidades, medios de pago,
        roles). Se cargan una vez y se filtran en memoria
        (`FilteredList`), instantáneo.
    -   **Servidor**: listas que el backend ya pagina con `Page`
        (insumos, usuarios, productos, movimientos; luego clientes,
        proveedores, compras, ventas). Se llama al Controller con el
        filtro.

------------------------------------------------------------------------

# 2. Filtros

-   Combos, checks, switches y fechas **se aplican al cambiar**, sin
    botón.
-   Los filtros viven en una `BarraFiltros` sobre la tabla, en una sola
    línea (si no caben, los menos usados van en un botón "Más filtros"
    que abre un popover).
-   Cada filtro activo aparece como **chip** con "x" para quitarlo, más
    un enlace **"Limpiar filtros"** cuando hay alguno.
-   **Contador de resultados** visible: "134 insumos" / "3 de 134".
-   **Rango de fechas con atajos:** Hoy · Ayer · Últimos 7 días · Este
    mes · Mes anterior · Personalizado.
-   Las tarjetas KPI también filtran: clic en "Bajo stock: 5" aplica ese
    filtro.
-   Los filtros elegidos **se recuerdan** mientras la app está abierta
    (al volver a la página siguen igual).
-   Navegación entre pantallas con filtro: "Ver kardex" desde un insumo
    abre Movimientos ya filtrado por ese insumo (chip visible y
    quitable).

------------------------------------------------------------------------

# 3. Paginación

-   Solo en listas de servidor. Paginador compacto bajo la tabla:
    `1–20 de 134   ‹  ›` + selector de tamaño (20 / 50 / 100).
-   Cambiar búsqueda o filtros **vuelve a la página 1**.
-   La tabla mantiene su altura al cambiar de página (no salta el
    layout); mientras carga, muestra esqueleto.
-   Atajos: `Alt+AvPág` / `Alt+RePág` para página siguiente/anterior (`Alt+←` es "atrás" del Navegador).

------------------------------------------------------------------------

# 4. Formularios

## 4.1 Dónde se abre cada formulario

  Tamaño / tipo                                       Contenedor
  --------------------------------------------------- -------------------------------------------
  Hasta ~6 campos, sin listas internas                **Modal** centrado
  Más campos, pestañas o listas internas              **Drawer** (panel lateral derecho)
  Documentos con líneas (compra, venta)               **Página completa**
  Operaciones guiadas por pasos (cierre de caja)      **Wizard** (modal o página por pasos)

## 4.2 Comportamiento

-   Al abrir, el **foco va al primer campo**.
-   **Enter** guarda (en áreas de texto, `Ctrl+Enter`). **Esc** cierra.
    **Tab** recorre los campos en orden lógico.
-   Campos obligatorios marcados con `*` en la etiqueta.
-   **Validación:** al salir del campo; después del primer error, en vivo
    mientras se escribe. Mensaje **debajo del campo**, en rojo, con ícono.
-   El botón Guardar **siempre está habilitado**; al pulsarlo con
    errores, se marcan todos, el foco va al primero y el formulario hace
    `sacudir` (doc 03).
-   Los errores del backend (`ValidacionException` con `DetalleError`)
    se pintan **en el campo que corresponde** (`DetalleError.campo()` =
    nombre del campo en el formulario). Errores sin campo se muestran
    como alerta arriba del formulario.
-   Mientras se guarda, el botón muestra spinner y se bloquea (evita
    doble clic, regla del doc 8 §9).
-   **Cambios sin guardar:** si se intenta cerrar con cambios, se
    pregunta "¿Descartar cambios?".
-   **"Guardar y crear otro"** en formularios de carga frecuente
    (insumos, productos, variantes, clientes): guarda, limpia y deja el
    foco en el primer campo.
-   Valores por defecto sensatos (estado ACTIVO, fecha de hoy, unidad más
    usada).
-   Números: `CampoNumero`/`CampoMoneda` aceptan coma o punto decimal,
    no aceptan letras, muestran formato al salir (`Formato.moneda`).
-   Selección de entidades (insumo, producto, proveedor, cliente):
    **`ComboBuscable`** — se escribe y la lista se filtra.
-   Campos condicionales: se muestran u ocultan con animación según otra
    selección (ej.: REVENTA muestra "Insumo asociado"; PERSONA/EMPRESA
    en clientes).

------------------------------------------------------------------------

# 5. Feedback al usuario

-   **Toast de éxito** tras cada acción: "Categoría guardada".
-   **Deshacer en lugar de confirmar** para acciones reversibles
    (activar/desactivar): se hace al instante y el toast ofrece
    **"Deshacer"** durante ~6 s (vuelve a llamar a `cambiarEstado`).
-   **Confirmación solo para acciones irreversibles o críticas:**
    confirmar compra, confirmar venta, cerrar caja, anular. El diálogo
    dice la **consecuencia** ("Se sumará el stock de 5 insumos. La
    compra ya no podrá editarse.") y el botón es del color del riesgo.
-   **Fila nueva o editada:** se resalta un instante en la tabla y se
    hace scroll hasta ella.
-   **Estados de cada pantalla:**
    -   Cargando → esqueleto (no spinner gigante).
    -   Vacía sin filtros → ilustración + texto + botón "Crear la
        primera categoría".
    -   Vacía con filtros → "No hay resultados para «café»" + "Limpiar
        filtros".
    -   Error → mensaje + botón "Reintentar".
-   **Errores de negocio** (`NegocioException`): toast de error o alerta
    en el formulario, nunca un `JOptionPane` genérico.

------------------------------------------------------------------------

# 6. Navegación y atajos

  Atajo                    Acción
  ------------------------ -----------------------------------------------
  `Ctrl+K`                 Paleta de comandos: ir a cualquier página o acción ("nuevo insumo")
  `Ctrl+N`                 Nuevo (en la página actual)
  `Ctrl+F`                 Ir al buscador
  `F5`                     Refrescar
  `Enter` (en tabla)       Acción principal de la fila
  `Supr` (en tabla)        Acción de desactivar/eliminar si existe (con deshacer o confirmación)
  `Esc`                    Cerrar modal/drawer/paleta, limpiar búsqueda
  `Alt+RePág` / `Alt+AvPág` Página anterior / siguiente de la tabla
  `F2`                     (POS) Ir a cobrar · `F3` buscar producto (definir en la etapa de ventas)

-   Los atajos se muestran en los tooltips ("Nuevo · Ctrl+N").
-   Los atajos se registran con la clase `Atajos` (usa
    `KeyCombination.SHORTCUT_DOWN`, funciona en Windows y Linux).

------------------------------------------------------------------------

# 7. Shell y sesión

-   **Sidebar** colapsable (solo íconos ↔ íconos + texto), con grupos por
    módulo en acordeón (según `PaginaMenu` y el rol), indicador del ítem
    activo y tooltip con el nombre cuando está colapsado.
-   **Topbar:** título de la página + breadcrumb ("Inventario ›
    Insumos"), botón de paleta (`Ctrl+K`), cambio de tema y **menú de
    usuario** (avatar con iniciales, nombre, rol, "Cambiar contraseña",
    "Reducir animaciones", "Cerrar sesión").
-   **Inicio** por rol como primera página (doc 07).
-   Cerrar sesión pide confirmación solo si hay cambios sin guardar o una
    venta en curso.
-   **Permisos:** las acciones que el rol no puede usar **no se
    muestran**. Las pantallas de solo lectura muestran "Ver" en lugar de
    "Editar" y no muestran "Nuevo". El Service sigue validando siempre.

------------------------------------------------------------------------

# 8. Login

-   Pantalla dividida: lado de marca (imagen/ilustración café, logo,
    frase) y lado del formulario.
-   Foco inicial en usuario (o en contraseña si se recuerda el usuario).
-   **Enter** inicia sesión; botón mostrar/ocultar contraseña; aviso de
    **Bloq Mayús activado**; casilla "Recordar usuario".
-   Error: mensaje bajo el formulario + `sacudir`; no se borra el
    usuario.
-   Mientras valida, botón con spinner.

------------------------------------------------------------------------

# 9. Ventana y tamaños

-   Tamaño mínimo 1024 × 640. Se recuerda tamaño y posición de la
    ventana al cerrar.
-   Tablas: cuando la ventana es angosta, se ocultan columnas de menor
    prioridad (cada columna tiene prioridad 1–3, doc 06).
-   Todo el contenido de página tiene un ancho máximo cómodo en
    formularios (no campos de 1.500 px de ancho).

------------------------------------------------------------------------

# 10. Criterio de terminado

-   Ninguna pantalla tiene botón "Buscar" ni "Aplicar filtros".
-   Escribir rápido en el buscador no muestra resultados desordenados.
-   Todos los formularios cumplen §4.2 (foco, Enter, Esc, errores en
    campo, doble clic bloqueado).
-   Cada pantalla muestra sus cuatro estados (cargando, datos, vacía,
    error).
