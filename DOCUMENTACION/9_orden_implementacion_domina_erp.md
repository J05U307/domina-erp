# Orden de Implementación

## ERP -- Domina Café de Especialidad

**Proyecto:** ERP básico para Domina -- Café de Especialidad\
**Aplicación:** Escritorio (Java Swing + Spring + JPA/Hibernate)\
**Base de datos:** H2 → PostgreSQL\
**Versión:** V1

------------------------------------------------------------------------

# 1. Objetivo

Este documento define **en qué orden se implementa el sistema** y **qué
documento consultar en cada paso** para saber cómo hacerlo.

Cada etapa indica:

-   qué se construye;
-   qué documentos y secciones se consultan;
-   cuándo se considera terminada.

------------------------------------------------------------------------

# 2. Mapa de documentos

  Doc   Archivo                                     Para qué sirve
  ----- ------------------------------------------- ------------------------------------------------------------
  1     `1_alcance_actores_casos_uso`               Qué entra y qué no entra en V1; actores; plataforma
  2     `2_diagrama_casos_uso`                      Vista general de los 18 casos de uso y sus actores
  3     `3_especificacion_casos_uso`                Flujo detallado de cada CU y reglas de negocio (RN)
  4     `4_modelo_conceptual`                       Qué es cada entidad y cómo se relacionan
  5     `5_modelo_logico`                           Atributos, claves y operaciones transaccionales
  6     `6_modelo_fisico`                           Tipos, restricciones, índices y mapeo a JPA (sección 2.8)
  7     `7_contrato_controladores_servicios`        Métodos de cada Controller, DTO, errores, permisos
  8     `8_arquitectura_proyecto`                   Capas, paquetes, arranque, configuración, reglas de Swing
  9     `9_orden_implementacion` (este)             Orden de trabajo y qué consultar
  10    `10_estado_implementacion`                  Avance real y decisiones tomadas
  11    `11_estructura_menus`                       Módulos, páginas y menú por rol
  --    `domina-erp-h2.sql`                         Estructura y datos iniciales en H2
  --    `domina-erp-postgresql.sql`                 Estructura y datos iniciales en PostgreSQL

## Regla de consulta rápida

``` text
¿Qué hace el sistema?               → doc 3 (CU) y doc 3 sección 3 (reglas RN)
¿Qué datos tiene?                   → docs 5 y 6
¿Qué métodos debo programar?        → doc 7
¿Dónde pongo cada clase y cómo?     → doc 8
¿Qué viene después?                 → doc 9
```

------------------------------------------------------------------------

# 3. Método de trabajo por módulo

Todos los módulos se construyen siguiendo el mismo orden interno:

``` text
1. Entity            (según doc 6 y doc 8, sección 4.5)
2. Repository        (Spring Data JPA)
3. DTO               (según doc 7, secciones del módulo)
4. Service           (reglas, @Transactional, permisos)
5. Controller        (solo delega al Service)
6. UI Swing          (ventana, tabla, formulario)
7. Prueba            (manual en la UI y, en lo crítico, prueba del Service)
```

## 3.1 Criterio de "terminado" para cualquier módulo

-   Las entidades pasan la validación de Hibernate (`ddl-auto=validate`).
-   Los métodos del Controller coinciden con el doc 7.
-   Las reglas del módulo (doc 7, bloque *Reglas*) están en el Service.
-   Los errores usan `NegocioException` y la UI los muestra.
-   El rol correcto puede usar el módulo y los demás no.
-   La pantalla funciona sin congelar la interfaz (doc 8, sección 9).

------------------------------------------------------------------------

# 4. Dependencias entre módulos

``` text
Seguridad ──► (todo lo demás necesita sesión y rol)

Categorías ─┐
Unidades ───┼─► Insumos ─► Productos/Variantes ─► Recetas
            │       │
            │       ├─► Inventario (movimientos) ─► Compras ◄─ Proveedores
            │       │
Medios de pago ─────┼──────────────────────────────┐
Clientes ───────────┼──────────────────────────────┤
Caja ───────────────┴──────────────────────────────┴─► Ventas ─► Reportes
```

Por eso el orden de las etapas es el de abajo. Una etapa no debe
empezar si sus dependencias no están terminadas.

------------------------------------------------------------------------

