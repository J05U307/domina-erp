# 09-3 · Fase 2 — Shell, login e inicio

**Objetivo de la fase:** el marco completo de la app: login, sidebar por
rol, topbar, navegación animada, paleta de comandos, atajos, menú de
usuario e Inicio por rol. Al terminar, la app ya "se siente" nueva
aunque las páginas internas aún sean placeholders.

**Referencias:** doc [04](04_interaccion_y_ux.md) §6–§8, doc
[07](07_pantallas_y_plantillas.md) §1–§3, doc 11 (menús por rol).

------------------------------------------------------------------------

## Tarea 2.1 — `PaginaMenu` ampliado y registro de pantallas

**Archivos:** nuevo `ui/shell/PaginaMenu.java` (copia ampliada del enum
actual de `ui/comun/menu/PaginaMenu.java`; el viejo se borra en 3.11),
nueva anotación `ui/shell/Pantalla.java`.

**Pasos:**

1.  Agregar a cada constante: `Ikon icono` (doc 02 §7) y
    `List<String> palabrasClave` (para la paleta: ej. INSUMOS →
    "stock", "materia prima").
2.  Agregar `INICIO("General", "Inicio", <todos los roles>)` como
    **primera** constante. El módulo "General" no se muestra como grupo:
    Inicio va suelto arriba del sidebar.
3.  Mantener `modulo()`, `titulo()`, `roles()`, `visiblePara(rol)` con la
    misma lógica (ADMINISTRADOR: ver nota del doc 10 — el administrador es
    superusuario; verificar si `visiblePara` debe devolver true siempre
    para ADMINISTRADOR, como `SesionUsuario.tieneRol`).
4.  Anotación `@Pantalla(PaginaMenu valor)` (retención RUNTIME, target
    TYPE). Cada pantalla nueva se anota: `@Pantalla(PaginaMenu.CATEGORIAS)`.

**Terminado cuando:** el enum compila con íconos y palabras clave y la
anotación existe.

------------------------------------------------------------------------

## Tarea 2.2 — Login

**Archivos nuevos:** `ui/shell/PantallaLogin.java`.
**Borrar:** `ui/app/PruebaHumo.java` (de la tarea 0.6).
**Recursos:** `resources/ui/img/login-fondo.(png|jpg)` (ilustración o
foto de café con licencia libre) y logo.

**Diseño:** doc 07 §2. **Comportamiento:** doc 04 §8.

**Pasos:**

1.  Layout `HBox`: panel de marca (izquierda, 50 %, fondo `-dm-sidebar`
    con imagen y degradado encima, logo, nombre, frase) y panel de
    formulario (derecha, tarjeta centrada de 380 px).
2.  Si la ventana mide menos de 900 px de ancho, ocultar el panel de
    marca (escuchar `widthProperty`).
3.  Formulario: título "Bienvenido", subtítulo "Ingresa con tu usuario",
    `CampoFormulario.texto("username", "Usuario")`,
    `CampoFormulario.password("password", "Contraseña")`, `Switch`
    "Recordar usuario", `Boton.primario("Ingresar")` de ancho completo.
4.  Foco inicial: usuario; si hay usuario recordado, se precarga y el
    foco va a contraseña.
5.  Enter en cualquier campo = Ingresar.
6.  Ingresar: validación local (ambos obligatorios) → `Tareas` con
    `authController.iniciarSesion(new LoginRequest(u, p))`, botón en
    carga → OK: guardar/limpiar usuario recordado en `Preferencias`,
    `Movimiento` de salida y `Navegador.abrirShell()` (tarea 2.3).
    Error: mensaje bajo el formulario (fade) + `Movimiento.sacudir`; se
    borra solo la contraseña y se enfoca.
7.  Animación de entrada de la tarjeta (doc 03 §4).
8.  `DominaFxApp.start` muestra `PantallaLogin` (salvo `--galeria`).

**Verificación:** login correcto con el administrador de la configuración inicial; incorrecto
muestra error y sacude; usuario inactivo muestra el mensaje del backend;
Bloq Mayús muestra aviso (donde el sistema lo soporte).

**Terminado cuando:** cumple doc 04 §8 y HU **SEG-01**.

------------------------------------------------------------------------

## Tarea 2.3 — Shell y Navegador completo

