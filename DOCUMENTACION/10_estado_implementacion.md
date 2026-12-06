# Estado de Implementación

## ERP -- Domina Café de Especialidad

**Documento de seguimiento.** Registra el avance real del código
respecto al orden del doc 9 y las decisiones tomadas durante la
implementación.

Última actualización: Etapa 6 terminada.

------------------------------------------------------------------------

# 1. Estado por etapa

  Etapa   Contenido                                Estado
  ------- ---------------------------------------- -----------------------
  0       Proyecto y arranque                      Terminada
  1       Base técnica compartida                  Terminada
  2       Seguridad (CU-01, CU-02)                 Terminada
  3       Catálogos base                           Terminada
  4       Insumos                                  Terminada
  5       Productos, variantes y recetas           Terminada
  6       Inventario                               Terminada
  7       Clientes y proveedores                   Pendiente
  8       Compras                                  Pendiente
  9       Caja                                     Pendiente
  10      Ventas                                   Pendiente
  11      Reportes                                 Pendiente
  12      Pruebas integrales (H2)                  Pendiente
  13      Migración a PostgreSQL                   Pendiente

------------------------------------------------------------------------

# 2. Decisiones tomadas

-   **Ejecución del script:** Flyway, con migración por perfil
    (`db/migration/h2/V1__esquema_inicial.sql`). Doc 8, sección 7.3.
-   **Roles por usuario:** un rol por usuario en V1 (`usuario.id_rol`,
    FK `NOT NULL`). Si se requieren varias funciones, se usa un rol
    compuesto o se amplía el modelo en una versión futura.
-   **Administrador:** es superusuario. `SesionUsuario.requerirRol` y
    `tieneRol` autorizan siempre al rol `ADMINISTRADOR`, por lo que puede
    entrar a cualquier módulo y ejecutar cualquier operación de escritura.
    Los demás roles siguen sujetos a la matriz de permisos (doc 7,
    sección 27.2).
-   **Constantes de rol:** `com.domina.erp.seguridad.Roles`
    (`ADMINISTRADOR`, `CAJERO`, `COMPRAS`, `ALMACEN`).
-   **Organización por menú (Etapa 3):** los paquetes siguen los módulos
    de `PaginaMenu`. Categorías → `catalogo`; unidades de medida →
    `inventario`; medios de pago → `configuracion`. Nota: el doc 8 §5
    ubica `medio_pago` en `ventas`; se desvía a `configuracion` para
    coincidir con el módulo del menú.
-   **Modo lectura por rol:** las pantallas de catálogos deshabilitan los
    botones de escritura si el rol es de solo consulta; el Service
    igualmente valida con `requerirRol`.
-   **Fechas:** `OffsetDateTime` en entidades; `LocalDateTime` en DTO.
-   **Ventanas Swing:** beans de Spring anotados con `@Lazy` (un `JFrame`
    se instancia solo al pedirlo, para no romper los tests en modo
    headless).

------------------------------------------------------------------------

# 3. Convenciones de código

-   Paquetes por módulo y, dentro, por capa (`entity`, `repository`,
    `dto`, `service`, `controller`); lo transversal en `shared`.
-   Excepciones de negocio: `NegocioException` y derivadas en
    `shared.exception`.
-   Validación de Request DTO: `shared.validation.Validador` (Jakarta
    Validation) que lanza `ValidacionException` con `DetalleError` por
    campo.
-   Errores en la UI: `ui.comun.Dialogos.mostrarError`.
-   Diseño: tokens en `ui.comun.theme` (`Colores`, `Fuentes`,
    `Metricas`) con paleta de cafetería.
-   Entidades con Lombok `@Getter`, `@Setter`, `@NoArgsConstructor`
    (no `@Data`).
-   `@Transactional` en el Service, nunca en Controller ni UI.

------------------------------------------------------------------------

# 4. Avance de la Etapa 2

-   **2.1 Terminada.** Entidades `Rol` y `Usuario` + `RolRepository` y
    `UsuarioRepository` (mapeo validado por Hibernate con
    `ddl-auto=validate`).
-   **2.2 Terminada.** DTOs de seguridad (`LoginRequest`, `RolRequest`,
    `RolResponse`, `RolResumenResponse`, `UsuarioCreateRequest`,
    `UsuarioUpdateRequest`, `UsuarioResponse`, `UsuarioFiltro`,
    `CambioPasswordRequest`).
-   **2.3 Terminada.** `RolService/Controller` y
    `UsuarioService/Controller` con reglas y `@Transactional`, y
    `CryptoConfig` (bean `BCryptPasswordEncoder`).
-   **2.4 Terminada.** `AuthService/Controller` (`iniciarSesion`,
    `cerrarSesion`, `usuarioActual`) y seed del administrador inicial.
    Ya no hay credenciales por defecto: desde la V5 el primer administrador
    se crea en la pantalla "Configuración inicial" (`InstalacionService`). Las pruebas usan
    H2 en memoria (`src/test/resources/application-h2.properties`).
