# Modelo Lógico de Base de Datos

## ERP -- Domina Café de Especialidad

**Proyecto:** ERP básico para Domina -- Café de Especialidad (MAGNO CAFE
S.A.C.)\
**Motor objetivo:** PostgreSQL\
**Etapa:** Modelo lógico\
**Versión:** Primera versión funcional

------------------------------------------------------------------------

# 1. Objetivo

El presente documento transforma el modelo conceptual del ERP en un
modelo lógico de base de datos.

En esta etapa se definen:

-   Tablas lógicas.
-   Atributos.
-   Claves primarias.
-   Claves foráneas.
-   Campos obligatorios y opcionales.
-   Restricciones de unicidad.
-   Estados principales.
-   Relaciones.
-   Reglas de integridad.

Todavía no se fijan todos los tipos físicos específicos de PostgreSQL ni
se generan las sentencias `CREATE TABLE`. Esto corresponderá al modelo
físico.

------------------------------------------------------------------------

# 2. Decisiones generales

1.  Se utilizará PostgreSQL.
2.  Las claves principales serán identificadores numéricos
    autogenerados.
3.  Cada usuario tendrá un único rol.
4.  Los registros históricos importantes no se eliminarán físicamente.
5.  Los catálogos principales utilizarán un estado para permitir su
    desactivación.
6.  El cliente será opcional dentro de una venta.
7.  Se permitirán clientes persona y empresa en una misma estructura.
8.  Los productos tendrán variantes.
9.  Los productos podrán ser preparados o de reventa.
10. Los productos preparados consumirán inventario mediante recetas.
11. Los productos de reventa consumirán directamente una existencia
    inventariable.
12. Se manejarán conversiones de unidades.
13. El inventario tendrá stock actual y stock mínimo.
14. Los movimientos de inventario conservarán la trazabilidad necesaria
    para implementar posteriormente un Kardex.
15. Una venta podrá tener múltiples pagos.
16. Se permitirán pagos mixtos.
17. La primera versión utilizará una sola caja física.
18. Una venta confirmada no podrá anularse.
19. Una compra confirmada no podrá anularse en la primera versión.
20. El sistema bloqueará una venta cuando no exista stock suficiente.
21. El comprobante será un ticket interno; no se implementará
    facturación electrónica SUNAT en V1.
22. No se implementará una auditoría completa; se conservará el usuario
    responsable en las operaciones relevantes.

------------------------------------------------------------------------

# 3. Seguridad

## 3.1 Tabla `rol`

Define los roles disponibles en el ERP.

  Campo           Restricción lógica
  --------------- --------------------
  `id_rol`        PK
  `nombre`        NOT NULL, UNIQUE
  `descripcion`   NULL
  `estado`        NOT NULL

Ejemplos:

-   ADMINISTRADOR
-   CAJERO
-   COMPRAS
-   ALMACEN

### Relación

``` text
ROL 1 ───────── N USUARIO
```

------------------------------------------------------------------------

## 3.2 Tabla `usuario`

Representa las cuentas que pueden iniciar sesión.

  Campo             Restricción lógica
  ----------------- -----------------------------
  `id_usuario`      PK
  `id_rol`          FK → `rol.id_rol`, NOT NULL
  `nombres`         NOT NULL
  `apellidos`       NOT NULL
  `username`        NOT NULL, UNIQUE
  `password_hash`   NOT NULL
  `estado`          NOT NULL

La contraseña nunca deberá almacenarse directamente. El sistema
almacenará únicamente su hash.

------------------------------------------------------------------------

# 4. Clientes

## 4.1 Tabla `cliente`

Permite registrar tanto personas como empresas.

  Campo                Restricción lógica
  -------------------- --------------------
  `id_cliente`         PK
  `tipo_cliente`       NOT NULL
  `tipo_documento`     NULL
  `numero_documento`   NULL, UNIQUE
  `nombres`            NULL
  `apellidos`          NULL
  `razon_social`       NULL
  `telefono`           NULL
  `correo`             NULL
  `estado`             NOT NULL

### Valores conceptuales

`tipo_cliente`:

-   PERSONA
-   EMPRESA

`tipo_documento` podrá considerar:

-   DNI
-   RUC
-   OTRO

