# 09-2 · Fase 1 — Sistema de diseño y componentes

**Objetivo de la fase:** tener la librería completa de componentes,
estilada con tokens, animada, probada y visible en la Galería, **antes**
de construir pantallas.

**Referencias:** docs [02](02_sistema_de_diseno_tokens.md),
[03](03_animaciones.md), [04](04_interaccion_y_ux.md),
[05](05_componentes.md), [06](06_tablas_y_acciones_por_fila.md).

**Reparto sugerido:** 1.1–1.3 una persona (base común). Luego: persona A
→ 1.4 + 1.5; persona B → 1.6 + 1.7; persona C → 1.8; 1.9 y 1.10 cuando
1.4–1.8 estén listos.

**Regla:** cada componente se entrega con (1) clase Java con Javadoc y
ejemplo, (2) su bloque en `componentes.css`, (3) su sección en la
Galería en todos sus estados, (4) test JUnit de su lógica sin UI cuando
la tenga.

------------------------------------------------------------------------

## Tarea 1.1 — Tokens y hojas de estilo base

**Archivos:** `resources/ui/css/tokens-claro.css`, `tokens-oscuro.css`,
`base.css`, `utilidades.css`, `componentes.css` (cabeceras de sección).

**Pasos:**

1.  `tokens-claro.css` y `tokens-oscuro.css`: bloque `.root { ... }` con
    **todos** los tokens `-dm-*` de la tabla del doc 02 §3.1 y el puente a
    AtlantaFX del doc 02 §3.2.
    -   Abrir el CSS de PrimerLight dentro del jar de AtlantaFX (o su
        repositorio) y listar las variables `-color-*` que usa; mapear
        **todas** las de fondo, texto, borde, acento, éxito, peligro y
        advertencia a nuestros tokens.
    -   Ambos archivos tienen **exactamente las mismas claves**.
2.  `base.css`:
    -   `.root`: `-fx-font-family: "Inter", "Segoe UI", "Noto Sans", sans-serif; -fx-font-size: 14px; -fx-background-color: -dm-fondo; -fx-text-fill: -dm-texto;`
    -   Clases tipográficas `.texto-display`, `.texto-titulo`,
        `.texto-subtitulo`, `.texto-cuerpo`, `.texto-etiqueta`,
        `.texto-pequeno` (doc 02 §4).
    -   Scrollbars finas y redondeadas (`.scroll-bar`, `.thumb`,
        `.track`) usando `-dm-borde-fuerte`.
    -   Selección de texto con `-dm-primario-suave`.
    -   Anillo de foco visible y consistente (`:focused` con borde
        `-dm-primario`).
3.  `utilidades.css`: clases del doc 02 §6.
4.  `componentes.css`: solo cabeceras comentadas por componente
    (`/* ===== Boton ===== */`), que se rellenan en cada tarea.

**Verificación:** `grep -nE "#[0-9a-fA-F]{3,8}|rgba?\(" resources/ui/css/*.css`
solo encuentra resultados en `tokens-*.css`.

**Terminado cuando:** cambiar `-dm-primario` en `tokens-claro.css`
cambia el color de un `Button` y de un `TextField` enfocado del tema
AtlantaFX sin tocar nada más.

------------------------------------------------------------------------

## Tarea 1.2 — Utilidades de diseño y movimiento

**Archivos nuevos:** `ui/tema/Tokens.java`, `ui/tema/Iconos.java`,
`ui/tema/Duraciones.java`, `ui/tema/Movimiento.java`.

**`Tokens`:** constantes `double ESPACIO_XS=4, SM=8, MD=12, LG=16, XL=24, XXL=32`; `ANCHO_SIDEBAR=260`, `ANCHO_SIDEBAR_COLAPSADO=72`, `ALTO_TOPBAR=60`, `ANCHO_DRAWER=560`, `ANCHO_MODAL_SM=420`, `ANCHO_MODAL_MD=560`.

**`Iconos`:**

-   Constantes `Ikon` con nombre en español para **cada** ícono que use la
    app (doc 02 §7): páginas del menú y acciones (`MAS`, `EDITAR`,
    `ELIMINAR`, `BUSCAR`, `CERRAR`, `MAS_OPCIONES`, `FILTRO`, `REFRESCAR`,
    `EXPORTAR`, `IMPRIMIR`, `OJO`, `OJO_CERRADO`, `ALERTA`, `EXITO`,
    `ERROR`, `INFO`, `SOL`, `LUNA`, `SALIR`, `LLAVE`, `MENOS`, `KARDEX`,
    `RECETA`, `CALENDARIO`, `FLECHA_IZQ`, `FLECHA_DER`, `CHEVRON_ABAJO`,
    `DESHACER`, `ACTIVAR`, `DESACTIVAR`, `USUARIO`, `EMPRESA`,
    `EFECTIVO`, `TARJETA`, `DIGITAL`).
-   `FontIcon crear(Ikon, int tamano)` con clase CSS `dm-icono`.
-   Ninguna otra clase usa `Feather.X` directamente.

**`Duraciones`:** `RAPIDA=120ms`, `NORMAL=200ms`, `LENTA=300ms`,
`CONTEO=600ms` como `Duration`; si `Preferencias.reducirAnimaciones()` es
true, todas devuelven `Duration.ZERO`.

**`Movimiento`** (doc 03 §2.1):

