# 05 · Librería de componentes

Objetivo: **escribir cada cosa una sola vez** y usarla en todo el
sistema. Si la tabla de Insumos y la de Usuarios se ven distintas, es un
error: ambas son `TablaDatos`.

Regla: **las pantallas solo combinan componentes**. Si una pantalla
necesita algo que un componente no hace, se mejora el componente (y se
agrega a la Galería), no se resuelve en la pantalla.

Las APIs de este documento son **propuestas de diseño**: se pueden
ajustar al implementar, pero manteniendo la idea (declarativo, tipado,
sin repetir código).

------------------------------------------------------------------------

# 1. Mapa de niveles

``` text
Tokens (doc 02)
  └─ Básicos        Boton, Icono, Badge, EstadoBadge, Avatar, Chip, Switch, Separador, Tooltip
      └─ Entradas   CampoTexto, CampoPassword, CampoArea, CampoNumero, CampoMoneda, CampoCantidad,
                    CampoFecha, RangoFechas, ComboBuscable, ComboEnum, SegmentedControl, CampoBusqueda
          └─ Bloques    CampoFormulario, Formulario, BarraFiltros, BarraAcciones, Paginador, Tarjeta,
                        TarjetaKpi, BarraStock, EncabezadoPagina, Seccion, Pestanas
              └─ Overlays   Modal, ModalFormulario, Drawer, Confirmacion, Toast, Popover, MenuAcciones
              └─ Complejos  TablaDatos, EditorLineas, VistaMaestroDetalle, Wizard, PaletaComandos, ListaTarjetas
                  └─ Plantillas  PantallaLista, PantallaTarjetas, PantallaMaestroDetalle, PantallaDocumento,
                                 PantallaOperacion, PantallaDashboard
                      └─ Pantallas (ui/modulos/...)
Infraestructura (transversal): Tareas, Navegador, Permisos, Errores, Atajos, Preferencias, Formato,
                               Movimiento, Duraciones, Iconos, Tema, Tokens
```

------------------------------------------------------------------------

# 2. Básicos

  Componente     Qué es / variantes                                                  Notas
  -------------- ------------------------------------------------------------------- -----------------------------------------
  `Boton`        `primario`, `secundario`, `fantasma`, `peligro`, `exito`; tamaños `sm`, `md`, `lg`; con ícono, solo ícono (circular) | Estado **cargando** (spinner, mismo ancho, bloqueado). Tooltip con atajo.
  `Icono`        Envoltura de Ikonli con tamaños 16/20/32/48                          Usa `Iconos.*`
  `Badge`        Pastilla de texto con color semántico (`neutro`, `exito`, `advertencia`, `peligro`, `info`, `primario`) |
  `EstadoBadge`  Badge para `Estado` (ACTIVO verde, INACTIVO gris) y otros enums de estado (BORRADOR, CONFIRMADA, EN_PROCESO, ABIERTA, CERRADA) | Un solo mapa enum → color/texto/ícono
  `Avatar`       Círculo con iniciales y color derivado del nombre                    Usuarios, menú de usuario
  `Chip`         Etiqueta con "x" opcional                                            Filtros activos
  `Switch`       Interruptor animado                                                  Preferencias, filtros sí/no
  `Separador`, `Tooltip`  Estilo único                                                |

Ejemplo:

``` java
Boton.primario("Nuevo insumo", Iconos.MAS).alPulsar(this::nuevo).atajo("Shortcut+N");
Boton.peligro("Cerrar caja").cargando(true);
EstadoBadge.de(Estado.ACTIVO);
```

------------------------------------------------------------------------

# 3. Entradas