-   **2.5 Terminada.** UI de login, usuarios y roles.
    -   **2.5a Terminada.** `VentanaPrincipal` con sidebar de módulos y
        `PaginaMenu` (menú por rol); estructura documentada en el doc 11.
    -   **2.5b Terminada.** Login real conectado a `AuthController`; abre
        `VentanaPrincipal` y permite cerrar sesión.
    -   **2.5c Terminada.** Pantalla de roles (`VentanaRoles` +
        `FormularioRol` + `RolTableModel`).
    -   **2.5d Terminada.** Pantalla de usuarios (`VentanaUsuarios` +
        `FormularioUsuario` + `UsuarioTableModel`), con filtros y
        paginación.
    -   Interfaz `ui.comun.PantallaModulo` para registrar pantallas en la
        ventana principal.

-   **2.6 Terminada.** Pruebas de `AuthService`, `UsuarioService` y
    `RolService` (24 pruebas en total en el proyecto).
-   Criterio de terminado cumplido: login con el administrador, creación
    de usuario y validación de contraseña con hash BCrypt (nunca en texto
    plano), usuario inactivo rechazado y reglas de rol/usuario cubiertas.

------------------------------------------------------------------------

# 5. Avance de la Etapa 3

-   **3.0 Terminada.** `SesionUsuario.tieneRol(...)` para consultar
    permisos sin lanzar excepción; página `MEDIOS_PAGO` y módulo
    **Configuración** en `PaginaMenu`.
-   **3.1 Terminada (categorías).** Paquete `com.domina.erp.catalogo`:
    `CategoriaProducto` + `CategoriaRepository`, DTOs,
    `CategoriaService/Controller` y pantalla `VentanaCategorias` con modo
    lectura por rol. Reglas: nombre obligatorio y único.
-   **3.2 Terminada (unidades de medida).** Paquete
    `com.domina.erp.inventario`: `UnidadMedida` + `Magnitud` +
    `UnidadMedidaRepository`, DTOs, `UnidadMedidaService/Controller` y
    pantalla `VentanaUnidadesMedida`. Reglas: `factorBase > 0`, magnitud
    válida y nombre único.
-   **3.3 Terminada (medios de pago).** Paquete
    `com.domina.erp.configuracion`: `MedioPago` + `TipoMedioPago` +
    `MedioPagoRepository`, DTOs, `MedioPagoService/Controller` y pantalla
    `VentanaMediosPago`. Reglas: nombre único y tipo válido. Lectura
    ADMIN/CAJERO; escritura ADMIN.
-   **3.4 Terminada.** Pruebas de los tres Services de catálogos
    (nombre duplicado, `factorBase <= 0` y permisos de solo lectura). 35
    pruebas en total en el proyecto.
-   Criterio de terminado cumplido: listar, crear, editar y desactivar
    los tres catálogos; `factorBase` no acepta valores `<= 0`; los
    nombres duplicados se rechazan.

------------------------------------------------------------------------

# 6. Avance de la Etapa 4

-   **4.1-4.3 Terminadas.** Paquete `com.domina.erp.inventario`:
    entidad `Insumo` (`@ManyToOne` a `UnidadMedida`), `InsumoRepository`
    con filtros `buscar` y `buscarBajoStock`, DTOs e
    `InsumoService/Controller`.
-   **4.4 Terminada.** Pantalla `VentanaInsumos` (filtros buscar, estado
    y **solo bajo stock**, con paginación) + `FormularioInsumo` +
    `InsumoTableModel`. El stock actual no se edita desde el formulario.
-   **4.5 Terminada.** Pruebas de `InsumoService`: stock inicial `0`,
    `actualizar` conserva el stock, unidad inexistente, `stockMinimo`
    negativo, filtro `bajoStock` y permisos. 41 pruebas en total.
-   Decisiones: se permiten nombres de insumo repetidos (la tabla no
    tiene `UNIQUE(nombre)`); la unidad base puede cambiarse al editar;
    lectura ADMIN/COMPRAS/ALMACEN y escritura ADMIN; el filtro bajo stock
    usa la regla literal `stock_actual <= stock_minimo`.
-   Criterio de terminado cumplido: insumo creado con stock `0`, stock no
    editable desde el formulario, y filtro de bajo stock correcto.

------------------------------------------------------------------------

# 7. Avance de la Etapa 5

-   **5.1-5.2 Terminadas.** Paquete `com.domina.erp.catalogo`: entidades
    `Producto`, `VarianteProducto`, `Receta`, `DetalleReceta` (con
    `cascade` + `orphanRemoval`) y enum `TipoProducto`; repositorios y
    DTOs.