# 5. Etapas

## Etapa 0 -- Proyecto y arranque

**Qué se construye**

-   Proyecto Maven o Gradle con las dependencias del doc 8, sección 2.
-   Clase `DominaErpApplication` con arranque sin web y sin headless.
-   Archivos `application.properties` y perfil `h2`.
-   Decisión de cómo se ejecuta el script (Flyway o inicializador).
-   Ventana vacía que abre y cierra correctamente.

**Qué consultar**

  Documento                    Para qué
  ---------------------------- ---------------------------------------
  Doc 8, secciones 2 y 3       Dependencias y código de arranque
  Doc 8, secciones 5 y 8       Paquetes y configuración por perfiles
  Doc 8, sección 7.3           Decisión pendiente: ejecución del script
  `domina-erp-h2.sql`          Script con las 21 tablas y datos base

**Terminado cuando**

-   La aplicación arranca, crea/abre `data/domina_erp.mv.db` y muestra
    una ventana.
-   Las 21 tablas existen y hay 4 roles, 5 unidades, 1 caja y 4 medios
    de pago.

------------------------------------------------------------------------

## Etapa 1 -- Base técnica compartida

**Qué se construye**

-   `NegocioException` y derivadas (`ValidacionException`,
    `NoEncontradoException`, `ReglaNegocioException`,
    `ConflictoException`, `NoAutorizadoException`) y `DetalleError`.
-   `SesionUsuario` (con `requerirSesion` y `requerirRol`).
-   DTO compartidos: `EstadoRequest`.
-   Enums comunes (`Estado`: ACTIVO/INACTIVO) y patrón de mapeo
    `@Enumerated(EnumType.STRING)`.
-   Clase base o utilidad para validar Request DTO con Jakarta Validation.
-   Utilidad para mostrar `NegocioException` en la UI.
-   Ventana principal con menú (aún sin lógica).

**Qué consultar**

  Documento                      Para qué
  ------------------------------ ----------------------------------------
  Doc 7, sección 3               Jerarquía y códigos de error
  Doc 7, secciones 6.1 y 26      Sesión y validaciones
  Doc 7, sección 27              Roles y matriz de permisos
  Doc 6, sección 2.8             Mapeo SQL ↔ Java (enums, `BigDecimal`)
  Doc 8, secciones 4.5, 6 y 10   Entidades, sesión y errores

**Terminado cuando**

-   Una prueba simple lanza y captura una `NegocioException` y la UI
    muestra el mensaje.

------------------------------------------------------------------------

## Etapa 2 -- Seguridad (CU-01, CU-02)

**Qué se construye**

-   Entidades `Rol` y `Usuario`; repositories.
-   `RolController/Service` y `UsuarioController/Service`.
-   `AuthController/Service`: iniciar sesión, cerrar sesión, usuario
    actual.
-   Creación del **usuario administrador inicial** (BCrypt) si la tabla
    `usuario` está vacía.
-   Pantallas: login, gestión de usuarios, gestión de roles.
-   Menú y botones según el rol.

**Qué consultar**

  Documento                         Para qué
  --------------------------------- --------------------------------------
  Doc 3, CU-01 y CU-02              Flujo, precondiciones, flujos alternos
  Doc 3, sección 3 (Seguridad)      Reglas RN-01 a RN-04
  Doc 6, secciones 3 y 4            Tablas `rol` y `usuario`
  Doc 7, secciones 6, 7 y 8         Métodos, DTO y reglas
  Doc 8, sección 6                  Sesión y BCrypt

**Terminado cuando**

-   Se puede iniciar sesión con el administrador, crear un usuario
    CAJERO y entrar con él viendo solo su menú.
-   Un usuario inactivo no puede iniciar sesión.
-   Nunca se muestra ni se guarda la contraseña en texto plano.

------------------------------------------------------------------------

## Etapa 3 -- Catálogos base

Categorías de producto, unidades de medida y medios de pago.

**Qué se construye**

-   Entidades y CRUD (con `cambiarEstado`) de los tres catálogos.
-   Pantallas de mantenimiento simples.