Todas comparten: altura, radio, borde, foco con `-dm-primario`, estado
de error (borde rojo), estado deshabilitado, placeholder y **ancho según
contenido esperado**.

  Componente         Valor que devuelve        Detalles
  ------------------ ------------------------- ---------------------------------------------------------------
  `CampoTexto`       `String` (recortado)      Límite de caracteres opcional con contador
  `CampoPassword`    `String`                  Botón mostrar/ocultar, aviso Bloq Mayús
  `CampoArea`        `String`                  Crece hasta N líneas
  `CampoNumero`      `BigDecimal`              Acepta coma o punto; mín/máx; decimales; flechas ↑↓
  `CampoMoneda`      `BigDecimal`              Prefijo "S/", 2 decimales, alineado a la derecha
  `CampoCantidad`    `BigDecimal` + unidad     Muestra el símbolo de la unidad al lado ("250 g")
  `CampoFecha`       `LocalDate`               DatePicker con estilo propio, formato dd/MM/yyyy
  `RangoFechas`      `desde`, `hasta`          Atajos: Hoy, Ayer, 7 días, Este mes, Mes anterior, Personalizado
  `ComboBuscable<T>` `T`                       Escribir filtra; muestra texto principal + secundario (ej. "Leche entera · L"); carga local o desde Controller
  `ComboEnum<E>`     `E`                       Textos legibles por enum (`MASA` → "Masa")
  `SegmentedControl<E>` `E`                    Botones unidos para 2–4 opciones (Merma / Ajuste entrada / Ajuste salida)
  `CampoBusqueda`    `String` (con debounce)   Ícono lupa, spinner, "x", Esc limpia, `Ctrl+F` (doc 04 §1)

------------------------------------------------------------------------

# 4. Bloques

  Componente          Qué hace
  ------------------- ------------------------------------------------------------------------------------
  `CampoFormulario`   Etiqueta (+ `*` si obligatorio) + entrada + ayuda + error animado. Conoce su `clave` (para mapear `DetalleError.campo()`)
  `Formulario`        Grilla de `CampoFormulario` en 1 o 2 columnas; recolecta valores; validación de UI (obligatorio, formato); `mostrarErrores(NegocioException)`; detecta cambios sin guardar
  `BarraFiltros`      Declarativa: `.busqueda(...)`, `.combo(...)`, `.check(...)`, `.rango(...)`; emite un evento "filtros cambiaron"; chips de activos; "Limpiar filtros"; "Más filtros"
  `BarraAcciones`     Acciones de página (Nuevo, Exportar, etc.) alineadas a la derecha; oculta las que el rol no permite
  `EncabezadoPagina`  Título + subtítulo/contador + `BarraAcciones`
  `Paginador`         "1–20 de 134 ‹ ›" + tamaño de página
  `Tarjeta`           Superficie con radio, sombra, padding; variantes `interactiva` (hover + clic) y `seleccionada`
  `TarjetaKpi`        Ícono + título + número grande (cuenta animado) + variación/ayuda; puede ser clicable (aplica filtro)
  `BarraStock`        Barra horizontal stock actual vs mínimo: verde (sobrado), ámbar (cerca del mínimo), rojo (≤ mínimo), gris (inactivo)
  `Seccion`           Título de sección + contenido (dentro de drawers y páginas)
  `Pestanas`          Tabs con estilo propio y animación de subrayado

Ejemplo de `BarraFiltros`:

``` java
filtros = BarraFiltros.nueva()
    .busqueda("Buscar insumo…")
    .combo("Estado", ComboEnum.de(Estado.class)).porDefecto(Estado.ACTIVO)
    .check("Solo bajo stock")
    .alCambiar(f -> tabla.recargar());
```

------------------------------------------------------------------------

# 5. Overlays

  Componente          Qué hace
  ------------------- -----------------------------------------------------------------------------------
  `Modal`             Contenedor centrado dentro de la ventana (sobre `ModalPane` de AtlantaFX), velo oscuro + desenfoque, Esc cierra, foco atrapado dentro
  `ModalFormulario<R>` `Modal` + `Formulario` + botones Cancelar / Guardar (/ Guardar y crear otro); ejecuta el guardado con `Tareas`; pinta errores; devuelve el resultado
  `Drawer`            Panel lateral derecho (ancho 480–640 px) para formularios grandes, detalle de registros o pestañas
  `Confirmacion`      Diálogo con título, consecuencia, tipo (`normal`, `peligro`) y texto del botón ("Confirmar compra")
  `Toast`             Notificación arriba a la derecha: `exito`, `error`, `info`, `advertencia`; con acción opcional ("Deshacer"); se apilan; auto-cierre con barra de tiempo
  `Popover`           Contenido flotante anclado (más filtros, detalle rápido)
  `MenuAcciones`      Menú "⋯" / clic derecho a partir de una lista de `AccionFila` (doc 06)

Ejemplo de `ModalFormulario`:

``` java
ModalFormulario.<CategoriaRequest>nuevo(existente == null ? "Nueva categoría" : "Editar categoría")
    .campo(CampoFormulario.texto("nombre", "Nombre").obligatorio().valor(existente, CategoriaResponse::nombre))
    .campo(CampoFormulario.area("descripcion", "Descripción").valor(existente, CategoriaResponse::descripcion))
    .construir(v -> new CategoriaRequest(v.texto("nombre"), v.textoONulo("descripcion")))
    .guardar(req -> existente == null ? ctrl.crear(req) : ctrl.actualizar(existente.id(), req))
    .guardarYCrearOtro(existente == null)
    .alGuardar(resp -> { Toast.exito("Categoría guardada"); tabla.recargarYResaltar(resp.id()); })
    .abrir();
```

Las claves `"nombre"`, `"descripcion"` deben coincidir con los nombres
de campo que el backend pone en `DetalleError.campo()`. Si no
coinciden, se agrega un mapeo en el formulario.

------------------------------------------------------------------------

# 6. Complejos

## 6.1 `TablaDatos<T>`

El componente más importante. Definido en detalle en el **doc 06**.
Resumen: columnas tipadas, acciones por fila, selección, orden, modos
local/servidor, paginación, estados (cargando/vacía/error), resaltar
fila, prioridad de columnas, doble clic, menú contextual, teclado.

## 6.2 `EditorLineas<T>`

Tabla editable para detalles de documentos: **receta** (insumo +
cantidad), **compra** (insumo + cantidad + unidad + costo), **venta/POS**
(variante + cantidad + precio), **pagos** (medio + monto).

-   Agregar línea con un `ComboBuscable` arriba (escribir + Enter agrega).
-   Edición directa en celda (cantidad, costo). Tab pasa a la siguiente.
-   Botones − / + para cantidad cuando aplica; ícono papelera para quitar
    (con deshacer).
-   Evita duplicados si la regla lo pide (ej.: receta no repite insumo:
    en vez de duplicar, enfoca la línea existente).
-   Fila de **totales** fija abajo. Los totales definitivos los calcula
    el **Service** (regla del doc 9, etapa 8); la UI puede mostrar un
    cálculo provisional mientras se edita y reemplazarlo por el del
    Service al guardar.
-   Validación por línea (cantidad > 0, etc.) con el mismo estilo de
    error.

## 6.3 `VistaMaestroDetalle<M, D>`

Lista a la izquierda (con buscador y filtros) + panel de detalle a la
derecha. Al seleccionar en la lista, el detalle entra con animación. Se
usa en Productos → Variantes/Receta, y luego en Compras/Ventas si
conviene.

## 6.4 `Wizard`

Pasos numerados con indicador de progreso, botones Atrás / Siguiente /
Finalizar, validación por paso. Se usa en el **cierre de caja** (contar
→ revisar diferencia → confirmar) y donde haga falta.

## 6.5 `PaletaComandos`

`Ctrl+K`: buscador global de páginas (de `PaginaMenu`, filtradas por
rol) y acciones rápidas ("Nuevo insumo", "Abrir caja", "Cambiar tema").

## 6.6 `ListaTarjetas<T>`

Cuadrícula responsiva de `Tarjeta` para catálogos pequeños (medios de
pago, roles, unidades). Comparte con `TablaDatos` la búsqueda, los
estados y las `AccionFila`.

------------------------------------------------------------------------

# 7. Plantillas de pantalla

Las plantillas arman una pantalla completa a partir de componentes.
Cada pantalla de `ui/modulos/` **extiende una plantilla** (doc 07 dice
cuál usa cada una).

  Plantilla                 Contenido                                                               Pantallas
  ------------------------- ----------------------------------------------------------------------- ------------------------------------
  `PantallaLista<T>`        Encabezado + filtros + `TablaDatos` + modal/drawer de edición           Usuarios, Categorías, Clientes, Proveedores, Historiales
  `PantallaTarjetas<T>`     Encabezado + búsqueda + `ListaTarjetas` + modal                         Medios de pago, Roles, Unidades
  `PantallaMaestroDetalle`  `VistaMaestroDetalle`                                                   Productos
  `PantallaDocumento`       Encabezado del documento + `EditorLineas` + panel de totales + acciones de estado | Registrar compra, (detalle de venta)
  `PantallaOperacion`       Selección + vista previa + confirmación (formulario guiado)            Mermas y ajustes, Apertura de caja
  `PantallaDashboard`       Rango de fechas + `TarjetaKpi` + gráficos + tablas                     Inicio, Reportes

Ejemplo — una pantalla CRUD completa:

``` java
@Component @Lazy
public class PantallaCategorias extends PantallaLista<CategoriaResponse> {

    private final CategoriaController ctrl;

    @Override protected void configurar(ConfigLista<CategoriaResponse> c) {
        c.pagina(PaginaMenu.CATEGORIAS)
         .titulo("Categorías").icono(Iconos.CATEGORIA)
         .escritura(Roles.ADMINISTRADOR)
         .origenLocal(ctrl::listar)
         .busquedaPor(CategoriaResponse::nombre, CategoriaResponse::descripcion)
         .filtroEstado(CategoriaResponse::estado)
         .columnas(t -> t
             .texto("Nombre", CategoriaResponse::nombre).principal()
             .texto("Descripción", CategoriaResponse::descripcion).secundaria().prioridad(2)
             .estado("Estado", CategoriaResponse::estado))
         .accionPrincipal(AccionFila.editar(this::abrirFormulario))
         .acciones(AccionFila.cambiarEstado(CategoriaResponse::estado,
                       (x, e) -> ctrl.cambiarEstado(x.id(), new EstadoRequest(e))))
         .nuevo("Nueva categoría", () -> abrirFormulario(null))
         .vacio("Aún no hay categorías", "Crea la primera para organizar tus productos");
    }
}
```

------------------------------------------------------------------------

# 8. Infraestructura

  Clase           Responsabilidad
  --------------- -------------------------------------------------------------------------------------------------
  `Tareas`        `Tareas.ejecutar(() -> ctrl.listar(), ok -> ..., error -> ...)` sobre `javafx.concurrent.Task` + un `ExecutorService` propio. Captura `NegocioException` y la pasa a `Errores`. Permite **cancelar** (búsqueda, salir de la página). Reemplaza a `SwingWorker` del doc 8 §9.
  `Errores`       Traduce excepciones: `ValidacionException` → errores en campos; otras `NegocioException` → toast/alerta con `Dialogos.construirMensaje` (se reutiliza esa lógica y su test); errores inesperados → toast genérico + log.
  `Navegador`     Cambia de página (con animación), mantiene historial, abre páginas con parámetros ("Movimientos filtrado por insumo X"), llama `alMostrar`/`alOcultar`.
  `Permisos`      `puede(Roles...)` a partir de `SesionUsuario`; usado por acciones, botones y menú.
  `Atajos`        Registro de atajos por página y globales.
  `Preferencias`  Tema, reducir animaciones, recordar usuario, tamaño de ventana, sidebar colapsado (`java.util.prefs`).
  `Formato`       Se mantiene la clase actual (`cantidad`, `moneda`) y se agregan fechas (`dd/MM/yyyy`, `dd/MM/yyyy HH:mm`) y enums legibles.
  `Movimiento`, `Duraciones`  Animaciones (doc 03).
  `Iconos`, `Tema`, `Tokens`  Diseño (doc 02).

------------------------------------------------------------------------

# 9. Galería de componentes

Pantalla **solo para desarrollo** (`ui/galeria/GaleriaComponentes`,
accesible con un argumento `--galeria` o desde la paleta en modo
desarrollo) que muestra **todos** los componentes en **todos** sus
estados (normal, hover, foco, error, deshabilitado, cargando, vacío) y
en **modo claro y oscuro**.

-   Es la forma de revisar que todo se vea igual y bonito antes de usarlo
    en pantallas.
-   Cada componente nuevo o modificado **se agrega a la Galería** en la
    misma tarea.
-   Sirve como captura para el informe y la sustentación.

------------------------------------------------------------------------

# 10. Pruebas

-   La lógica sin UI de los componentes (debounce, mapeo de
    `DetalleError` a campos, formato, armado de filtros, cálculo de
    "1–20 de 134") se escribe en clases separables y se prueba con
    JUnit, igual que hoy `DialogosTest`.
-   Opcional: **TestFX** para pruebas de interacción de componentes clave
    (`TablaDatos`, `ModalFormulario`).

------------------------------------------------------------------------

# 11. Criterio de terminado

-   Todos los componentes de este documento existen, están en la Galería
    y se ven bien en claro y oscuro.
-   `PantallaCategorias` completa (lista, búsqueda, filtro, nuevo,
    editar, activar/desactivar con deshacer) ocupa **menos de ~80
    líneas**.
-   Ninguna pantalla en `ui/modulos/` usa `new TableView`, `new Button`,
    `new Dialog`, `new Alert` ni `Platform.runLater` directamente
    (todo pasa por componentes e infraestructura).