-   **5.3 Terminada.** `ProductoService/Controller` (productos y
    variantes). Lectura ADMIN/CAJERO; escritura ADMIN. Reglas: categoría
    activa, `precio >= 0`, nombre de variante único por producto,
    PREPARADO sin insumo de reventa, REVENTA exige insumo activo y tipo
    fijo tras crear.
-   **5.4 Terminada.** `RecetaService/Controller`
    (`obtenerPorVariante`, `guardar` transaccional). Reglas: variante
    PREPARADA, ≥1 insumo, insumos activos, `cantidad > 0`, sin repetidos.
    `guardar` reemplaza los detalles (con `flush` previo para no chocar
    con `UNIQUE(id_receta, id_insumo)`).
-   **5.5 Terminada.** `VentanaProductos` (maestro-detalle) y
    `VentanaRecetas`, con `FormularioProducto`, `FormularioVariante` y
    `FormularioReceta`. `VarianteResponse` incluye `productoNombre` y el
    campo calculado `vendible`.
-   **5.6 Terminada.** Pruebas de `ProductoService` y `RecetaService`
    (53 pruebas en total).
-   Criterio de terminado cumplido: producto PREPARADO con variantes y
    receta de varios insumos; REVENTA con variante vinculada a insumo;
    recetas con insumo repetido, inactivo o cantidad `<= 0` rechazadas;
    variante preparada sin receta marcada como no vendible.

------------------------------------------------------------------------

# 8. Avance de la Etapa 6

-   **6.1-6.2 Terminadas.** Paquete `com.domina.erp.inventario`: entidad
    `MovimientoInventario` (con `id_compra`/`id_venta` como `Long` por
    ahora), enum `TipoMovimiento` y repositorio con filtro por insumo,
    rango de fechas y tipo; DTOs de merma, ajuste, filtro y movimiento.
-   **6.3 Terminada.** `InventarioService` con la operación reutilizable
    `registrarMovimiento(...)` (registra el movimiento y actualiza
    `stock_actual` en la misma transacción, rechazando stock negativo con
    `STOCK_INSUFICIENTE`). `registrarMerma` y `registrarAjuste` solo
    ALMACEN; `listarMovimientos` ADMIN/ALMACEN. Métodos añadidos a
    `InsumoController`.
-   **6.4 Terminada.** `VentanaMermasAjustes` (tabla de insumos +
    diálogo de merma/ajuste) y `VentanaMovimientos` (kardex con filtros
    por insumo, fechas y tipo, con paginación).
-   **6.5 Terminada.** Pruebas de `InventarioService` (62 pruebas en
    total).
-   Criterio de terminado cumplido: una merma o ajuste de salida no deja
    stock negativo; cada operación crea un movimiento con tipo, cantidad,
    usuario y motivo y actualiza el stock en la misma transacción; los
    movimientos se filtran por fecha y tipo.

------------------------------------------------------------------------

# 9. Migración del frontend a JavaFX (doc 12)

Rama de trabajo: `refactor/frontend-javafx`.

## Fase 0 — Base técnica (terminada)

-   **0.1** `pom.xml`: JavaFX **23.0.2**, AtlantaFX **2.1.0** (compilado
    para Java 21; la 3.0.0 pide Java 25), Ikonli **12.4.0** (Feather +
    Material2). ControlsFX **no** se incluye: el `ComboBuscable` se
    implementa con controles propios (menos peso y mejor control del
    estilo). `maven-enforcer-plugin` exige Java 21+. Perfiles: `nativo`
    (por defecto, detecta el sistema), `windows`, `linux` y
    `multiplataforma` (declaran JavaFX con clasificador explícito, porque
    la propiedad `javafx.platform` no se propaga a las dependencias).
-   **0.2** `ui.app.Launcher` (no extiende `Application`),
    `DominaFxApp` (Spring en `init()`, error de arranque legible, cierre
    de Spring y de `Tareas` en `stop()`), `SplashPreloader`.
    `DominaErpApplication.main` delega en `Launcher`.
-   **0.3** `RaizApp`: una sola `Scene` con capas contenido / modales /
    toasts / paleta; ventana 1024×640 mínimo, tamaño y posición
    recordados.
-   **0.4** `ui.tema.Tema` + hojas `ui/css/*.css` + fuente Inter
    empaquetada (`ui/fuentes`, licencia OFL).
-   **0.5** `ui.infra`: `Tareas`/`Tarea` (pool de 4 hilos daemon,
    cancelación, desenvolvimiento de excepciones), `Errores`,
    `Preferencias`, `Hilos`, `Navegador` mínimo. `SesionUsuario.usuario`
    es `volatile`. Pruebas: `PreferenciasTest`, `TareasTest`.
-   **0.6** Prueba de humo superada (login admin, conteo de categorías,
    error de negocio con contraseña mala, la ventana no se congela).
    `PruebaHumo` se borra en la tarea 2.2.