**Qué consultar**

  Documento                           Para qué
  ----------------------------------- --------------------------------
  Doc 6, secciones 6, 7 y 20          Tablas `categoria_producto`, `unidad_medida`, `medio_pago`
  Doc 6, sección 31                   Datos iniciales
  Doc 7, secciones 10, 11 y 18        Métodos y reglas
  Doc 4, secciones 6.1 y 8.3          Qué representan unidad y medio de pago

**Terminado cuando**

-   Se listan, crean, editan y desactivan los tres catálogos.
-   `factorBase` no acepta valores menores o iguales a cero.
-   Los nombres duplicados se rechazan con mensaje claro.

------------------------------------------------------------------------

## Etapa 4 -- Insumos (CU-04)

Solo el mantenimiento del insumo. Los movimientos van en la etapa 6.

**Qué se construye**

-   Entidad `Insumo`; `InsumoController/Service` con `listar`,
    `obtener`, `crear`, `actualizar`, `cambiarEstado`.
-   Filtro `bajoStock`.
-   Pantalla de insumos.

**Qué consultar**

  Documento                         Para qué
  --------------------------------- ----------------------------------------
  Doc 3, CU-04                      Flujo funcional
  Doc 3, sección 3                  Reglas de productos, insumos y recetas (RN-05 a RN-08)
  Doc 6, sección 8                  Tabla `insumo` (stock, mínimo, CHECK)
  Doc 7, sección 12                 Métodos, filtros y reglas
  Doc 5, sección 6.2                Tabla `insumo` en el modelo lógico

**Terminado cuando**

-   Se crea un insumo con stock inicial `0`.
-   El stock **no se puede editar** directamente desde el formulario;
    solo cambia por movimientos.
-   El filtro de bajo stock devuelve los insumos correctos.

------------------------------------------------------------------------

## Etapa 5 -- Productos, variantes y recetas (CU-03, CU-05)

**Qué se construye**

-   Entidades `Producto`, `VarianteProducto`, `Receta`,
    `DetalleReceta`.
-   `ProductoController/Service` (productos y variantes).
-   `RecetaController/Service` (`obtenerPorVariante`, `guardar`).
-   Pantallas: productos con sus variantes, y receta de una variante.

**Qué consultar**

  Documento                              Para qué
  -------------------------------------- ---------------------------------------
  Doc 3, CU-03 y CU-05                   Flujos
  Doc 3, sección 3                       Reglas de productos y recetas
  Doc 4, secciones 4, 5 y 10             Producto preparado vs. reventa; variante; receta
  Doc 6, secciones 9, 10, 11 y 12        Tablas del catálogo y receta
  Doc 7, secciones 13 y 14               Métodos, DTO y reglas
  Doc 7, sección 28                      `guardar receta` es transaccional

**Terminado cuando**

-   Se crea un producto PREPARADO con variantes y una receta con
    varios insumos.
-   Se crea un producto de REVENTA con variante vinculada a un insumo.
-   No se acepta una receta con insumos repetidos, inactivos o
    cantidades `<= 0`.
-   Una variante preparada sin receta queda marcada como no vendible
    (la validación se aplica al vender, etapa 10).

------------------------------------------------------------------------

## Etapa 6 -- Inventario (CU-13, CU-14, CU-15)

Se implementa **antes de Compras y Ventas**, porque ambas generan
movimientos de inventario.

**Qué se construye**

-   Entidad `MovimientoInventario`.
-   `InventarioService` con una operación interna reutilizable para
    registrar un movimiento y actualizar `stock_actual` (la usarán
    compras y ventas).
-   `InsumoController`: `registrarMerma`, `registrarAjuste`,
    `listarMovimientos`.
-   Pantallas: consulta de inventario, merma, ajuste, movimientos.

**Qué consultar**

  Documento                         Para qué
  --------------------------------- ----------------------------------------
  Doc 3, CU-13, CU-14, CU-15        Flujos
  Doc 3, sección 3 (Inventario)     Reglas de inventario
  Doc 4, sección 6.3                Qué es un movimiento
  Doc 5, sección 9                  Tabla `movimiento_inventario`
  Doc 6, secciones 22, 26 y 29      Tabla, tipos de movimiento y Kardex
  Doc 7, sección 12                 Merma, ajuste y movimientos

**Terminado cuando**

-   Una merma o un ajuste de salida **no puede dejar el stock negativo**.
-   Cada operación crea un movimiento con tipo, cantidad, usuario y
    motivo, y actualiza el stock en la misma transacción.