### Reglas

Para una persona se utilizarán principalmente nombres y apellidos.

Para una empresa se utilizará principalmente la razón social.

Una venta podrá existir sin cliente identificado.

``` text
CLIENTE 1 ───── 0..N VENTA
```

------------------------------------------------------------------------

# 5. Catálogo

## 5.1 Tabla `categoria_producto`

  Campo            Restricción lógica
  ---------------- --------------------
  `id_categoria`   PK
  `nombre`         NOT NULL, UNIQUE
  `descripcion`    NULL
  `estado`         NOT NULL

Ejemplos:

-   Cafés.
-   Bebidas frías.
-   Postres.
-   Alimentos.
-   Productos envasados.

------------------------------------------------------------------------

## 5.2 Tabla `producto`

Representa el producto comercial general.

  Campo             Restricción lógica
  ----------------- --------------------------------------------------
  `id_producto`     PK
  `id_categoria`    FK → `categoria_producto.id_categoria`, NOT NULL
  `nombre`          NOT NULL
  `descripcion`     NULL
  `tipo_producto`   NOT NULL
  `estado`          NOT NULL

### Tipos de producto

-   `PREPARADO`
-   `REVENTA`

El precio no se guarda en esta tabla, porque pertenece a la variante
vendible.

------------------------------------------------------------------------

## 5.3 Tabla `variante_producto`

Representa la presentación concreta que se selecciona en una venta.

  Campo                 Restricción lógica
  --------------------- ---------------------------------------
  `id_variante`         PK
  `id_producto`         FK → `producto.id_producto`, NOT NULL
  `id_insumo_reventa`   FK → `insumo.id_insumo`, NULL
  `nombre`              NOT NULL
  `precio`              NOT NULL
  `estado`              NOT NULL

Ejemplo:

``` text
Cappuccino
├── Pequeño
├── Mediano
└── Grande
```

Cada variante puede tener un precio diferente.

Para productos de tipo `REVENTA`, `id_insumo_reventa` permitirá
relacionar la variante con la existencia que debe descontarse
directamente.

Ejemplo:

``` text
Agua
└── 600 ml
      └── Insumo inventariable: Agua 600 ml
```

------------------------------------------------------------------------

# 6. Unidades e inventario

## 6.1 Tabla `unidad_medida`

Permite trabajar con distintas unidades y realizar conversiones.

  Campo           Restricción lógica
  --------------- --------------------
  `id_unidad`     PK
  `nombre`        NOT NULL, UNIQUE
  `simbolo`       NOT NULL
  `magnitud`      NOT NULL
  `factor_base`   NOT NULL
  `estado`        NOT NULL

Ejemplo:

  Unidad      Magnitud     Factor base
  ----------- ---------- -------------
  gramo       MASA                   1
  kilogramo   MASA                1000
  mililitro   VOLUMEN                1
  litro       VOLUMEN             1000
  unidad      UNIDAD                 1

Ejemplo de conversión:

``` text
2 kg × 1000 = 2000 g
3 L × 1000 = 3000 ml
```

Las conversiones solo podrán realizarse entre unidades compatibles de
una misma magnitud.

------------------------------------------------------------------------

## 6.2 Tabla `insumo`

Representa una existencia controlada por inventario.

  Campo              Restricción lógica
  ------------------ ------------------------------------------
  `id_insumo`        PK
  `id_unidad_base`   FK → `unidad_medida.id_unidad`, NOT NULL
  `nombre`           NOT NULL
  `descripcion`      NULL
  `stock_actual`     NOT NULL
  `stock_minimo`     NOT NULL
  `estado`           NOT NULL

Ejemplo:

``` text
Café en grano
Unidad base: g
Stock actual: 5250

Leche
Unidad base: ml
Stock actual: 8500
```

Las recetas y movimientos de inventario trabajarán utilizando la unidad
base del insumo.

------------------------------------------------------------------------

# 7. Recetas

## 7.1 Tabla `receta`

  -----------------------------------------------------------------------
  Campo                               Restricción lógica
  ----------------------------------- -----------------------------------
  `id_receta`                         PK

  `id_variante`                       FK →
                                      `variante_producto.id_variante`,
                                      NOT NULL, UNIQUE

  `estado`                            NOT NULL
  -----------------------------------------------------------------------