-   **0.7** BD H2 en `${user.home}/.domina-erp` (configurable con
    `--domina.datos=`). Scripts `distribucion/ejecutar.sh|.bat` y
    `LEEME.txt`. `./mvnw -Pwindows clean package` y `-Plinux` generan
    `domina-erp-windows.jar` y `domina-erp-linux.jar` (~60 MB) desde
    Linux. Probado en Linux: el jar abre desde otra carpeta y el script
    rechaza Java 11 con mensaje claro.
-   **0.8** `DOCUMENTACION/Guia_ejecucion.md`. Pendiente del equipo:
    probar en Windows y verificar `java -version` en una PC de la
    universidad.

## Fase 1 — Sistema de diseño y componentes (terminada)

-   **1.1** Tokens `-dm-*` claro/oscuro con puente a las variables de
    AtlantaFX; `base.css`, `utilidades.css`. `componentes.css` importa
    un archivo por grupo (`css/componentes/<grupo>.css`). Ajustes de
    contraste: `-dm-texto-muted` claro `#7E6958`, `-dm-advertencia`
    claro `#A86C12`; tokens extra: `superficie-hundida`,
    `primario-anillo`, `peligro-hover`, `sidebar-activo/borde`,
    `sombra-fuerte`, `esqueleto`, `grafico-1..6`.
-   **1.2** `Tokens`, `Iconos`, `Duraciones`, `Movimiento`.
-   **1.3** Galería (`--galeria`, inicia sesión como admin) con todas
    las secciones; modo de capturas `--galeria.capturar=/carpeta`.
-   **1.4–1.7** Básicos, entradas, bloques y estados con su CSS.
    `ComboBuscable` es propio (no ControlsFX).
-   **1.8** Overlays apilables propios (no `ModalPane`): `Modal`,
    `Drawer`, `ModalFormulario<Q,R>`, `Confirmacion`, `Toasts`;
    `Errores` usa toasts.
-   **1.9** `TablaDatos` (resaltar por id: `recargarYResaltarId`).
-   **1.10** `ListaTarjetas`, `EditorLineas` (setters
    `BiFunction<T,V,T>` para records), `VistaMaestroDetalle`, `Wizard`.
-   **1.11** Plantillas `PantallaBase`, `PantallaLista`,
    `PantallaTarjetas`, `PantallaMaestroDetalle`, `PantallaOperacion<R>`,
    `PantallaDashboard` (+ `Graficos`), `ui.shell.PantallaModulo` nueva,
    `ConParametro`, `Atajos` mínimo. Ejemplos en `ui.galeria.ejemplos`
    (lista: 80 líneas).
-   **1.12** 209 pruebas en verde; sin colores literales fuera de
    `tokens-*.css`. Pendiente de revisión visual por el equipo
    (Windows y Linux). Detalles cosméticos anotados: modales altos con
    pocos campos, texto del toast un poco arriba del ícono, segmentado
    a todo el ancho en formularios, título del `EncabezadoPagina` sin
    subtítulo alineado arriba. (Modales altos: corregido; ahora miden su contenido.)

## Fase 2 — Shell, login e inicio (terminada, falta revisión visual)

-   **2.1** `ui.shell.PaginaMenu` con ícono y palabras clave, `INICIO`
    primero; el ADMINISTRADOR ve todo. Anotación `@Pantalla`.
-   **2.2** `PantallaLogin` (panel de marca oculto con ancho < 900 px,
    recordar usuario, error con sacudida). `PruebaHumo` borrado.
    Pendiente: imagen `login-fondo` (hoy es un degradado CSS).
-   **2.3** `Navegador` completo (registro de `@Pantalla` sin instanciar,
    caché por sesión, confirmación de cambios sin guardar, historial
    `Alt+←`), `Shell`, `Sidebar` colapsable (recordado), `Topbar`,
    `MenuUsuario`, `PaginaProximamente`. Lógica pura en
    `EstructuraMenu` y `HistorialNavegacion`.
-   **2.4** `PaletaComandos` (`Ctrl+K`) y atajos globales en `Atajos`.
    La paginación de tablas pasa a `Alt+RePág` / `Alt+AvPág` para no
    chocar con `Alt+←` (atrás).
-   **2.5** `PantallaInicio` por rol (KPIs de insumos, bajo stock,
    últimos movimientos, accesos rápidos). "Sin stock" se cuenta entre
    los 100 de menor stock (no hay filtro en el backend).
-   **2.6** `ModalCambiarPassword`: solo ADMINISTRADOR, porque
    `UsuarioService.cambiarPassword` lo exige (anotado en doc 08).
-   238 pruebas en verde. No verificado aún a la vista: login, shell,
    paleta e Inicio con cada rol.

## Fase 3 — Pantallas existentes (terminada, falta revisión visual)

