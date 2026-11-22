# 09 · Fases y tareas (índice)

Este documento es la **guía de ejecución**. Los docs 01–08 dicen *qué*
se construye y *cómo debe verse y comportarse*; los docs 09-x dicen
**en qué orden, en qué archivos y con qué pasos** se construye cada
pieza, para que cualquier integrante o agente de IA pueda tomar una
tarea y terminarla sin preguntar.

------------------------------------------------------------------------

# 1. Documentos de fases

  Doc                                                         Fase                                        Resultado
  ----------------------------------------------------------- ------------------------------------------- ------------------------------------------
  [09-1 Fase 0](09-1_fase0_base_tecnica.md)                   Base técnica                                La app JavaFX arranca con Spring en Windows y Linux
  [09-2 Fase 1](09-2_fase1_diseno_y_componentes.md)           Sistema de diseño y componentes             Tokens, librería completa y Galería
  [09-3 Fase 2](09-3_fase2_shell_login_inicio.md)             Shell, login e inicio                       Login, sidebar, topbar, navegación, Inicio
  [09-4 Fase 3](09-4_fase3_pantallas_existentes.md)           Reescritura de pantallas existentes         Las 10 pantallas actuales en JavaFX; Swing eliminado
  [09-5 Fases 4 y 5](09-5_fase4_5_pendientes_y_cierre.md)     Etapas pendientes del sistema y cierre      Clientes, proveedores, compras, caja, ventas, reportes, pruebas, PostgreSQL

------------------------------------------------------------------------

# 2. Mapa de dependencias

``` text
Fase 0 ──► Fase 1 ──► Fase 2 ──► Fase 3 ──► Fase 4 ──► Fase 5
            │                      ▲
            └── (1.1–1.3 primero; el resto de componentes se reparte en paralelo)

Dentro de la Fase 1:
  1.1 Tokens/CSS ─► 1.2 Utilidades ─► 1.3 Galería ─┬─► 1.4 Básicos ─► 1.5 Entradas ─► 1.6 Bloques ─┐
                                                   └─► 1.7 Estados ─────────────────────────────────┤
                                                       1.8 Overlays (necesita 1.4–1.6) ◄────────────┤
                                                       1.9 TablaDatos (necesita 1.4, 1.6, 1.7, 1.8) ◄┘
                                                       1.10 Complejos (necesita 1.9)
                                                       1.11 Plantillas (necesita todo lo anterior)

Dentro de la Fase 3:
  3.1 Categorías (prototipo) ─► resto de pantallas en paralelo ─► 3.11 borrar Swing ─► 3.12 docs
```

------------------------------------------------------------------------

# 3. Cómo trabajar una tarea (procedimiento obligatorio)

1.  **Leer** la tarea completa en su doc 09-x y las secciones de los docs
    01–08 que la tarea cita.
2.  **Crear rama** desde `main`: `feat/ui-fx-<tema>` (ej.
    `feat/ui-fx-tabla-datos`). Una tarea = una rama = un PR (las tareas
    muy pequeñas se pueden agrupar).
3.  **Implementar** solo lo que pide la tarea. Si se descubre que falta
    algo en otro componente, se anota como tarea nueva (o se resuelve en
    el componente, nunca en la pantalla).
4.  **Galería:** todo componente nuevo o modificado se agrega o actualiza
    en la Galería (tarea 1.3) en la misma rama.
5.  **Pruebas:** `./mvnw test` debe pasar. La lógica sin UI que pida la
    tarea lleva su test JUnit.
6.  **Ejecutar la app** (`./mvnw spring-boot:run` o `mvnw.cmd
    spring-boot:run`) y probar a mano lo que diga "Verificación".
7.  **Revisar** el "Terminado cuando" de la tarea y, si es una pantalla,
    el checklist de §5.
8.  **Commit** con mensaje en español estilo convencional:
    `feat(ui): TablaDatos con acciones por fila`.
9.  **Actualizar** el doc 10 (estado de implementación) con una línea
    por tarea terminada.

Reglas permanentes: las 12 reglas de oro del [README](README.md) §4.

------------------------------------------------------------------------

# 4. Convenciones de código de la UI nueva

-   **Paquetes:** los del doc 01 §5. Una clase pública por archivo.
-   **Nombres en español**, igual que el resto del proyecto
    (`TablaDatos`, `alGuardar`, `recargar`).
-   **Clases CSS** con prefijo `dm-` y estilo BEM simple:
    -   bloque: `.dm-boton`, `.dm-tabla`, `.dm-campo`
    -   variante: `.dm-boton--primario`, `.dm-badge--exito`
    -   elemento interno: `.dm-campo__error`, `.dm-tabla__acciones`
    -   estados con pseudo-clases: `:cargando`, `:error`, `:seleccionada`
        (`PseudoClass.getPseudoClass("cargando")`).
-   **Builders fluidos** para configurar componentes
    (`Boton.primario("Guardar").alPulsar(...)`).
-   Componentes que son controles visuales **extienden** el nodo JavaFX
    más cercano (`Button`, `VBox`, `StackPane`) o lo envuelven y exponen
    `Node nodo()`. Elegir uno de los dos por componente y documentarlo en
    su Javadoc.
-   **Hilos:** ningún componente llama a un Controller directamente en el
    hilo de UI; siempre `Tareas`.