Una variante preparada tendrá como máximo una receta activa dentro de la
primera versión.

------------------------------------------------------------------------

## 7.2 Tabla `detalle_receta`

  Campo                 Restricción lógica
  --------------------- -----------------------------------
  `id_detalle_receta`   PK
  `id_receta`           FK → `receta.id_receta`, NOT NULL
  `id_insumo`           FK → `insumo.id_insumo`, NOT NULL
  `cantidad`            NOT NULL

La cantidad se registra utilizando la unidad base del insumo.

Ejemplo:

``` text
Cappuccino grande

Café       20 g
Leche     300 ml
```

### Restricción

``` text
UNIQUE(id_receta, id_insumo)
```

Un mismo insumo no deberá aparecer repetido dentro de la misma receta.

------------------------------------------------------------------------

# 8. Proveedores y compras

## 8.1 Tabla `proveedor`

  Campo                   Restricción lógica
  ----------------------- --------------------
  `id_proveedor`          PK
  `tipo_documento`        NULL
  `numero_documento`      NULL, UNIQUE
  `nombre_razon_social`   NOT NULL
  `telefono`              NULL
  `correo`                NULL
  `estado`                NOT NULL

Un insumo podrá adquirirse de diferentes proveedores. No se crea una
relación fija proveedor-insumo; esta información se obtiene mediante el
historial de compras.

------------------------------------------------------------------------

## 8.2 Tabla `compra`

  Campo                Restricción lógica
  -------------------- -----------------------------------------
  `id_compra`          PK
  `id_proveedor`       FK → `proveedor.id_proveedor`, NOT NULL
  `id_usuario`         FK → `usuario.id_usuario`, NOT NULL
  `fecha`              NOT NULL
  `tipo_documento`     NULL
  `numero_documento`   NULL
  `total`              NOT NULL
  `estado`             NOT NULL

### Estados

``` text
EN_PROCESO
CONFIRMADA
```

Una compra confirmada no podrá anularse en V1.

------------------------------------------------------------------------

## 8.3 Tabla `detalle_compra`

  Campo                 Restricción lógica
  --------------------- ------------------------------------------
  `id_detalle_compra`   PK
  `id_compra`           FK → `compra.id_compra`, NOT NULL
  `id_insumo`           FK → `insumo.id_insumo`, NOT NULL
  `id_unidad_compra`    FK → `unidad_medida.id_unidad`, NOT NULL
  `cantidad_compra`     NOT NULL
  `factor_conversion`   NOT NULL
  `cantidad_base`       NOT NULL
  `costo_unitario`      NOT NULL
  `subtotal`            NOT NULL

Ejemplo:

``` text
Compra:
2 kg de café

cantidad_compra = 2
unidad_compra = kg
factor_conversion = 1000
cantidad_base = 2000 g
```

Al confirmar la compra, el inventario recibe `2000 g`.

Guardar el factor y la cantidad convertida en el detalle permite
conservar exactamente cómo se interpretó la operación.

------------------------------------------------------------------------

# 9. Movimiento de inventario

## 9.1 Tabla `movimiento_inventario`

Conserva la trazabilidad de entradas y salidas.

  Campo               Restricción lógica
  ------------------- -----------------------------------
  `id_movimiento`     PK
  `id_insumo`         FK → `insumo.id_insumo`, NOT NULL
  `id_usuario`        FK → `usuario.id_usuario`, NULL
  `id_compra`         FK → `compra.id_compra`, NULL
  `id_venta`          FK → `venta.id_venta`, NULL
  `tipo_movimiento`   NOT NULL
  `cantidad`          NOT NULL
  `fecha`             NOT NULL
  `motivo`            NULL

### Tipos

-   `ENTRADA_COMPRA`
-   `SALIDA_VENTA`
-   `MERMA`
-   `AJUSTE_ENTRADA`
-   `AJUSTE_SALIDA`

La cantidad se registra en la unidad base del insumo.

Ejemplo:

``` text
Café

+2000 g    ENTRADA_COMPRA
-40 g      SALIDA_VENTA
-100 g     MERMA
+50 g      AJUSTE_ENTRADA
```