-   `entrar(Node)`: opacidad 0→1 y `translateY` 8→0, `NORMAL`, `EASE_OUT`.
-   `salir(Node, Runnable alTerminar)`.
-   `sacudir(Node)`: usar `atlantafx.base.util.Animations.shakeX`.
-   `resaltar(Node)`: agrega pseudo-clase `:resaltada` y la quita a los
    800 ms (el color lo pone el CSS con transición).
-   `pulso(Node)`: `Animations.pulse`.
-   `contar(Labeled, BigDecimal desde, BigDecimal hasta, Function<BigDecimal,String> formato)`: `Timeline` con `DoubleProperty` intermedio.
-   `anchura(Region, double nuevoAncho)`: anima `prefWidth`.
-   `cruzarTema(Scene, Runnable cambiar)`: `snapshot` de la raíz → `ImageView` encima → `cambiar.run()` → fade out del `ImageView`.
-   Cada método guarda la animación activa del nodo en
    `node.getProperties()` y la detiene si se lanza otra en el mismo nodo.

**Pruebas:** `Duraciones` con reducir = true devuelve cero.

**Terminado cuando:** las clases existen y se usan desde la Galería
(1.3) con un botón por animación.

------------------------------------------------------------------------

## Tarea 1.3 — Galería de componentes

**Archivos nuevos:** `ui/galeria/GaleriaComponentes.java`,
`ui/galeria/SeccionGaleria.java`.
**Modificar:** `DominaFxApp` (argumento `--galeria`).

**Pasos:**