-   La lista de movimientos filtra por fecha y tipo.

------------------------------------------------------------------------

## Etapa 7 -- Clientes y proveedores (CU-16, CU-11)

**Qué se construye**

-   Entidades `Cliente` y `Proveedor`.
-   Controllers y Services con filtros (`buscar`, `estado`,
    `numeroDocumento`).
-   Pantallas de clientes y proveedores.

**Qué consultar**

  Documento                              Para qué
  -------------------------------------- -------------------------------------
  Doc 3, CU-11 y CU-16                   Flujos
  Doc 3, sección 3                       Reglas de proveedores, compras y clientes
  Doc 6, secciones 5 y 13                Tablas `cliente` y `proveedor` (CHECK de PERSONA/EMPRESA)
  Doc 7, secciones 9 y 15                Métodos y reglas

**Terminado cuando**

-   PERSONA exige nombres y apellidos; EMPRESA exige razón social.
-   El documento es opcional, pero único cuando existe.
-   Se puede buscar por nombre o documento.

------------------------------------------------------------------------

## Etapa 8 -- Compras (CU-12)

**Qué se construye**

-   Entidades `Compra` y `DetalleCompra`.
-   `CompraController/Service`: `crear`, `actualizar`, `listar`,
    `obtener`, `confirmar`.
-   Conversión de unidades (cantidad de compra → cantidad base).
-   Pantalla de compra con detalle de líneas y botón *Confirmar*.

**Qué consultar**

  Documento                             Para qué
  ------------------------------------- ---------------------------------------
  Doc 3, CU-12                          Flujo
  Doc 5, secciones 8.2, 8.3, 18 y 20    Compra, detalle, ejemplo con conversión y flujo transaccional
  Doc 6, secciones 14 y 15              Tablas `compra` y `detalle_compra`
  Doc 7, sección 16                     Métodos, cálculos y proceso de confirmación
  Doc 7, sección 28                     Transaccionalidad

**Terminado cuando**

-   Los totales y la cantidad base los calcula el Service, no la UI.
-   Unidades de magnitud distinta (por ejemplo, litros para un insumo
    en gramos) se rechazan con `UNIDAD_INCOMPATIBLE`.
-   Al confirmar, la compra pasa a CONFIRMADA, se genera
    `ENTRADA_COMPRA` y sube el stock, todo en una transacción.
-   Una compra confirmada no se puede editar.

------------------------------------------------------------------------

## Etapa 9 -- Caja (CU-09, CU-10)

**Qué se construye**

-   Entidades `Caja`, `SesionCaja`, `MovimientoCaja`.
-   `CajaController/Service`: estado, sesión actual, abrir, cerrar,
    movimientos manuales.
-   Pantalla de caja (abrir, ingresos/egresos, cierre con monto
    contado).

**Qué consultar**

  Documento                          Para qué
  ---------------------------------- -----------------------------------------
  Doc 3, CU-09 y CU-10               Flujos
  Doc 3, sección 3 (Caja)            Reglas RN-19 a RN-22
  Doc 4, sección 9                   Concepto de caja y sesión
  Doc 5, sección 10                  Tablas de caja
  Doc 6, secciones 16, 17 y 23       Tablas y **regla de una sola sesión abierta**
  Doc 7, sección 17                  Métodos y cálculo de monto esperado

**Terminado cuando**

-   No se puede abrir una segunda sesión (`CAJA_YA_ABIERTA`); la BD
    también lo impide como segunda barrera.
-   Al cerrar, el sistema calcula monto esperado y diferencia.
-   Los pagos de ventas **no** se duplican como movimientos manuales.

> La fórmula exacta del monto esperado (qué pagos y movimientos cuentan,
> y si solo el efectivo) debe confirmarse antes de implementar el
> cierre. Ver doc 3, sección 6, punto 2 (procedimiento real de apertura,
> arqueo y cierre de caja).

------------------------------------------------------------------------

## Etapa 10 -- Ventas (CU-06, CU-07, CU-08)

Es la etapa más importante. Se divide en tres partes.

### 10A -- Crear y editar venta