Esta tabla será la base para implementar posteriormente el Kardex.

No se requiere una tabla adicional llamada `kardex`.

------------------------------------------------------------------------

# 10. Caja

## 10.1 Tabla `caja`

Aunque la primera versión manejará una sola caja, se mantiene la
entidad.

  Campo       Restricción lógica
  ----------- --------------------
  `id_caja`   PK
  `nombre`    NOT NULL
  `estado`    NOT NULL

Ejemplo inicial:

``` text
1 | Caja principal | ACTIVO
```

------------------------------------------------------------------------

## 10.2 Tabla `sesion_caja`

Representa una apertura y cierre.

  Campo                   Restricción lógica
  ----------------------- -------------------------------------
  `id_sesion_caja`        PK
  `id_caja`               FK → `caja.id_caja`, NOT NULL
  `id_usuario_apertura`   FK → `usuario.id_usuario`, NOT NULL
  `fecha_apertura`        NOT NULL
  `monto_inicial`         NOT NULL
  `fecha_cierre`          NULL
  `monto_esperado`        NULL
  `monto_contado`         NULL
  `diferencia`            NULL
  `estado`                NOT NULL

### Estados

-   `ABIERTA`
-   `CERRADA`

En V1 solamente se permitirá la sesión abierta admitida por las reglas
de la caja principal.

------------------------------------------------------------------------

## 10.3 Tabla `movimiento_caja`

Registra ingresos o egresos manuales adicionales.

  Campo                  Restricción lógica
  ---------------------- ---------------------------------------------
  `id_movimiento_caja`   PK
  `id_sesion_caja`       FK → `sesion_caja.id_sesion_caja`, NOT NULL
  `id_usuario`           FK → `usuario.id_usuario`, NOT NULL
  `tipo`                 NOT NULL
  `monto`                NOT NULL
  `motivo`               NOT NULL
  `fecha`                NOT NULL

### Tipos

-   `INGRESO`
-   `EGRESO`

Los pagos provenientes de ventas no se duplicarán como movimientos
manuales de caja.

------------------------------------------------------------------------

# 11. Ventas

## 11.1 Tabla `venta`

  Campo              Restricción lógica
  ------------------ ---------------------------------------------
  `id_venta`         PK
  `id_usuario`       FK → `usuario.id_usuario`, NOT NULL
  `id_cliente`       FK → `cliente.id_cliente`, NULL
  `id_sesion_caja`   FK → `sesion_caja.id_sesion_caja`, NOT NULL
  `fecha`            NOT NULL
  `subtotal`         NOT NULL
  `total`            NOT NULL
  `estado`           NOT NULL

### Estados

``` text
EN_PROCESO
CONFIRMADA
```

No existirá el estado `ANULADA` en la primera versión.

Una venta confirmada:

-   no podrá volver a `EN_PROCESO`;
-   no podrá eliminarse;
-   no podrá anularse;
-   habrá generado sus efectos definitivos en inventario y caja.

------------------------------------------------------------------------

## 11.2 Tabla `detalle_venta`

  Campo                Restricción lógica
  -------------------- ------------------------------------------------
  `id_detalle_venta`   PK
  `id_venta`           FK → `venta.id_venta`, NOT NULL
  `id_variante`        FK → `variante_producto.id_variante`, NOT NULL
  `cantidad`           NOT NULL
  `precio_unitario`    NOT NULL
  `subtotal`           NOT NULL

El precio utilizado debe conservarse en el detalle.

Ejemplo:

``` text
Hoy:
Cappuccino grande = S/ 12

Venta:
2 × S/ 12 = S/ 24

Posteriormente:
Cappuccino grande = S/ 14
```

La venta histórica debe continuar mostrando `S/ 12` como precio
unitario.

------------------------------------------------------------------------

# 12. Pagos

## 12.1 Tabla `medio_pago`

  Campo             Restricción lógica
  ----------------- --------------------
  `id_medio_pago`   PK
  `nombre`          NOT NULL, UNIQUE
  `tipo`            NOT NULL
  `estado`          NOT NULL

Ejemplos:

-   Efectivo.
-   Yape.
-   Plin.
-   Tarjeta.

------------------------------------------------------------------------

## 12.2 Tabla `pago`