1.  Si los argumentos contienen `--galeria`, `start()` muestra la Galería
    en vez del login (Spring igual arranca; algunos componentes como
    `ComboBuscable` pueden usar datos reales).
    -   Ejecutar: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--galeria`.
2.  Layout: lista de secciones a la izquierda (índice) + contenido con
    scroll a la derecha; arriba un botón **claro/oscuro** y un switch
    **reducir animaciones**.
3.  `SeccionGaleria`: título + descripción + ejemplos en filas
    etiquetadas ("Normal", "Hover (pasar el mouse)", "Deshabilitado",
    "Error", "Cargando").
4.  Sección inicial "Tokens": muestras de cada color `-dm-*` (rectángulo
    + nombre), escala tipográfica, escala de espacios, radios, sombras.
5.  Sección "Animaciones": un botón por método de `Movimiento`.

**Terminado cuando:** la Galería abre con `--galeria`, cambia de tema
con animación y muestra tokens y animaciones.

------------------------------------------------------------------------

## Tarea 1.4 — Componentes básicos

**Archivos nuevos (paquete `ui/componentes/basicos`):** `Boton.java`,
`Tono.java`, `Badge.java`, `EstadoBadge.java`, `Estados.java`,
`Avatar.java`, `Chip.java`, `Switch.java`.

**`Boton extends Button`:**

-   Fábricas: `primario(texto, Ikon)`, `secundario(...)`, `fantasma(...)`,
    `peligro(...)`, `exito(...)`, `icono(Ikon, String tooltip)` (circular,
    solo ícono). El `Ikon` es opcional (sobrecargas sin ícono).
-   Fluidos: `.tamano(Tamano.SM|MD|LG)`, `.alPulsar(Runnable)`,
    `.tooltip(String)`, `.atajo(String textoAtajo)` (solo agrega
    "· Ctrl+N" al tooltip; el registro real es de `Atajos`).
-   `cargando(boolean)`: fija `minWidth` al ancho actual, reemplaza el
    gráfico por un `ProgressIndicator` pequeño, oculta el texto, se
    deshabilita y activa la pseudo-clase `:cargando`. Al volver a false,
    restaura todo.
-   `vincularCarga(ReadOnlyBooleanProperty)`: atajo para
    `Tarea.enCursoProperty()`.
-   CSS: `.dm-boton`, `.dm-boton--primario|secundario|fantasma|peligro|exito`,
    `.dm-boton--sm|lg`, `.dm-boton--icono`; hover/pressed con transición
    (doc 03 §3).

**`Tono`:** enum `NEUTRO, PRIMARIO, EXITO, ADVERTENCIA, PELIGRO, INFO`.

**`Badge extends Label`:** `Badge.de(String texto, Tono tono)`,
`Badge.de(String, Tono, Ikon)`. CSS `.dm-badge--<tono>`: fondo
`-dm-<tono>-suave`, texto `-dm-<tono>`, radio `radio-sm`, padding
compacto, `.texto-pequeno`, peso Medium.

**`Estados`** (registro central enum → presentación):

``` java
public record Presentacion(String texto, Tono tono, Ikon icono) {}
Estados.registrar(Estado.ACTIVO,   new Presentacion("Activo",   Tono.EXITO,  Iconos.EXITO));
Estados.registrar(Estado.INACTIVO, new Presentacion("Inactivo", Tono.NEUTRO, null));
Estados.registrar(TipoProducto.PREPARADO, ... "Preparado", PRIMARIO);
Estados.registrar(TipoProducto.REVENTA,   ... "Reventa",   INFO);
Estados.registrar(TipoMovimiento.ENTRADA_COMPRA, ... "Compra",        EXITO);
Estados.registrar(TipoMovimiento.AJUSTE_ENTRADA, ... "Ajuste entrada", EXITO);
Estados.registrar(TipoMovimiento.SALIDA_VENTA,   ... "Venta",         INFO);
Estados.registrar(TipoMovimiento.MERMA,          ... "Merma",         PELIGRO);
Estados.registrar(TipoMovimiento.AJUSTE_SALIDA,  ... "Ajuste salida", ADVERTENCIA);
// Magnitud y TipoMedioPago: solo texto legible + ícono
Estados.presentacion(Enum<?>) // si no está registrado: texto legible por defecto, Tono.NEUTRO
```

Los enums de etapas futuras (estado de compra, venta, caja) se registran
aquí cuando existan.

**`EstadoBadge`:** `EstadoBadge.de(Enum<?>)` usa `Estados`.

**`Avatar extends StackPane`:** círculo con iniciales (primera letra de
nombres + primera de apellidos, en mayúsculas); color de fondo elegido de
forma estable por `hash(nombreCompleto) % 6` entre seis combinaciones de
tokens suaves; tamaños 28/36/48.

**`Chip extends HBox`:** texto + botón "x" opcional (`alCerrar(Runnable)`).

**`Switch`:** envuelve `atlantafx.base.controls.ToggleSwitch` con
etiqueta y `BooleanProperty valorProperty()`.

**Galería:** todas las variantes, tamaños y estados (normal,
deshabilitado, cargando).

**Pruebas:** `Avatar.iniciales("Ana María", "Pérez Soto")` = "AP";
`Estados.presentacion` de un enum no registrado devuelve texto legible.

**Terminado cuando:** todo se ve en la Galería en claro y oscuro.

------------------------------------------------------------------------

## Tarea 1.5 — Entradas

**Archivos nuevos (paquete `ui/componentes/entradas`):** `Entrada.java`
(interfaz), `CampoTexto`, `CampoPassword`, `CampoArea`, `CampoNumero`,
`CampoMoneda`, `CampoCantidad`, `CampoFecha`, `RangoFechas`,
`ComboBuscable`, `ComboEnum`, `SegmentedControl`, `CampoBusqueda`,
`ParserNumeros`.

**Interfaz común:**

``` java
public interface Entrada<V> {
    ObjectProperty<V> valorProperty();
    default V getValor() { return valorProperty().get(); }
    default void setValor(V v) { valorProperty().set(v); }
    void setError(boolean conError);     // activa :error (borde rojo)
    void setDeshabilitada(boolean d);
    void enfocar();
    Node nodo();
}
```

**Especificación por componente:**

-   **`CampoTexto`** (`String`): `TextField`; devuelve el texto recortado
    o `null` si está vacío; `maxCaracteres(int)` con contador "12/80"
    opcional; `placeholder(String)`.
-   **`CampoPassword`**: `PasswordField` + botón ojo (alternar a
    `TextField` sincronizado); aviso "Bloq Mayús activado" (consultar
    `Toolkit.getDefaultToolkit().getLockingKeyState(KeyEvent.VK_CAPS_LOCK)`
    dentro de try/catch, porque en algunos Linux no está soportado; si
    falla, no mostrar el aviso).
-   **`CampoArea`**: `TextArea` con wrap, alto 3 líneas que crece hasta
    6.
-   **`CampoNumero`** (`BigDecimal`):
    -   `TextFormatter` que solo permite dígitos, un separador decimal
        (coma o punto) y signo menos si `permitirNegativos()`.
    -   `decimales(int)`, `minimo(BigDecimal)`, `maximo(BigDecimal)`.
    -   Al perder foco, formatea con `Formato.cantidad`.
    -   Flechas ↑/↓ suman/restan 1 (o el paso configurado).
    -   La conversión vive en `ParserNumeros.parsear(String)` (pura,
        testeable: `"1,5"` y `"1.5"` → `1.5`; `""` → `null`; `"abc"` →
        excepción controlada).
-   **`CampoMoneda`**: `CampoNumero` con 2 decimales, prefijo "S/" a la
    izquierda (`atlantafx.base.controls.CustomTextField`), texto alineado
    a la derecha, formato `Formato.moneda` al perder foco.
-   **`CampoCantidad`**: `CampoNumero` + sufijo con el símbolo de unidad
    (`setUnidad(String simbolo)`), por ejemplo "250 | g".
-   **`CampoFecha`** (`LocalDate`): `DatePicker` editable con convertidor
    `dd/MM/yyyy`; estilo del calendario acorde a tokens.
-   **`RangoFechas`** (`record Rango(LocalDate desde, LocalDate hasta, String etiqueta)`):
    botón que muestra la etiqueta ("Últimos 7 días") y abre un popover
    con atajos (Hoy, Ayer, Últimos 7 días, Este mes, Mes anterior) y
    "Personalizado" con dos `CampoFecha`. Lógica de atajos en método puro
    `Rango.de(Atajo, LocalDate hoy)` (testeable).
-   **`ComboBuscable<T>`**:
    -   Basado en `org.controlsfx.control.SearchableComboBox<T>`.
    -   `texto(Function<T,String>)` principal y `subtexto(Function<T,String>)`
        secundario en la celda (ej. "Leche entera" / "L").
    -   Origen local: `items(List<T>)`.
    -   Origen remoto: `buscarCon(Function<String, List<T>> fn)` con
        debounce de 250 ms y `Tareas` (cancelando la búsqueda anterior).
    -   `placeholder`, `permitirVacio()` (muestra opción "Ninguno").
-   **`ComboEnum<E>`**: `ComboBox<E>` con textos de
    `Estados.presentacion(e).texto()`; `opcionTodos("Todos")` para
    filtros (valor `null`).
-   **`SegmentedControl<E>`**: `ToggleButton`s en `ToggleGroup` con
    estilos de AtlantaFX `Styles.LEFT_PILL / CENTER_PILL / RIGHT_PILL`;
    no permite quedar sin selección.
-   **`CampoBusqueda`** (`String`, debounced):
    -   `CustomTextField` con ícono lupa a la izquierda; a la derecha
        botón "x" (si hay texto) o spinner (si `buscando=true`).
    -   `PauseTransition(250 ms)` reiniciada en cada tecla; al terminar
        actualiza `textoBuscadoProperty()`.
    -   Esc limpia; `enfocar()` para `Ctrl+F`.
    -   `BooleanProperty buscandoProperty()` (lo controla quien busca).

**CSS:** `.dm-campo` común (altura ~40 px, radio `radio-md`, borde
`-dm-borde-fuerte`, fondo `-dm-superficie`, foco `-dm-primario`,
`:error` borde `-dm-peligro`, deshabilitado con opacidad).

**Galería:** cada entrada con estados normal, foco, con valor, error,
deshabilitado.

**Pruebas:** `ParserNumeros`, `Rango.de(...)`.

**Terminado cuando:** todas las entradas funcionan con teclado, se ven
iguales en altura y estilo, y los tests pasan.

------------------------------------------------------------------------

## Tarea 1.6 — Bloques

**Archivos nuevos (paquete `ui/componentes/bloques`):**
`CampoFormulario`, `Formulario`, `Valores`, `MapeoErrores`,
`BarraFiltros`, `Filtros`, `EncabezadoPagina`, `BarraAcciones`,
`Paginador`, `EstadoPaginacion`, `Tarjeta`, `TarjetaKpi`, `BarraStock`,
`NivelStock`, `Seccion`, `Pestanas`.

**`CampoFormulario<V>`:**

-   Constructor/fábricas: `CampoFormulario.texto(clave, etiqueta)`,
    `.area(...)`, `.numero(...)`, `.moneda(...)`, `.cantidad(...)`,
    `.fecha(...)`, `.combo(clave, etiqueta, ComboBuscable<T>)`,
    `.enumeracion(clave, etiqueta, Class<E>)`,
    `.segmentado(clave, etiqueta, Class<E>)`, `.password(...)`.
-   Fluidos: `.obligatorio()`, `.ayuda(String)`, `.validar(Function<V,String>)`
    (devuelve mensaje o null), `.valor(V)`,
    `.valor(R existente, Function<R,V> getter)` (null-safe),
    `.visibleSi(ObservableValue<Boolean>)` (para campos condicionales,
    con animación de altura/fade), `.deshabilitado()`.
-   Estructura: etiqueta (`.texto-etiqueta`, con `*` si obligatorio) →
    entrada → línea de mensaje (ayuda en muted o error en rojo con ícono;
    el error entra con fade).
-   `mostrarError(String)`, `limpiarError()`, `validarLocal()` (obligatorio
    + validador propio).

**`Formulario`:**

-   `Formulario.nuevo().columnas(1|2).agregar(CampoFormulario...)`.
-   `validar()`: valida todos; si hay errores, enfoca el primero,
    `Movimiento.sacudir` sobre el formulario, devuelve false.
-   `valores()` → `Valores` con `texto(clave)`, `textoONulo(clave)`,
    `decimal(clave)`, `fecha(clave)`, `<E> enumeracion(clave)`,
    `<T> objeto(clave)`, `idDe(clave, Function<T,Long>)`.
-   `mostrarErrores(NegocioException ex)`: para cada `DetalleError`, busca
    el campo por `MapeoErrores` (clave igual a `detalle.campo()`, o alias
    registrado con `.alias("idUnidadBase", "unidad")`); los que no tengan
    campo se juntan en una alerta arriba del formulario.
-   `hayCambios()`: compara un snapshot de valores tomado al abrir con los
    actuales.
-   `limpiar()` y `enfocarPrimero()`.

**`BarraFiltros`:**

-   Builder: `.busqueda(placeholder)`, `.combo(clave, etiqueta, ComboEnum|ComboBuscable)`,
    `.check(clave, etiqueta)`, `.rango(clave, RangoFechas)`,
    `.porDefecto(clave, valor)`, `.alCambiar(Consumer<Filtros>)`,
    `.recordarComo(String idPantalla)`.
-   Fila 1: buscador (crece) + filtros + "Más filtros" (si hay más de 3
    filtros, los extra van a un popover).
-   Fila 2 (solo si hay filtros distintos del valor por defecto): chips
    "Estado: Activo ✕" + enlace "Limpiar filtros" + contador
    ("134 resultados", lo setea quien usa la barra con
    `setContador(String)`).
-   `Filtros`: mapa inmutable `clave → valor` con getters tipados y
    `texto()` para la búsqueda.
-   Recordar: mapa estático en memoria `idPantalla → Filtros` (solo durante
    la sesión; se limpia al cerrar sesión).

**`EncabezadoPagina`:** título (`.texto-titulo`) + subtítulo/contador
(`.texto-muted`) + `BarraAcciones` a la derecha.

**`BarraAcciones`:** `agregar(Boton, String... rolesRequeridos)` → no
agrega el botón si `Permisos` no lo permite.

**`Paginador` / `EstadoPaginacion`:**

-   `EstadoPaginacion(int pagina, int tamano, long total)` con métodos
    puros `desde()`, `hasta()`, `texto()` → "1–20 de 134",
    `hayAnterior()`, `haySiguiente()`, `toPageable()` (testeables).
-   UI: texto + botones ‹ › + combo tamaño (20/50/100). Evento
    `alCambiar(EstadoPaginacion)`.

**`Tarjeta`:** `VBox` con `.dm-tarjeta`; `.interactiva(Runnable)` (hover
con `sombra-2` y cursor mano), `.seleccionada(boolean)`.

**`TarjetaKpi`:** ícono en círculo de color del tono + título + valor
(`texto-display`, animado con `Movimiento.contar` al cambiar) + ayuda;
`.alPulsar(Runnable)` la hace interactiva (usado para filtrar).

**`BarraStock` / `NivelStock`:**

-   `NivelStock.de(BigDecimal actual, BigDecimal minimo, boolean activo)`
    → `INACTIVO | SIN_STOCK (actual = 0) | BAJO (actual <= minimo) |
    CERCA (actual <= minimo × 1.5) | OK`. **"BAJO" usa la misma regla que
    el backend: `stock_actual <= stock_minimo`.**
-   Proporción de la barra: `actual / max(actual, minimo × 2)`.
-   Colores por nivel: OK `-dm-exito`, CERCA `-dm-advertencia`, BAJO y
    SIN_STOCK `-dm-peligro`, INACTIVO `-dm-texto-muted`.

**`Seccion`**, **`Pestanas`** (sobre `TabPane` con estilo
`Styles.TABS_FLOATING` o similar de AtlantaFX + subrayado animado).

**Pruebas:** `EstadoPaginacion`, `NivelStock`, `MapeoErrores`
(DetalleError con campo conocido, con alias y sin campo), `Valores`.

**Terminado cuando:** en la Galería hay un formulario de ejemplo de 2
columnas con todos los tipos de campo que muestra errores locales y
errores simulados de backend; una `BarraFiltros` de ejemplo muestra
chips y contador.

------------------------------------------------------------------------

## Tarea 1.7 — Estados de pantalla

**Archivos nuevos (paquete `ui/componentes/estados`):** `EstadoVacio`,
`EstadoError`, `Esqueleto`.

-   **`EstadoVacio`:** ícono grande (48 px, en círculo suave) o
    ilustración, título, texto y botón opcional. Dos fábricas:
    `sinDatos(titulo, texto, Boton accion)` y
    `sinResultados(String busqueda, Runnable limpiarFiltros)` → "No hay
    resultados para «café»" + "Limpiar filtros".
-   **`EstadoError`:** ícono alerta, "No se pudo cargar", mensaje, botón
    "Reintentar" (`Runnable`).
-   **`Esqueleto`:** `Esqueleto.tabla(int filas, int columnas)`,
    `Esqueleto.tarjetas(int n)`, `Esqueleto.lineas(int n)`: rectángulos
    redondeados `-dm-superficie-alta` con animación de opacidad
    0.55 ↔ 1 en bucle (`Timeline`, 900 ms, autoreverse). Se detiene al
    quitarse de la escena (escuchar `sceneProperty`).

**Terminado cuando:** los tres se ven en la Galería en ambos temas.

------------------------------------------------------------------------

## Tarea 1.8 — Overlays

**Archivos nuevos (paquete `ui/componentes/overlays`):** `Modal`,
`ModalFormulario`, `Drawer`, `Confirmacion`, `Toast`, `Toasts`,
`Popover` (envoltura), `MenuAcciones`.
**Modificar:** `ui/infra/Errores.java` (usar `Toasts`).

**`Modal`:**

-   `Modal.nuevo(String titulo)` `.subtitulo(...)` `.contenido(Node)`
    `.pie(Node... botones)` `.ancho(Tokens.ANCHO_MODAL_MD)`
    `.alCerrar(Runnable)` `.abrir()` / `.cerrar()`.
-   Se muestra en `RaizApp.capaModal()` (`ModalPane.show(...)`).
-   Velo `-dm-velo`; desenfoque `GaussianBlur` animado (0→8) sobre
    `capaContenido` mientras está abierto.
-   Entrada: fade + escala 0.95→1 (`LENTA`); salida inversa.
-   Esc cierra (salvo `.persistente()`); clic en el velo cierra solo si
    no es persistente.
-   Foco atrapado: Tab no sale del modal; al cerrar, el foco vuelve al
    nodo que lo tenía.
-   Cabecera: título + botón "x". Cuerpo con scroll si excede el alto.

**`ModalFormulario<R>`** (doc 05 §5):

-   API del ejemplo del doc 05. Botones: Cancelar (fantasma), "Guardar y
    crear otro" (secundario, opcional), Guardar (primario).
-   Flujo de Guardar:
    1.  `formulario.validar()`; si falla, se detiene.
    2.  `construir(valores)` → request.
    3.  `Tareas.ejecutar(() -> guardar(request), ...)` con el botón
        `vincularCarga(...)` y el formulario deshabilitado.
    4.  OK → `alGuardar(respuesta)`; si fue "Guardar y crear otro":
        `formulario.limpiar()`, `enfocarPrimero()`, toast; si no, cerrar.
    5.  `ValidacionException` (o cualquier `NegocioException` con
        detalles) → `formulario.mostrarErrores(ex)`.
    6.  Otra `NegocioException` → alerta roja arriba del formulario con
        el mensaje.
-   Enter = Guardar (salvo foco en `CampoArea`, donde es `Ctrl+Enter`).
-   Cerrar con `hayCambios()` → `Confirmacion` "¿Descartar cambios?"
    ("Descartar" peligro / "Seguir editando").
-   `.enDrawer()` para mostrarlo en un `Drawer` en vez de modal.

**`Drawer`:** como `Modal` pero anclado a la derecha
(`ModalPane` con `Side.RIGHT`), ancho `Tokens.ANCHO_DRAWER`, entra
deslizando; cabecera fija, cuerpo con scroll, pie fijo.

**`Confirmacion`:**

``` java
Confirmacion.preguntar("Confirmar compra",
        "Se sumará el stock de 5 insumos. La compra ya no podrá editarse.",
        "Confirmar compra", TipoAccion.NORMAL /* o PELIGRO */,
        () -> confirmarCompra());