-   **3.1** `PantallaCategorias` (lista local, editar en modal, "Ver
    productos" con `FiltroInicial.categoria`, activar/desactivar con
    deshacer). Límites reales del backend: nombre 100 y descripción 250
    (el plan decía 80).
-   **3.2** `PantallaMediosPago` (tarjetas con ícono por tipo, badges de
    tipo y estado, tarjeta inactiva atenuada). Nombre máximo 50. Lectura:
    ADMINISTRADOR y CAJERO.
-   **3.3** `PantallaUnidadesMedida` (tarjetas agrupadas por magnitud,
    equivalencia con la unidad base y vista previa en el modal). Símbolo
    máximo 15 (el plan decía 10).
-   **3.4** `PantallaRoles` (tarjetas). Los roles base (ADMINISTRADOR,
    CAJERO, COMPRAS, ALMACEN) tienen el nombre bloqueado y no muestran
    "Desactivar": el backend no lo impide y los permisos se comprueban
    por nombre. Anotado en doc 08 como pendiente de backend.
-   **3.5** `PantallaUsuarios` (lista paginada y filtrada en servidor) +
    `FormularioUsuario` (crear con "Guardar y crear otro"; editar con el
    usuario bloqueado) + "Cambiar contraseña" de otro usuario
    (`ModalCambiarPassword.abrirParaOtro`). Sin "Desactivar" sobre la
    propia cuenta.
-   **3.6** `PantallaInsumos` (lista paginada en servidor, KPIs "Insumos
    activos" y "Bajo stock", filtro "Solo bajo stock", acciones a
    Mermas y Movimientos). Sin KPI "Sin stock": `InsumoFiltro` no
    distingue stock = 0.
-   **3.7** `PantallaProductos` (`PantallaMaestroDetalle`, origen
    servidor con "Cargar más"; filtros categoría/tipo/estado;
    `ConParametro<FiltroInicial>` para filtrar por categoría) +
    `FichaProducto` (pestañas Variantes y Receta). Producto en drawer
    (el tipo no se edita, CAT-04); variante en modal (insumo obligatorio
    en REVENTA). Solo se ofrecen categorías activas. La lista maestra
    mide su contenido (cambio general en `VistaMaestroDetalle`).
-   **3.8** `PantallaRecetas` (variantes preparadas; "Solo sin receta"
    automático) + `EditorReceta` reutilizable sobre `EditorLineas`
    (buscador de insumos activos, cantidad con su unidad "18 g",
    descartar cambios, confirma antes de salir). Desvíos: una línea no
    cambia de insumo (se quita y se agrega); Recetas sin filtro por
    categoría (`VarianteResponse` no la trae). Pendiente: al elegir otro
    producto con la receta sin guardar no se pregunta
    (`VistaMaestroDetalle` no permite vetar la selección).
-   **3.9** `PantallaMovimientos` (kardex de solo consulta; filtros de
    fechas por defecto "Últimos 7 días", tipo e insumo; detalle en
    `Drawer`). Solo ADMINISTRADOR y ALMACEN.
-   **3.10** `PantallaMermasAjustes` (formulario guiado con vista previa
    del stock resultante y últimos movimientos). `STOCK_INSUFICIENTE` se
    pinta en el campo Cantidad.
-   **3.11** Eliminación de Swing — hecha: 40 archivos borrados (`ui/catalogo`, `ui/inventario`, `ui/seguridad`, `ui/configuracion`, `ui/comun`); `DialogosTest` pasa a `ui/infra/ErroresTest`. Sin dependencias Swing en el pom.
-   **3.12** Este apartado. Pendiente: capturas de las pantallas
    (claro y oscuro), actualizar docs 8 y 11, y completar las HU de
    Productos y Recetas (CAT-03 a CAT-10).
-   **Mejoras de plantillas hechas en esta fase:** `TablaDatos` mide su
    contenido; `ModalFormulario.soloLectura / guardarYCrearOtro / exito`;
    `Navegador.accionIr`; `FiltroInicial` con `bajoStock`, `categoria` e
    `insumo`; `ConfigTarjetas.inactivaSi`;
    `ModalCambiarPassword.abrirParaOtro`. La paginación de tablas es
    `Alt+RePág` / `Alt+AvPág`.

### Revisión de historias de usuario (por lectura del código; falta recorrerlas a la vista)

  HU · pantalla · estado · nota