Permite pagos simples y mixtos.

  Campo              Restricción lógica
  ------------------ -------------------------------------------
  `id_pago`          PK
  `id_venta`         FK → `venta.id_venta`, NOT NULL
  `id_medio_pago`    FK → `medio_pago.id_medio_pago`, NOT NULL
  `monto`            NOT NULL
  `monto_recibido`   NULL
  `vuelto`           NULL
  `referencia`       NULL
  `fecha`            NOT NULL

Ejemplo de pago mixto:

``` text
Venta: S/ 30

Yape       S/ 20
Efectivo   S/ 10
```

Ejemplo de efectivo:

``` text
Monto aplicado: S/ 17
Monto recibido: S/ 20
Vuelto: S/ 3
```

Para medios digitales podrá utilizarse `referencia` cuando corresponda.

------------------------------------------------------------------------

# 13. Ticket de venta

No se creará una tabla `ticket` en la primera versión.

El ticket se genera utilizando:

``` text
VENTA
├── DETALLE_VENTA
├── PAGO
├── MEDIO_PAGO
├── CLIENTE (opcional)
├── USUARIO
└── SESION_CAJA
```

Como la primera versión no integra facturación electrónica con SUNAT, no
es necesario introducir todavía entidades de comprobantes electrónicos,
series o correlativos tributarios.

------------------------------------------------------------------------

# 14. Modelo relacional resumido

``` text
ROL
PK id_rol

USUARIO
PK id_usuario
FK id_rol → ROL

CLIENTE
PK id_cliente

CATEGORIA_PRODUCTO
PK id_categoria

PRODUCTO
PK id_producto
FK id_categoria → CATEGORIA_PRODUCTO

UNIDAD_MEDIDA
PK id_unidad

INSUMO
PK id_insumo
FK id_unidad_base → UNIDAD_MEDIDA

VARIANTE_PRODUCTO
PK id_variante
FK id_producto → PRODUCTO
FK id_insumo_reventa → INSUMO [NULL]

RECETA
PK id_receta
FK id_variante → VARIANTE_PRODUCTO [UNIQUE]

DETALLE_RECETA
PK id_detalle_receta
FK id_receta → RECETA
FK id_insumo → INSUMO
UNIQUE (id_receta, id_insumo)

PROVEEDOR
PK id_proveedor

COMPRA
PK id_compra
FK id_proveedor → PROVEEDOR
FK id_usuario → USUARIO

DETALLE_COMPRA
PK id_detalle_compra
FK id_compra → COMPRA
FK id_insumo → INSUMO
FK id_unidad_compra → UNIDAD_MEDIDA

CAJA
PK id_caja

SESION_CAJA
PK id_sesion_caja
FK id_caja → CAJA
FK id_usuario_apertura → USUARIO

VENTA
PK id_venta
FK id_usuario → USUARIO
FK id_cliente → CLIENTE [NULL]
FK id_sesion_caja → SESION_CAJA

DETALLE_VENTA
PK id_detalle_venta
FK id_venta → VENTA
FK id_variante → VARIANTE_PRODUCTO

MEDIO_PAGO
PK id_medio_pago

PAGO
PK id_pago
FK id_venta → VENTA
FK id_medio_pago → MEDIO_PAGO

MOVIMIENTO_INVENTARIO
PK id_movimiento
FK id_insumo → INSUMO
FK id_usuario → USUARIO [NULL]
FK id_compra → COMPRA [NULL]
FK id_venta → VENTA [NULL]

MOVIMIENTO_CAJA
PK id_movimiento_caja
FK id_sesion_caja → SESION_CAJA
FK id_usuario → USUARIO
```

**Total inicial: 21 tablas lógicas.**

------------------------------------------------------------------------

# 15. DER lógico en Mermaid