```

Ícono según tipo; botón principal del color del tipo; en tipo PELIGRO el
foco inicial va a "Cancelar".

**`Toasts` / `Toast`:**

-   `Toasts.exito(msg)`, `.error(msg)`, `.info(msg)`, `.advertencia(msg)`;
    devuelven `Toast` para encadenar `.accion("Deshacer", Runnable)` y
    `.duracion(Duration)`.
-   Usar `atlantafx.base.controls.Notification` con estilo propio, dentro
    de `RaizApp.capaToasts()`.
-   Duración 4 s (6 s si tiene acción); barra de progreso que se consume;
    el mouse encima pausa el tiempo; máximo 4 apilados (el más viejo sale).
-   Entrada deslizando desde la derecha + fade; salida fade.

**`Errores` (completar):** `NegocioException` sin detalles → toast de
error; con detalles y sin formulario → toast con el mensaje armado por
`Dialogos.construirMensaje`; excepción inesperada → toast "Ocurrió un
error inesperado" + log.

**`MenuAcciones`:** construye un `ContextMenu` a partir de
`List<AccionFila<T>>` y un ítem `T`: ícono + texto; las de tipo PELIGRO
al final, separadas y en rojo; respeta `visibleSi`/`habilitadaSi`.
(La clase `AccionFila` se crea en 1.9; si se hace antes, crearla aquí.)

**Galería:** botón para abrir cada overlay; formulario de ejemplo que
simula error de backend; toasts de los 4 tipos y con Deshacer.

**Terminado cuando:** modal, drawer, confirmación y toasts funcionan con
teclado y animación, y `Errores` ya no usa `Alert`.

------------------------------------------------------------------------

## Tarea 1.9 — `TablaDatos<T>`

**Archivos nuevos (paquete `ui/componentes/tabla`):** `TablaDatos`,
`ConfigColumnas`, `AccionFila`, `TipoAccion`, `OrigenDatos`,
`OrigenLocal`, `OrigenServidor`, `Consulta`, `FiltroTexto`,
`PrioridadColumnas`, y en `tabla/celdas/`: `CeldaTexto`,
`CeldaDobleLinea`, `CeldaAvatar`, `CeldaMoneda`, `CeldaCantidad`,
`CeldaCantidadConSigno`, `CeldaFecha`, `CeldaBadge`, `CeldaBooleano`,
`CeldaStock`, `CeldaAcciones`.

**Especificación:** doc 06 completo (estilo §1, columnas §2, acciones §3).

**API:**

``` java
TablaDatos<InsumoResponse> tabla = TablaDatos.<InsumoResponse>nueva()
    .columnas(c -> c
        .dobleLinea("Insumo", InsumoResponse::nombre, InsumoResponse::descripcion).principal()
        .texto("Unidad", i -> i.unidadBase().simbolo()).ancho(80)
        .stock("Stock", InsumoResponse::stockActual, InsumoResponse::stockMinimo,
               i -> i.unidadBase().simbolo(), i -> i.estado() == Estado.ACTIVO)
        .cantidad("Mínimo", InsumoResponse::stockMinimo, i -> i.unidadBase().simbolo()).prioridad(2)
        .estado("Estado", InsumoResponse::estado))
    .accionPrincipal(AccionFila.editar(this::editar))
    .accionContextual(AccionFila.<InsumoResponse>nueva("Merma / ajuste", Iconos.MERMA)
                         .roles(Roles.ALMACEN).ejecutar(this::irAMerma))
    .acciones(AccionFila.nueva("Ver kardex", Iconos.KARDEX).ejecutar(this::verKardex),
              AccionFila.cambiarEstado(InsumoResponse::estado, this::cambiarEstado))
    .origen(OrigenServidor.de((filtros, pageable) -> insumoController.listar(aFiltro(filtros), pageable)))
    .id(InsumoResponse::id)
    .vacio(EstadoVacio.sinDatos("Aún no hay insumos", "...", botonNuevo))
    .conectar(barraFiltros, paginador);