-   **Nada de `System.out`**: usar `org.slf4j.Logger` (ya viene con
    Spring).
-   **Javadoc corto** en cada componente público: qué es, ejemplo de uso
    de 3–5 líneas.

------------------------------------------------------------------------

# 5. Checklist por pantalla (usar en cada PR de pantalla)

-   [ ] Usa la plantilla indicada en el doc 07 y solo componentes de la
        librería.
-   [ ] Sin colores ni tamaños literales; se ve bien en claro y oscuro.
-   [ ] Búsqueda en vivo y filtros sin botón; contador de resultados;
        "Limpiar filtros".
-   [ ] Columnas y acciones según el doc 06; doble clic, clic derecho,
        Enter, Supr.
-   [ ] Formularios: foco inicial, Enter/Esc, errores en el campo,
        "Guardar y crear otro" si aplica, aviso de cambios sin guardar.
-   [ ] Toast de éxito; deshacer en cambios de estado; confirmación solo
        en acciones críticas.
-   [ ] Estados: cargando / vacío / vacío con filtros / error.
-   [ ] Todas las llamadas con `Tareas`; nada congela la UI; sin doble
        clic en acciones críticas.
-   [ ] Permisos: el rol de solo lectura no ve acciones de escritura
        (probar iniciando sesión con ese rol).
-   [ ] Probado en Windows y en Linux (al menos uno de cada en el
        equipo antes de cerrar la fase).
-   [ ] Historias de usuario relacionadas verificadas una por una.

------------------------------------------------------------------------

# 6. Datos útiles del backend actual (para no tener que buscarlos)

**Controllers y métodos disponibles** (todos en `com.domina.erp.<modulo>.controller`):

  Controller                Métodos
  ------------------------- ------------------------------------------------------------------------------------------
  `AuthController`          `iniciarSesion(LoginRequest)`, `cerrarSesion()`, `usuarioActual()`
  `UsuarioController`       `listar(UsuarioFiltro, Pageable)` → `Page`, `obtener`, `crear(UsuarioCreateRequest)`, `actualizar(id, UsuarioUpdateRequest)`, `cambiarEstado(id, EstadoRequest)`, `cambiarPassword(id, CambioPasswordRequest)`
  `RolController`           `listar()` → `List`, `obtener`, `crear(RolRequest)`, `actualizar(id, RolRequest)`, `cambiarEstado`
  `CategoriaController`     `listar()` → `List`, `obtener`, `crear(CategoriaRequest)`, `actualizar`, `cambiarEstado`
  `UnidadMedidaController`  `listar()` → `List`, `obtener`, `crear(UnidadMedidaRequest)`, `actualizar`, `cambiarEstado`
  `MedioPagoController`     `listar()` → `List`, `obtener`, `crear(MedioPagoRequest)`, `actualizar`, `cambiarEstado`
  `InsumoController`        `listar(InsumoFiltro, Pageable)` → `Page`, `obtener`, `crear(InsumoCreateRequest)`, `actualizar(id, InsumoUpdateRequest)`, `cambiarEstado`, `registrarMerma(idInsumo, MermaRequest)`, `registrarAjuste(idInsumo, AjusteInventarioRequest)`, `listarMovimientos(idInsumo, MovimientoFiltro, Pageable)` → `Page`
  `ProductoController`      `listar(ProductoFiltro, Pageable)` → `Page`, `obtener`, `crear(ProductoCreateRequest)`, `actualizar(id, ProductoUpdateRequest)`, `cambiarEstado`, `listarVariantes(idProducto)`, `obtenerVariante`, `listarVariantesPreparadas()`, `crearVariante(idProducto, VarianteCreateRequest)`, `actualizarVariante(idVariante, VarianteUpdateRequest)`, `cambiarEstadoVariante`
  `RecetaController`        `obtenerPorVariante(idVariante)`, `guardar(idVariante, RecetaRequest)`

**Enums:** `Estado` (ACTIVO, INACTIVO) · `TipoProducto` (PREPARADO,
REVENTA) · `Magnitud` (MASA, VOLUMEN, UNIDAD) · `TipoMovimiento`
(ENTRADA_COMPRA, SALIDA_VENTA, MERMA, AJUSTE_ENTRADA, AJUSTE_SALIDA; tiene
`esEntrada()`) · `TipoMedioPago` (EFECTIVO, DIGITAL, TARJETA, OTRO).

**Sesión:** `SesionUsuario` (bean singleton) guarda el usuario en un
campo normal (no `ThreadLocal`), así que los Services funcionan igual
cuando se llaman desde hilos de `Tareas`. Marcar ese campo como
`volatile` en la Fase 0 (tarea 0.5) para que el cambio de sesión sea
visible entre hilos.

**Errores:** `NegocioException` (base) con `getDetalles()` →
`List<DetalleError(campo, mensaje)>`; subclases `ValidacionException`,
`ConflictoException`, `NoEncontradoException`, `NoAutorizadoException`,
`ReglaNegocioException`. Los nombres de `campo` coinciden con los
nombres de los componentes de los Request DTO (ej. `nombre`,
`idUnidadBase`, `stockMinimo`). Confirmar al implementar el
`Formulario` (tarea 1.6) revisando `shared/validation/Validador.java`.

**Usuario inicial:** ninguno; el primer administrador se crea en la pantalla "Configuración inicial" (migración V5).