``` mermaid
erDiagram

    ROL ||--o{ USUARIO : tiene

    CATEGORIA_PRODUCTO ||--o{ PRODUCTO : clasifica
    PRODUCTO ||--|{ VARIANTE_PRODUCTO : posee

    UNIDAD_MEDIDA ||--o{ INSUMO : unidad_base
    INSUMO o|--o{ VARIANTE_PRODUCTO : inventario_reventa

    VARIANTE_PRODUCTO ||--o| RECETA : posee
    RECETA ||--|{ DETALLE_RECETA : contiene
    INSUMO ||--o{ DETALLE_RECETA : utilizado

    PROVEEDOR ||--o{ COMPRA : abastece
    USUARIO ||--o{ COMPRA : registra
    COMPRA ||--|{ DETALLE_COMPRA : contiene
    INSUMO ||--o{ DETALLE_COMPRA : adquirido
    UNIDAD_MEDIDA ||--o{ DETALLE_COMPRA : comprado_en

    CAJA ||--o{ SESION_CAJA : posee
    USUARIO ||--o{ SESION_CAJA : responsable

    CLIENTE o|--o{ VENTA : asociado
    USUARIO ||--o{ VENTA : registra
    SESION_CAJA ||--o{ VENTA : contiene

    VENTA ||--|{ DETALLE_VENTA : contiene
    VARIANTE_PRODUCTO ||--o{ DETALLE_VENTA : vendido

    VENTA ||--|{ PAGO : recibe
    MEDIO_PAGO ||--o{ PAGO : utilizado

    INSUMO ||--o{ MOVIMIENTO_INVENTARIO : movimientos
    USUARIO o|--o{ MOVIMIENTO_INVENTARIO : registra
    COMPRA o|--o{ MOVIMIENTO_INVENTARIO : origina
    VENTA o|--o{ MOVIMIENTO_INVENTARIO : origina

    SESION_CAJA ||--o{ MOVIMIENTO_CAJA : contiene
    USUARIO ||--o{ MOVIMIENTO_CAJA : registra
```

------------------------------------------------------------------------

# 16. Reglas de integridad

1.  `usuario.username` debe ser único.
2.  La contraseña debe almacenarse mediante un hash y nunca como texto
    plano.
3.  El número de documento de un cliente debe ser único cuando exista.
4.  El número de documento de un proveedor debe ser único cuando exista.
5.  Los registros históricos no deben eliminarse físicamente cuando su
    eliminación afecte la trazabilidad.
6.  El precio de una variante no puede ser negativo.
7.  El stock actual no puede ser negativo.
8.  El stock mínimo no puede ser negativo.
9.  Las cantidades utilizadas en recetas deben ser mayores que cero.
10. Las cantidades de compra deben ser mayores que cero.
11. Los costos de compra no pueden ser negativos.
12. Las cantidades de detalle de venta deben ser mayores que cero.
13. Los pagos deben tener un monto válido mayor que cero.
14. Una venta debe contener al menos un detalle.
15. Una compra debe contener al menos un detalle.
16. Una receta debe contener al menos un detalle.
17. Una venta confirmada no podrá modificarse, eliminarse ni anularse en
    V1.
18. Una compra confirmada no podrá anularse en V1.
19. Una venta no podrá confirmarse si no existe stock suficiente.
20. Solo podrán venderse productos y variantes activos.
21. Solo podrán utilizarse medios de pago activos.
22. Una venta confirmada debe pertenecer a una sesión de caja que se
    encontraba abierta al momento de confirmarse.
23. La suma de los pagos aplicados deberá corresponder al importe
    cobrado de la venta.
24. El vuelto no representa un pago adicional.
25. No se permitirán movimientos que produzcan stock negativo.
26. Las conversiones solamente podrán realizarse entre unidades
    compatibles de la misma magnitud.
27. Una variante de producto preparado consumirá inventario mediante su
    receta.
28. Una variante de producto de reventa consumirá directamente la
    existencia asociada mediante `id_insumo_reventa`.
29. El precio aplicado a una venta se conservará en `detalle_venta`.
30. Las entradas, salidas, mermas y ajustes deberán conservarse en
    `movimiento_inventario`.

------------------------------------------------------------------------

# 17. Ejemplo de venta completa

``` text
VENTA #100

Cliente: Josué (opcional)
Cajero: Usuario #4
Sesión de caja: #15

DETALLE
--------------------------------
2 Cappuccino Grande      S/ 24
1 Agua 600 ml             S/ 3
--------------------------------
TOTAL                    S/ 27
```

Pago:

``` text
Yape       S/ 20
Efectivo    S/ 7
----------------
Total      S/ 27
```