**Archivos nuevos:** `ui/shell/Shell.java`, `ui/shell/Sidebar.java`,
`ui/shell/Topbar.java`, `ui/shell/MenuUsuario.java`,
`ui/shell/PaginaProximamente.java`.
**Modificar:** `ui/infra/Navegador.java` (completar).

**`Navegador`** (bean singleton):

-   Al iniciar, construye `Map<PaginaMenu, String nombreBean>` buscando
    beans de tipo `PantallaModulo` **sin instanciarlos**:
    `ctx.getBeanNamesForType(PantallaModulo.class, true, false)` y
    `ctx.findAnnotationOnBean(nombre, Pantalla.class)`.
-   `abrirShell()`: crea `Shell` para el usuario de la sesión y lo pone
    en `RaizApp.capaContenido` con fundido.
-   `ir(PaginaMenu pagina)` y `ir(PaginaMenu pagina, Object parametro)`:
    1.  Si el rol no puede ver la página → no hace nada (y log).
    2.  `alOcultar()` de la pantalla actual.
    3.  Obtiene la pantalla (`ctx.getBean(nombre)`, cacheada por
        sesión); si no hay bean para esa página → `PaginaProximamente`
        (EstadoVacio "Esta sección estará disponible pronto").
    4.  Si la pantalla implementa `ConParametro<P>`, llama
        `aplicarParametro(parametro)` (ej. Movimientos filtrado por
        insumo).
    5.  Reemplaza el contenido del Shell con animación (doc 03) y llama
        `alMostrar()`.
    6.  Actualiza sidebar (ítem activo), breadcrumb y título de ventana.
-   `cerrarSesion()`: `authController.cerrarSesion()`, `alOcultar()` de la
    actual, limpia la caché de pantallas y los filtros recordados, vuelve
    al Login.
-   Historial simple para `Alt+←` (atrás).

**`Sidebar`:**

-   Fondo `-dm-sidebar`. Arriba: logo + "Domina" (solo logo si
    colapsado). Inicio suelto. Luego grupos por `modulo()` en orden del
    enum; cada grupo es un acordeón (título del grupo en
    `-dm-sidebar-muted` + ítems). Solo grupos/páginas visibles para el
    rol (doc 11 §1).
-   Ítem: ícono 20 px + texto; hover `-dm-sidebar-hover`; activo con
    fondo más claro + **indicador lateral** que se desliza (un único
    `Region` que anima su `translateY` al ítem activo).
-   Abajo: indicador de estado de caja (oculto hasta la etapa 9) y botón
    "Colapsar" («). Colapsado: 72 px, solo íconos con tooltip; grupos se
    muestran como separadores. Ancho animado con `Movimiento.anchura`.
    Estado guardado en `Preferencias`.

**`Topbar`:** breadcrumb ("Inventario › Insumos") a la izquierda; a la
derecha: botón tipo campo "Buscar… Ctrl+K" que abre la paleta, botón
sol/luna (`Tema.alternar()` con `Movimiento.cruzarTema`), `MenuUsuario`.

**`MenuUsuario`:** `Avatar` + nombre + rol (texto pequeño) + chevron;
al pulsar, popover con: nombre completo y usuario, "Cambiar contraseña"
(tarea 2.6), `Switch` "Reducir animaciones", "Cerrar sesión" (rojo).

**`Shell`:** `BorderPane` con `Sidebar` (izquierda), `Topbar` (arriba) y
área de contenido (`StackPane` con padding `XL`, fondo `-dm-fondo`).

**Verificación:** iniciar sesión con un usuario de cada rol (crearlos
con el seed de `DOCUMENTACION/Scripts/datos_prueba.sql` si existe, o
desde la BD) y comprobar el menú contra doc 11 §3; navegar por todas las
páginas (las no implementadas muestran "Próximamente").

**Terminado cuando:** menú correcto por rol (HU **SEG-02**), navegación
animada, sidebar colapsable recordado, cerrar sesión vuelve al login
limpio.

------------------------------------------------------------------------

## Tarea 2.4 — Paleta de comandos y atajos globales

**Archivos nuevos:** `ui/componentes/complejos/PaletaComandos.java`,
`ui/infra/Atajos.java`, `ui/infra/Comando.java`.

**`Comando`:** `record Comando(String titulo, String subtitulo, Ikon icono, List<String> palabrasClave, Runnable ejecutar)`.

**`PaletaComandos`:**