```

**`AccionFila<T>`:** campos `texto`, `icono`, `tipo`, `roles`,
`visibleSi`, `habilitadaSi`, `confirmacion` (función que arma título y
mensaje desde la fila, o null), `ejecutar`. Prefabricadas:

-   `editar(Consumer<T>)`: texto "Editar", ícono `EDITAR`; si la pantalla
    no tiene permiso de escritura, se convierte en `ver(...)` (ícono
    `OJO`).
-   `cambiarEstado(Function<T,Estado> getter, BiFunction<T,Estado,?> cambiar)`:
    texto "Desactivar"/"Activar" según la fila; ejecuta con `Tareas`; al
    terminar `recargarYResaltar`; toast "X desactivado" con **Deshacer**
    que llama a `cambiar` con el estado anterior.

**Comportamiento obligatorio:**

1.  **Origen local:** carga una vez (`OrigenLocal.de(Supplier<List<T>>)`)
    con `Tareas`; filtra en memoria con `FilteredList` + ordena con
    `SortedList`. La búsqueda usa `FiltroTexto.coincide(String busqueda,
    String... campos)`: sin tildes (`Normalizer` NFD), minúsculas, todas
    las palabras deben aparecer. Filtros adicionales con
    `.filtroLocal(clave, BiPredicate<T,Object>)`.
2.  **Origen servidor:** `OrigenServidor.de(BiFunction<Filtros, Pageable, Page<T>>)`.
    Al cambiar filtros: cancelar la `Tarea` anterior, volver a página 0 y
    consultar. Al cambiar página: consultar. `Page.getTotalElements()`
    alimenta el `Paginador` y el contador de `BarraFiltros`.
3.  **Estados:** mientras carga por primera vez → `Esqueleto.tabla`; en
    recargas posteriores → la tabla se queda con los datos y aparece un
    indicador fino arriba (no parpadea). Vacío sin filtros →
    `EstadoVacio.sinDatos`; vacío con filtros → `EstadoVacio.sinResultados`;
    error → `EstadoError` con Reintentar.
4.  **Columna de acciones** (`CeldaAcciones`): para cada fila, calcula
    las acciones visibles; muestra hasta 2 botones de ícono (principal y
    contextual) y un botón "⋯" con `MenuAcciones` si quedan más. Ancho
    fijo. Si ninguna fila puede tener acciones (por rol), la columna no
    se agrega.
5.  **Interacción:** doble clic en fila → principal; clic derecho →
    `MenuAcciones` con todas las acciones; Enter → principal; Supr → la
    acción `cambiarEstado` si está en la lista. Si la tabla no tiene
    acciones: clic en fila → `alSeleccionarFila(Consumer<T>)` (para abrir
    detalle en drawer).
6.  **`recargar()`** y **`recargarYResaltar(Object id)`**: tras recargar,
    busca la fila por `id`, hace scroll y aplica `Movimiento.resaltar`.
7.  **Prioridad de columnas** (`PrioridadColumnas`, lógica pura): con el
    ancho de la tabla < 900 px oculta prioridad 3; < 700 px oculta
    prioridad 2.
8.  **Encabezados ordenables** en local; en servidor, solo si se configura
    `.ordenServidor(...)` (opcional; si no, sin orden por clic).
9.  `seleccionProperty()` de solo lectura.

**Galería:** tabla local de ejemplo (datos ficticios) con todas las
celdas y acciones; tabla de servidor conectada a
`InsumoController.listar` (requiere sesión: la Galería puede iniciar
sesión como admin automáticamente en modo desarrollo).

**Pruebas:** `FiltroTexto` (tildes, mayúsculas, varias palabras),
`PrioridadColumnas`, resolución de acciones visibles por fila y rol (con
`Permisos` simulado).

**Terminado cuando:** cumple los 9 puntos, se ve igual en claro y
oscuro, y los tests pasan.

------------------------------------------------------------------------

## Tarea 1.10 — Componentes complejos

**Archivos nuevos (paquete `ui/componentes/complejos`):**
`ListaTarjetas`, `EditorLineas`, `VistaMaestroDetalle`, `Wizard`.
(`PaletaComandos` va en la Fase 2.)

**`ListaTarjetas<T>`:**

-   `TilePane`/`FlowPane` responsivo (tarjetas de ancho mínimo 240 px) con
    scroll.
-   `.tarjeta(Function<T, Node> contenido)` o una fábrica por defecto
    (ícono, título, subtítulo, badge de estado).
-   Mismos origen local, búsqueda, estados y `AccionFila` que
    `TablaDatos` (reutilizar las clases de 1.9): clic en tarjeta =
    principal; botón "⋯" en la esquina = resto.
-   `.agruparPor(Function<T,String> grupo)` → secciones con título (para
    unidades por magnitud).

**`EditorLineas<T>`** (doc 05 §6.2):

-   `TableView<T>` editable con `ObservableList<T>` propia.
-   Columnas: las de solo lectura de `TablaDatos` + editables
    `.cantidadEditable(titulo, getter, setter, unidad)`,
    `.monedaEditable(...)`, `.comboEditable(...)`.
-   Barra superior: `ComboBuscable<X>` + `.agregarCon(Function<X,T> crearLinea)`:
    elegir y Enter agrega la línea y enfoca su primera celda editable.
-   `.unico(Function<T,Object> clave)`: si ya existe una línea con esa
    clave, no duplica; enfoca y resalta la existente.
-   Acciones en línea: `.conStepper()` (− / +) y papelera (quita con
    toast Deshacer).
-   `.totales(Function<List<T>, List<Total>> calcular)` → fila fija abajo
    (provisional; doc 05 §6.2).
-   `validar()`: marca celdas con error (cantidad <= 0, etc.).
-   `mostrarErrores(NegocioException)`: si el detalle trae índice de línea
    o id, marca esa línea; si no, alerta general.
-   `lineas()` devuelve la lista para armar el request.

**`VistaMaestroDetalle<M>`:** `SplitPane` (izquierda 340 px, mínimo
280); izquierda: `CampoBusqueda` + filtros + `ListView<M>` con celda
configurable y estados; derecha: `Function<M, Node> detalle` que se
re-crea al seleccionar (con `Movimiento.entrar`) y `EstadoVacio` "Elige
un producto" cuando no hay selección. Soporta origen servidor con
paginación "Cargar más" al final de la lista.

**`Wizard`:** lista de `Paso(titulo, Node contenido, Supplier<Boolean> validar)`;
indicador de pasos arriba (círculos numerados + línea); Atrás /
Siguiente / Finalizar; Finalizar ejecuta `Runnable` con botón en carga.

**Galería:** un ejemplo de cada uno con datos ficticios.

**Terminado cuando:** los cuatro funcionan con teclado y se ven en ambos
temas.

------------------------------------------------------------------------

## Tarea 1.11 — Plantillas de pantalla

**Archivos nuevos (paquete `ui/plantillas`):** `PantallaBase`,
`PantallaLista`, `ConfigLista`, `PantallaTarjetas`,
`PantallaMaestroDetalle`, `PantallaOperacion`, `PantallaDashboard`.
**Archivos nuevos:** `ui/infra/Permisos.java` (si no existe aún).
**Modificar:** `ui/comun/PantallaModulo.java` → nueva firma (doc 01 §5:
`Node vista()`, `alMostrar()`, `alOcultar()`). Mientras Swing exista,
crear la nueva interfaz en `ui/shell/PantallaModulo.java` y dejar la
vieja sin tocar.

**`Permisos`:** bean que usa `SesionUsuario`:
`puede(String... roles)` (ADMINISTRADOR siempre puede, igual que
`SesionUsuario.tieneRol`), `puedeEscribir(PaginaMenu)` según
configuración de la pantalla.

**`PantallaBase`** (abstracta, implementa `PantallaModulo`):

-   Crea la vista una sola vez (lazy) en `vista()`.
-   Registra las `Tarea` que lanza para cancelarlas en `alOcultar()`.
-   En `alMostrar()`: refresca permisos y datos, aplica `Movimiento.entrar`.
-   Registra atajos de la página (`Ctrl+N`, `Ctrl+F`, `F5`) al mostrarse
    y los quita al ocultarse.

**`PantallaLista<T>`** + **`ConfigLista<T>`** (ejemplo completo en doc 05
§7): métodos de configuración `pagina`, `titulo`, `icono`,
`escritura(String... roles)`, `origenLocal(...)` / `origenServidor(...)`,
`busquedaPor(...)` (local), `filtroEstado(getter)`, `filtros(Consumer<BarraFiltros>)`,
`columnas(...)`, `accionPrincipal`, `accionContextual`, `acciones`,
`nuevo(texto, Runnable)`, `vacio(titulo, texto)`, `kpis(Consumer<FilaKpis>)`
(opcional, fila de `TarjetaKpi` arriba), `alSeleccionarFila(...)`.
Estructura: `EncabezadoPagina` → (KPIs) → `BarraFiltros` → `TablaDatos` →
`Paginador` (solo servidor).

**`PantallaTarjetas<T>`:** igual que `PantallaLista` pero con
`ListaTarjetas` y `agruparPor`.

**`PantallaMaestroDetalle<M>`:** encabezado + `VistaMaestroDetalle`.

**`PantallaOperacion`:** encabezado + columna izquierda con `Formulario`
y botón de acción + columna derecha con tarjeta de "vista previa"
(`Node` que se recalcula cuando cambian los valores) + zona inferior
opcional (tabla de solo lectura).

**`PantallaDashboard`:** encabezado con `RangoFechas` + `FlowPane` de
`TarjetaKpi` + rejilla de tarjetas con gráficos (`LineChart`, `BarChart`,
`PieChart` estilados con tokens: líneas y barras con `-dm-primario` y
paleta derivada) o tablas.

**Galería:** una pantalla de ejemplo por plantilla con datos ficticios.

**Terminado cuando:** con cada plantilla se puede armar una pantalla de
ejemplo en menos de ~80 líneas.

------------------------------------------------------------------------

## Tarea 1.12 — Revisión de la fase

-   Recorrer la Galería completa en **claro y oscuro**, con y sin
    "Reducir animaciones", en **Windows y Linux**.
-   Ajustar valores de tokens (doc 02 §3) si algún contraste es pobre;
    anotar los valores finales en el doc 02.
-   `./mvnw test` pasa.
-   Tomar capturas de la Galería para el informe.

## Cierre de la Fase 1

-   [ ] Todos los componentes de los docs 05 y 06 existen y están en la
        Galería.
-   [ ] `grep` de colores literales fuera de `tokens-*.css` vacío.
-   [ ] Tests de lógica pasan.
-   [ ] Doc 10 actualizado.