Si cada Cappuccino Grande consume:

``` text
20 g café
300 ml leche
```

entonces dos unidades consumen:

``` text
40 g café
600 ml leche
```

y el agua de reventa consume:

``` text
1 unidad de Agua 600 ml
```

Los movimientos generados serían conceptualmente:

``` text
SALIDA_VENTA | Café  | 40 g
SALIDA_VENTA | Leche | 600 ml
SALIDA_VENTA | Agua  | 1 unidad
```

Todos asociados a la venta `#100`.

------------------------------------------------------------------------

# 18. Ejemplo de compra con conversión

Compra:

``` text
Proveedor: Proveedor X

2 kg de café
10 L de leche
```

Conversión:

``` text
2 kg × 1000 = 2000 g
10 L × 1000 = 10000 ml
```

Inventario:

``` text
ENTRADA_COMPRA | Café  | +2000 g
ENTRADA_COMPRA | Leche | +10000 ml
```

Las recetas posteriormente consumen esas existencias utilizando las
unidades base.

------------------------------------------------------------------------

# 19. Kardex futuro

No se necesita una tabla adicional para implementar el Kardex.

La información podrá obtenerse de:

``` text
INSUMO
   ↓
MOVIMIENTO_INVENTARIO
```

Ejemplo:

``` text
KARDEX – Café en grano

Fecha       Movimiento         Entrada     Salida
-------------------------------------------------
01/10       Compra             2000 g
01/10       Venta                           40 g
01/10       Merma                          100 g
01/10       Ajuste               50 g
```

Por ello, aunque la interfaz de Kardex no se implemente inicialmente, la
base de datos estará preparada para incorporarla posteriormente.

------------------------------------------------------------------------

# 20. Operaciones transaccionales

Las operaciones que afectan varias tablas deberán ejecutarse como una
única transacción en la futura implementación.

## Confirmar venta

``` text
INICIO TRANSACCIÓN

1. Validar sesión de caja.
2. Validar productos y variantes.
3. Calcular consumo requerido.
4. Validar stock.
5. Registrar/confirmar venta.
6. Registrar detalles.
7. Registrar pagos.
8. Registrar movimientos de inventario.
9. Actualizar stock_actual.
10. Confirmar operación.

COMMIT
```

Si alguna operación falla:

``` text
ROLLBACK
```

## Confirmar compra

``` text
INICIO TRANSACCIÓN

1. Validar proveedor.
2. Validar insumos.
3. Convertir cantidades a unidades base.
4. Registrar/confirmar compra.
5. Registrar detalles.
6. Registrar movimientos de inventario.
7. Actualizar stock_actual.
8. Confirmar operación.

COMMIT
```

------------------------------------------------------------------------

# 21. Aspectos para el modelo físico

En la siguiente etapa deberán definirse específicamente para PostgreSQL:

-   `BIGINT` y estrategia de generación de identificadores.
-   Longitudes de `VARCHAR`.
-   `NUMERIC` para importes y cantidades.
-   `TIMESTAMP` para fechas.
-   `BOOLEAN` o valores controlados para estados cuando corresponda.
-   Restricciones `CHECK`.
-   Restricciones `UNIQUE`.
-   Acciones `ON DELETE` y `ON UPDATE`.
-   Índices.
-   Restricción para una única sesión de caja abierta.
-   Precisión de factores de conversión.
-   Validaciones de DNI/RUC que se quieran implementar.
-   Implementación de estados.
-   Estrategia para impedir stock negativo bajo concurrencia.
-   Estrategia transaccional de confirmación de ventas y compras.

------------------------------------------------------------------------

# 22. Próximo paso

Una vez aprobado este modelo lógico, corresponde desarrollar el **modelo
físico para PostgreSQL**.

El modelo físico convertirá estas estructuras en tablas reales y
definirá:

``` text
Tabla lógica
      ↓
Tipos PostgreSQL
      ↓
PK / FK
      ↓
NOT NULL
      ↓
UNIQUE
      ↓
CHECK
      ↓
Índices
      ↓
DDL CREATE TABLE
```

Después de validar el modelo físico se podrá generar un archivo `.sql`
listo para crear la base de datos y comenzar la implementación mediante
JPA u otra tecnología de persistencia.