-   Entidades `Venta` y `DetalleVenta`.
-   `crear`, `actualizar` (solo `EN_PROCESO`), `listar`, `obtener`.
-   El Service toma el **precio vigente** y calcula subtotales y total.
-   Pantalla de punto de venta: elegir productos/variantes, cantidades,
    cliente opcional.

### 10B -- Confirmar venta con pagos

-   Entidad `Pago`.
-   `confirmar(id, ConfirmarVentaRequest)` con pago mixto y vuelto.
-   Descuento de insumos según receta y de productos de reventa.
-   Bloqueo de existencias con `PESSIMISTIC_WRITE`.

### 10C -- Ticket y consulta de ventas

-   `obtenerTicket` (solo venta confirmada).
-   Vista e impresión del ticket; consulta de ventas por filtros.

**Qué consultar**

  Documento                                Para qué
  ---------------------------------------- ------------------------------------------
  Doc 3, CU-06, CU-07 y CU-08              Flujos
  Doc 3, sección 3 (Ventas y pagos)        Reglas de ventas y pagos
  Doc 4, secciones 11 y 16                 Validación de stock y flujo conceptual de venta
  Doc 5, secciones 11, 12, 17 y 20         Tablas, ejemplo de venta y flujo transaccional
  Doc 6, secciones 18, 19, 21, 27 y 28     Tablas, reglas del backend y concurrencia
  Doc 6, sección 30                        Ticket
  Doc 7, secciones 19, 20 y 21             Métodos, proceso transaccional y errores
  Doc 8, sección 9                         `SwingWorker` y doble clic en *Confirmar*

**Terminado cuando**

-   Una venta con producto preparado descuenta los insumos de su receta.
-   Una venta con producto de reventa descuenta su insumo asociado.
-   Con stock insuficiente se rechaza con `STOCK_INSUFICIENTE` y el
    detalle (insumo, requerido, disponible) **sin cambiar nada**.
-   Sin caja abierta se rechaza con `CAJA_CERRADA`.
-   La suma de pagos debe igualar el total; el vuelto se calcula en el
    Service.
-   Una venta confirmada es inmutable.
-   Si algo falla a mitad del proceso, no queda ningún cambio parcial
    (rollback).

------------------------------------------------------------------------

## Etapa 11 -- Reportes (CU-17, CU-18)

**Qué se construye**

-   `ReporteController/Service` con consultas de solo lectura:
    ventas por periodo, productos vendidos, compras, inventario (con
    bajo stock) y sesiones de caja.
-   Pantallas de reportes con filtros de fecha y exportación básica.

**Qué consultar**

  Documento                           Para qué
  ----------------------------------- -------------------------------------
  Doc 3, CU-17 y CU-18                Qué debe mostrar cada reporte
  Doc 3, sección 3 (Reportes)         Reglas de reportes
  Doc 1, sección 4 (Reportes)         Alcance de reportes en V1
  Doc 7, sección 22                   Métodos
  Doc 6, sección 29                   Kardex futuro (no se implementa)

**Terminado cuando**

-   Los reportes devuelven los mismos números que se ven en la
    operación (ventas, stock actual).
-   Solo el rol ADMINISTRADOR accede a los reportes de ventas e
    inventario.

------------------------------------------------------------------------

## Etapa 12 -- Pruebas integrales con H2

Antes de cambiar de base de datos, se prueba el sistema completo.

**Escenario de recorrido completo**

``` text
1. Iniciar sesión como administrador
2. Crear usuarios por rol (cajero, compras, almacén)
3. Crear unidades, categorías, insumos, productos, variantes y recetas
4. Crear proveedor y registrar una compra; confirmarla
5. Verificar stock en inventario
6. Abrir caja
7. Registrar una venta con pago mixto; confirmarla
8. Verificar descuento de insumos y movimiento SALIDA_VENTA
9. Registrar merma y ajuste
10. Cerrar caja con monto contado
11. Consultar reportes
12. Comprobar permisos de cada rol
```

**Qué consultar**

  Documento                   Para qué
  --------------------------- ----------------------------------
  Doc 3, sección 3            Reglas de negocio a comprobar
  Doc 7, sección 20           Casos de error de venta
  Doc 8, sección 11           Pruebas de Service sobre H2 en memoria

**Terminado cuando**

-   El recorrido completo funciona sin errores y los datos quedan
    consistentes (stock, caja, movimientos).