| HU | Pantalla | Estado | Nota |
|---|---|---|---|
| CAT-01 | Categorías | Cumple | Nombre obligatorio, descripción opcional, editar en modal, solo lectura para roles de consulta, escritura solo ADMINISTRADOR. La unicidad la valida el backend (mensaje en el formulario). |
| CAT-02 | Categorías / Productos | Cumple | Activar/desactivar con deshacer; el formulario de producto solo ofrece categorías activas. |
| CAT-03 a CAT-10 | Productos / Recetas | Implementadas | Cubiertas por 3.7 y 3.8 (revisión en código); falta el recorrido visual con cada rol. |
| INV-01 | Unidades | Cumple | Nombre, símbolo, magnitud (segmentado) y factor base > 0 (validado en el formulario); escritura solo ADMINISTRADOR. |
| INV-02 | Unidades | Cumple | Estado visible y con deshacer; Insumos solo ofrece unidades ACTIVAS (más la actual al editar). |
| INV-03 | Insumos | Cumple | Nombre, descripción, unidad base activa y stock mínimo (validado >= 0). El stock inicial lo fija el backend en cero. |
| INV-04 | Insumos | Cumple | El formulario no edita el stock (solo lo muestra como texto). |
| INV-05 | Insumos / Recetas | Cumple | Activar/desactivar con deshacer; el editor de recetas solo ofrece insumos activos. |
| INV-06 | Insumos | Cumple | Columnas insumo, unidad, stock y mínimo; búsqueda por nombre, filtro de estado, paginación en servidor. Lectura: ADMINISTRADOR, COMPRAS y ALMACEN. |
| INV-07 | Insumos | Cumple | "Solo bajo stock" se combina con la búsqueda; KPI "Bajo stock" y acceso desde Inicio. Consulta en segundo plano. |
| INV-08 | Mermas y ajustes | Cumple | Insumo, cantidad > 0 y motivo obligatorios; `STOCK_INSUFICIENTE` se muestra en Cantidad; el movimiento MERMA aparece en Movimientos. Solo ADMINISTRADOR y ALMACEN. |
| INV-09 | Mermas y ajustes | Cumple | Entrada o salida; la salida que deja stock negativo se rechaza; el movimiento guarda tipo, cantidad, usuario, fecha y motivo. |
| INV-10 | Movimientos | Cumple | Tipo, cantidad, fecha, motivo y usuario; filtros por insumo, tipo y rango de fechas; orden por fecha; paginación. ADMINISTRADOR y ALMACEN. |
| SEG-01, SEG-02 | Login y shell (Fase 2) | Por verificar | No son de esta fase; falta probarlas con cada rol (ver Fase 2). |
| SEG-03 | Usuarios | Cumple | Nombres, apellidos, usuario, contraseña (mín. 6) y rol activo; duplicado rechazado por el backend con su mensaje. BCrypt lo hace el backend. |
| SEG-04 | Usuarios | Cumple | Edita nombres, apellidos y rol; el usuario va bloqueado; solo roles activos (más el actual). |
| SEG-05 | Usuarios | Cumple | Activar/desactivar con deshacer; la acción no aparece sobre la propia cuenta. Que un INACTIVO no inicie sesión lo aplica el backend. |
| SEG-06 | Usuarios | Cumple | Columnas usuario (nombre y @usuario), rol y estado; búsqueda y filtro de estado en servidor; paginación; carga en segundo plano. |
| SEG-07 | Roles | Cumple | Nombre obligatorio, descripción opcional; se crea ACTIVO (backend); solo ADMINISTRADOR. |
| SEG-08 | Roles | Cumple, con desvío | Edita nombre y descripción; en los 4 roles base el nombre está bloqueado. |
| SEG-09 | Roles | Cumple, con desvío | Un rol INACTIVO no se ofrece a usuarios nuevos. Los roles base no muestran "Desactivar". |
| SEG-10 | Usuarios | Cumple | "Cambiar contraseña" por fila; mínimo 6 con confirmación. El máximo de 100 y el cifrado los controla el backend. Solo ADMINISTRADOR. |

Medios de pago (3.2) no tiene HU en la semana 10.

**Pendientes concretos**

-   Verificar CAT-02 e INV-05 (y revisar CAT-03 a CAT-10) cuando terminen
    Productos y Recetas.
-   Recorrer SEG-01 y SEG-02 con los cuatro roles (corresponden a la
    Fase 2).
-   Recorrido a la vista de las 30 HU con cada rol (aquí solo se revisó
    el código) y capturas claro/oscuro.
-   Backend: impedir renombrar/desactivar los roles base (doc 08).
-   Backend (opcional): filtro de stock = 0 para el KPI "Sin stock".
-   Cierre de la Fase 3 sin marcar: docs 8 y 11
    actualizados.

## Fase 4 — Etapa 7: Clientes y proveedores (tarea 4.1, falta revisión visual)

-   Backend en `com.domina.erp.terceros` (sin migración: `cliente` y
    `proveedor` ya estaban en V1). Reglas: PERSONA exige nombres y
    apellidos; EMPRESA, razón social; documento opcional y único. Filtros
    con Specification (portables a PostgreSQL). Clientes: ADMINISTRADOR y
    CAJERO; proveedores: ADMINISTRADOR y COMPRAS. Sin campo dirección (no
    existe en BD).