-   Se abre con `Ctrl+K` o desde la topbar en `RaizApp.capaPaleta()`:
    velo + caja centrada arriba (ancho 600 px) con `CampoBusqueda`
    (sin debounce, local) y lista de resultados.
-   Fuentes de comandos: (1) una por cada `PaginaMenu` visible para el
    rol ("Ir a Insumos"); (2) comandos registrados por pantallas con
    `PaletaComandos.registrar(Comando)` (ej. "Nuevo insumo"); (3)
    globales: "Cambiar tema", "Cerrar sesión".
-   Filtro con `FiltroTexto` sobre título + palabras clave; flechas
    ↑/↓ mueven la selección, Enter ejecuta, Esc cierra.
-   Animación: fade + escala (doc 03).

**`Atajos`:**

-   Globales (registrados en la `Scene`): `Ctrl+K` paleta, `Alt+←`
    atrás.
-   De página: `registrar(KeyCombination, Runnable)` /
    `quitarTodosDePagina()`; los usa `PantallaBase` (tarea 1.11) para
    `Ctrl+N`, `Ctrl+F`, `F5`.
-   Usar `KeyCombination.SHORTCUT_DOWN`.
-   No disparar atajos de página si hay un modal abierto (salvo Esc).

**Terminado cuando:** `Ctrl+K` → escribir "insu" → Enter abre Insumos;
los atajos de página funcionan solo en su página.

------------------------------------------------------------------------

## Tarea 2.5 — Inicio por rol

**Archivos nuevos:** `ui/modulos/inicio/PantallaInicio.java`
(`@Pantalla(PaginaMenu.INICIO)`, plantilla `PantallaDashboard`).

**Contenido inicial (con lo que ya existe en el backend):**

-   Saludo según la hora ("Buenos días/tardes/noches, <nombres>") y fecha
    larga en español.
-   ADMINISTRADOR y ALMACEN: `TarjetaKpi` de insumos (total activos,
    bajo stock, sin stock) usando `insumoController.listar(new InsumoFiltro(null, ACTIVO, true), PageRequest.of(0, 1)).getTotalElements()`
    para contar sin traer todo; clic en "Bajo stock" →
    `Navegador.ir(INSUMOS, FiltroInicial.bajoStock())`. Lista de 5
    insumos con bajo stock. Últimos 5 movimientos (ALMACEN).
-   COMPRAS: insumos bajo stock (mismo dato).
-   CAJERO: tarjeta "Caja" y "Ventas de hoy" → **ocultas** hasta las
    etapas 9 y 10; mientras tanto, accesos rápidos a Productos y
    Categorías.
-   Accesos rápidos (tarjetas interactivas) a las 3–4 páginas más usadas
    del rol.

**Nota:** al llegar las etapas 9–11 se completa Inicio (doc 07 §3).
Dejar en el código un comentario `// ETAPA 9/10/11:` donde irán esas
tarjetas.

**Terminado cuando:** cada rol ve un Inicio útil y sin errores.

------------------------------------------------------------------------

## Tarea 2.6 — Cambiar contraseña y cierre de sesión

**Archivos nuevos:** `ui/shell/ModalCambiarPassword.java`.

-   Desde `MenuUsuario` → `ModalFormulario` con "Contraseña nueva" y
    "Confirmar contraseña" (validación local: iguales; reglas de longitud
    las da el backend).
-   Guarda con `usuarioController.cambiarPassword(sesion.getUsuario().id(), new CambioPasswordRequest(nueva))`.
    **Verificar** en `UsuarioService.cambiarPassword` si un usuario que no
    es ADMINISTRADOR puede cambiar su propia contraseña; si el Service lo
    impide, ocultar la opción para esos roles y anotarlo en el doc 08
    como pendiente de backend.
-   "Cerrar sesión": si la pantalla actual informa cambios sin guardar
    (`PantallaModulo.tieneCambiosSinGuardar()`, default false), confirmar;
    luego `Navegador.cerrarSesion()`.

**Terminado cuando:** HU **SEG-10** se cumple desde la UI nueva (la
parte de "cambiar contraseña de otro usuario" se hace en Usuarios, tarea
3.5).

------------------------------------------------------------------------

## Cierre de la Fase 2

-   [ ] Login, shell, navegación, paleta, atajos e Inicio funcionando en
        Windows y Linux.
-   [ ] Menú correcto para los 4 roles.
-   [ ] Capturas nuevas de login y shell para el informe.
-   [ ] Doc 10 actualizado.