-   Las pruebas de los Service críticos pasan: confirmar venta,
    confirmar compra, cierre de caja, merma y ajuste.

------------------------------------------------------------------------

## Etapa 13 -- Migración a PostgreSQL

**Qué se hace**

-   Crear la base `domina_erp` en PostgreSQL.
-   Ejecutar `domina-erp-postgresql.sql` (o la migración equivalente).
-   Crear `application-postgresql.properties` y cambiar el perfil
    activo.
-   Repetir el recorrido de la etapa 12.

**Qué consultar**

  Documento                         Para qué
  --------------------------------- ----------------------------------------
  Doc 8, secciones 7 y 8            Configuración y perfiles
  Doc 6, sección 17                 Diferencia del índice parcial de caja
  Doc 6, sección 28                 Concurrencia en PostgreSQL

**Terminado cuando**

-   Con PostgreSQL funcionan todas las pantallas **sin cambiar código de
    Controller, Service ni Repository**.
-   Se comprueba que no se pueden abrir dos sesiones de caja
    simultáneas.

------------------------------------------------------------------------

# 6. Resumen del orden

  Etapa   Contenido                              Casos de uso
  ------- -------------------------------------- ----------------------
  0       Proyecto y arranque                    --
  1       Base técnica compartida                --
  2       Seguridad                              CU-01, CU-02
  3       Categorías, unidades, medios de pago   --
  4       Insumos                                CU-04
  5       Productos, variantes y recetas         CU-03, CU-05
  6       Inventario                             CU-13, CU-14, CU-15
  7       Clientes y proveedores                 CU-16, CU-11
  8       Compras                                CU-12
  9       Caja                                   CU-09, CU-10
  10      Ventas (A, B, C)                       CU-06, CU-07, CU-08
  11      Reportes                               CU-17, CU-18
  12      Pruebas integrales (H2)                --
  13      Migración a PostgreSQL                 --

------------------------------------------------------------------------

# 7. Puntos a confirmar antes de implementar

  Tema                                     Antes de la etapa   Estado
  ---------------------------------------- ------------------- --------------------------
  Flyway o inicializador propio            0                   Resuelto: Flyway
  Matriz de permisos y un rol por usuario  2                   Resuelto (ver abajo)
  Fechas: `OffsetDateTime` en entidad y `LocalDateTime` en DTO   1   Resuelto (ver abajo)
  Pendientes por validar con Domina        según el tema       Pendiente (operativo)
  Fórmula del monto esperado en caja       9                   Pendiente (antes de Etapa 9)

**Detalle de los resueltos**

-   **Flyway (Etapa 0):** se usa Flyway con migración por perfil
    (`db/migration/h2/V1__esquema_inicial.sql`). Decisión y estado en el
    doc 8, sección 7.3.
-   **Matriz de permisos y un rol por usuario (Etapa 2):** se valida la
    matriz del doc 7, sección 27, contra los actores del doc 1. V1 asigna
    **un rol por usuario** (`usuario.id_rol`, FK `NOT NULL`); no se cambia
    el modelo. `ADMINISTRADOR` **no** es superusuario: se respeta la
    matriz (`E`/`L`) y `SesionUsuario.requerirRol` es estricto. Los
    nombres de rol se centralizan en `com.domina.erp.seguridad.Roles`.
-   **Fechas (Etapa 1):** en entidades `OffsetDateTime` (columna
    `TIMESTAMP WITH TIME ZONE`); en DTO `LocalDateTime`. Ver doc 6,
    sección 2.8, y doc 7, sección 2.6.

**Pendientes**

-   **Validar con Domina (doc 3, sección 6):** medios de pago, arqueo de
    caja, recetas, control de existencias, recepción de compras y mermas.
-   **Fórmula del monto esperado en caja:** confirmar antes de la Etapa 9
    (doc 3, sección 6; doc 7, sección 17).

------------------------------------------------------------------------

# 8. Diferencia con el orden del doc 7

El doc 7 (sección 31) coloca **Compras antes de Inventario**. Aquí
Inventario va antes (etapa 6), porque la confirmación de una compra
genera un movimiento `ENTRADA_COMPRA` y actualiza el stock mediante el
servicio de inventario. Si se sigue este documento, conviene actualizar
la sección 31 del doc 7 para que coincidan.