-   UI: `PantallaClientes`, `PantallaProveedores`, `FormularioCliente`
    (Persona/Empresa), `ComboClientes` y `ComboProveedores` (en la galería).
-   Consulta RENIEC/SUNAT con Factiliza (`terceros.consulta`): puerto
    `ConsultaIdentidad`, adaptador HTTP, caché con TTL y modo sin token.
    El token va en `FACTILIZA_TOKEN` o en `config/local.properties`
    (ignorado por Git). Sin token el alta manual funciona igual.
    Autocompletado al llegar a 8/11 dígitos o con el botón de buscar; no
    pisa lo escrito a mano; muestra "SUNAT: ACTIVO · HABIDO".
-   Portabilidad: `Guia_postgresql.md` (destino Supabase con varias cajas).
-   345 pruebas en verde.

## Fase 4 — Etapa 8: Compras (tarea 4.2, falta revisión visual)

-   Backend `com.domina.erp.compras`: borrador (`EN_PROCESO`) editable y
    eliminable; confirmar en una transacción sube stock con
    `ENTRADA_COMPRA` y actualiza el **costo promedio ponderado** del insumo
    (más último costo informativo). Confirmada: no se edita, elimina ni
    anula. Conversión de unidades en el Service (`UNIDAD_INCOMPATIBLE`).
    Comprobante (tipo, número y archivo) opcional.
-   Migración V2 (H2 y PostgreSQL): `insumo.costo_promedio`,
    `insumo.ultimo_costo`, `compra.comprobante_ref/nombre`.
-   Concurrencia: bloqueo de fila del insumo (`PESSIMISTIC_WRITE`) al mover
    stock (compras, mermas y ajustes).
-   Archivos: `shared.archivos.AlmacenArchivos` (local hoy, Cloudflare R2 al
    pasar a la nube; credenciales fuera de Git).
-   Componentes nuevos: `VisorDocumento` (imagen y PDF con PDFBox),
    `CampoArchivo`, plantilla `PantallaDocumento` (en la galería).
-   UI: `PantallaCompras` (lista con filtros) y `DocumentoCompra`;
    Inicio con "Compras en borrador" y "Registrar compra" desde bajo stock.
-   415 pruebas en verde.

## Fase 4 — Etapa 9: Caja (tarea 4.3, falta revisión visual)

**Decisión — monto esperado (solo efectivo):**
esperado = monto inicial + Σ pagos en EFECTIVO de ventas confirmadas de
la sesión (`pago.monto`, no lo recibido: el vuelto ya salió del cajón)
+ Σ ingresos manuales − Σ egresos manuales. Yape, Plin, tarjeta y otros
medios **no** entran al esperado: se muestran aparte con total por medio.
Diferencia = contado − esperado; si ≠ 0 la observación es obligatoria.

-   Cada PC usa su caja: `domina.caja.id` en `config/local.properties`
    (o elegida la primera vez y recordada localmente). Una sesión abierta
    por caja (BD + servicio); varias cajas pueden estar abiertas a la vez.
-   Abren y cierran CAJERO y ADMINISTRADOR; puede cerrar otro usuario
    (migración V3: `id_usuario_cierre`, `observacion_cierre`).
-   Concurrencia: bloqueo de la sesión en movimientos y cierre; un egreso no
    puede dejar el esperado en negativo (`EFECTIVO_INSUFICIENTE`).
-   Componentes: `ContadorDenominaciones` y `AsistenteCierreCaja`.
-   UI: `PantallaCaja` (elegir caja de la PC, abrir, ingresos/egresos,
    cierre con `AsistenteCierreCaja`, aviso de caja abierta de otro día),
    `PantallaMovimientosCaja` (movimientos e historial de sesiones),
    `PantallaCajas` en Configuración, indicador en el sidebar y tarjeta de
    caja en Inicio del cajero.
-   457 pruebas en verde.

## Fase 4 — Etapa 10A/10B: Ventas y POS (tarea 4.4, falta revisión visual)

-   **Opción B:** el carrito se arma en memoria y la venta se registra ya
    CONFIRMADA al cobrar (`VentaController.registrar`), en una transacción:
    caja abierta de esta PC, precio vigente, consumo por receta y reventa
    (1 a 1) agrupado por insumo, bloqueo de insumos en orden, stock con
    detalle de faltantes, pagos (vuelto solo efectivo, referencia opcional,
    pago mixto, Σ = total). Desvío del contrato del doc 7: no se crean
    ventas EN_PROCESO; respaldo local `${domina.datos}/pos/venta-en-curso.json`
    con "Continuar venta en curso".
-   Sin anulación, sin descuentos, cantidades enteras, precios con IGV.
-   Caja usa las ventas reales (efectivo al esperado, otros medios aparte)
    y bloquea la sesión al vender.
-   UI: `PantallaPOS` (rejilla, carrito, cliente con "+ Nuevo cliente",
    aviso de caja cerrada, aviso de precio cambiado, cobro mixto, éxito,
    atajos F2/F3/+/−/Supr) y "Ventas de hoy" en Inicio.
-   511 pruebas en verde. Ticket e historial: tarea 4.5.

## Fase 4 — Etapa 10C: Ticket e historial (tarea 4.5, falta revisión visual)

-   **Formato:** ticket térmico de **80 mm** por defecto, configurable a
    **58 mm** con `domina.ticket.ancho-mm=80|58`.
-   **Sin impresora:** no hay `PrinterJob`, drivers ni ESC/POS. El ticket se
    ve en pantalla (`VistaTicket`) y se guarda en **PDF** (PDFBox,
    `GeneradorTicketPdf`) con `DialogosArchivo.guardar`; el toast ofrece
    "Abrir". No hay botón "Imprimir" ni "REIMPRESIÓN".
-   **Datos del negocio** sin migración: `domina.negocio.nombre`, `.ruc`,
    `.direccion`, `.telefono`, `.mensaje-pie` en `application.properties`,
    reemplazables en `config/local.properties`. En los `.properties` las
    tildes van escapadas (`é` → `é`). Logo: `ui/img/logo.png`.
-   **Leyendas** al pie: "Precios incluyen IGV" y "No válido como
    comprobante de pago" (ticket interno, sin SUNAT).
-   **Número:** "Ticket N.º 000128" = id de la venta con 6 dígitos.
-   **Permisos:** el CAJERO solo ve sus ventas (historial y ticket ajeno →
    `SIN_PERMISO`); el ADMINISTRADOR ve todas y filtra por cajero
    (`cajerosConVentas()`). No hay anulación ni "Continuar" (las ventas
    siempre están CONFIRMADAS); se quitó "anular" de las palabras clave del
    menú.
-   **UI:** `MapeoTicket` (`TicketResponse` → `TicketUi`);
    `PantallaHistorialVentas` (servidor, por defecto "Hoy"; búsqueda por N.º,
    cliente, medio de pago, caja y cajero solo admin; "Ver ticket" abre un
    drawer con Guardar PDF, `ModalTicket.abrirEnDrawer`); en el POS el éxito
    tiene **Ver ticket (T)** (Enter sigue siendo "Nueva venta"); Inicio del
    CAJERO y del ADMINISTRADOR con accesos a Punto de Venta e Historial.
-   Pendiente: total del periodo filtrado en el historial (necesita una
    consulta agregada nueva en el backend).

## Fase 4 — Etapa 11: Reportes (tarea 4.6, falta revisión visual) · cierre de la Fase 4

-   Migración V4 (H2 y PostgreSQL): `movimiento_inventario.costo_unitario`.
    Cada salida por venta, entrada por compra, merma y ajuste guarda el
    costo del insumo en ese momento → ganancia exacta desde ahora; ventas
    anteriores se marcan como ganancia **estimada** (costo promedio actual).
-   `com.domina.erp.reportes`: reporte de ventas (KPIs con costo, ganancia y
    margen; por día, medio de pago, producto, categoría, cajero, caja, hora
    y sesiones), inventario (valor = Σ stock × costo promedio, mermas y
    ajustes) y compras (por día, proveedor e insumo). Agrupación por día y
    hora en el servicio (portable H2/PostgreSQL). Tests comparan con la
    operación.
-   Permisos: ADMINISTRADOR todo; COMPRAS solo compras; ALMACEN solo
    inventario; CAJERO ninguno. Nueva página `REPORTE_COMPRAS`.
-   Exportación CSV (`;`, UTF-8 con BOM) y PDF (PDFBox) con `BotonExportar`.
-   UI: `PantallaReporteVentas`, `PantallaReporteInventario`,
    `PantallaReporteCompras` (periodo por defecto "Este mes"), total del
    periodo en el Historial e Inicio rehecho por rol (alertas, KPIs de hoy
    vs. ayer, 7 días, más vendidos, cajas abiertas, por reponer).
-   622 pruebas en verde.

## Datos de prueba con `--datos-demo`

-   Paquete `com.domina.erp.demo` (solo con `--datos-demo`): cafetería de
    ejemplo creada por los Services (usuarios `josue`, `luis`, `alison` (admin), `camila`;
    7 categorías, 31 insumos, 25 productos con recetas, 6 proveedores,
    16 clientes, ~45 compras, 30 días de ventas con caja, mermas y alertas).
    Arranca sin JavaFX y se cierra; no duplica (`--forzar` solo agrega).
-   Fechas pasadas con UPDATE JPQL tras cada operación; caja fijada solo
    en memoria (`CajaLocal.usarTemporalmente`). El antiguo `Scripts/datos_prueba.sql`
    se eliminó. Guía: `Scripts/README.md`.
-   645 pruebas en verde.
