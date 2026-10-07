# Modelo Conceptual de Datos

## ERP -- Domina Café de Especialidad

**Proyecto:** ERP básico para Domina -- Café de Especialidad (MAGNO CAFE
S.A.C.)\
**Versión:** Primera versión funcional\
**Etapa:** Modelado conceptual de datos

------------------------------------------------------------------------

# 1. Objetivo del modelo conceptual

El presente modelo conceptual identifica las entidades principales del
ERP, sus responsabilidades y las relaciones necesarias para representar
las operaciones definidas en los casos de uso.

En esta etapa todavía no se definen tipos de datos SQL, claves físicas,
índices ni sentencias `CREATE TABLE`. El objetivo es validar primero la
estructura del negocio y las relaciones entre sus conceptos.

El modelo se ha mantenido deliberadamente simple para que la primera
versión sea viable, pero se han dejado estructuras que permitan ampliar
posteriormente funciones como Kardex sin rediseñar el núcleo del
sistema.

------------------------------------------------------------------------

# 2. Decisiones funcionales consideradas

Para construir el modelo se consideran las siguientes decisiones:

1.  Cada usuario tendrá un solo rol.
2.  Los clientes podrán registrarse, pero asociar un cliente a una venta
    será opcional.
3.  Los clientes podrán ser personas o empresas, por lo que la
    identificación deberá distinguir el tipo y número de documento.
4.  Los productos estarán organizados por categorías.
5.  Un producto podrá tener una o varias variantes.
6.  Las variantes podrán tener precios diferentes.
7.  Las variantes de productos preparados podrán utilizar recetas
    diferentes.
8.  Existirán productos preparados y productos de reventa.
9.  Se manejarán diferentes unidades de medida.
10. El inventario conservará movimientos para permitir trazabilidad y
    facilitar un futuro Kardex.
11. El sistema bloqueará la confirmación de una venta si no existe stock
    suficiente para cubrir el consumo requerido.
12. Una compra podrá contener varios insumos.
13. Un mismo insumo podrá ser adquirido a diferentes proveedores.
14. Una venta podrá utilizar pagos mixtos.
15. La primera versión manejará una sola caja física.
16. No se permitirá anular compras en la primera versión.
17. Una venta confirmada no podrá anularse.
18. Al confirmar una venta se descontará automáticamente el inventario
    correspondiente.
19. El comprobante de la primera versión será un ticket interno de
    venta.
20. No se implementará facturación electrónica real con SUNAT en esta
    versión.

------------------------------------------------------------------------

# 3. Entidades conceptuales

## 3.1 Rol

Representa el rol funcional asignado a un usuario.

Ejemplos:

-   Administrador
-   Personal de atención / Cajero
-   Encargado de compras
-   Encargado de almacén

### Relaciones

-   Un **Rol** puede estar asignado a varios **Usuarios**.
-   Cada **Usuario** pertenece a un solo **Rol**.

------------------------------------------------------------------------

## 3.2 Usuario

Representa a una persona autorizada para utilizar el ERP.

Permitirá identificar quién registra ventas, compras, sesiones de caja,
movimientos y demás operaciones que requieran trazabilidad.

### Relaciones

-   Pertenece a un **Rol**.
-   Puede registrar múltiples **Ventas**.
-   Puede registrar múltiples **Compras**.
-   Puede ser responsable de múltiples **Sesiones de caja**.
-   Puede registrar movimientos de inventario cuando corresponda.

------------------------------------------------------------------------

## 3.3 Cliente

Representa a un cliente identificado de Domina.

El registro del cliente no será obligatorio para realizar una venta.

Conceptualmente se deberá distinguir entre:

-   Persona natural.
-   Empresa.

La identificación podrá manejar tipos como DNI o RUC sin guardar ambos
conceptos en un único campo ambiguo.

### Información conceptual

-   Tipo de cliente.
-   Nombre o nombres.
-   Apellidos cuando corresponda.
-   Razón social cuando corresponda.
-   Tipo de documento.
-   Número de documento.
-   Teléfono.
-   Correo.

### Relaciones

-   Un **Cliente** puede estar asociado a múltiples **Ventas**.
-   Una **Venta** puede no tener cliente identificado.

------------------------------------------------------------------------

# 4. Catálogo de productos

## 4.1 CategoriaProducto

Permite organizar los productos ofrecidos por la cafetería.

Ejemplos:

-   Cafés.
-   Bebidas frías.
-   Bebidas sin café.
-   Postres.
-   Alimentos.
-   Productos envasados.

### Relaciones

-   Una **Categoría** puede contener múltiples **Productos**.
-   Cada **Producto** pertenece a una categoría.

------------------------------------------------------------------------

## 4.2 Producto

Representa el concepto comercial general que ofrece Domina.

Ejemplos:

-   Cappuccino.
-   Latte.
-   Americano.
-   Cold Brew.
-   Agua embotellada.

El producto no representa necesariamente la presentación exacta que se
vende. Para ello se utilizará `VarianteProducto`.

### Tipo de producto

Conceptualmente se distinguirán al menos:

-   **PREPARADO:** requiere consumo de insumos mediante una receta.
-   **REVENTA:** producto adquirido para venderse directamente y que
    también debe afectar inventario.

### Relaciones

-   Pertenece a una **CategoriaProducto**.
-   Tiene una o varias **VariantesProducto**.

------------------------------------------------------------------------

## 4.3 VarianteProducto

Representa la presentación concreta que puede seleccionarse durante una
venta.

Ejemplo:

``` text
Producto: Cappuccino

Variantes:
- Pequeño
- Mediano
- Grande
```

Cada variante podrá tener su propio precio y, cuando corresponda, su
propia receta.

Esto evita crear productos independientes para cada tamaño y permite que
una variante grande consuma cantidades diferentes de insumos que una
variante pequeña.

### Relaciones

-   Pertenece a un **Producto**.
-   Puede aparecer en múltiples **Detalles de venta**.
-   Puede tener una **Receta** cuando sea un producto preparado.

------------------------------------------------------------------------

# 5. Recetas

## 5.1 Receta

Representa la composición necesaria para preparar una variante de
producto.

Ejemplo:

``` text
Cappuccino grande
    ↓
Receta
```

### Relaciones

-   Una **VarianteProducto** preparada puede tener una receta.
-   Una **Receta** contiene uno o más **DetallesReceta**.

------------------------------------------------------------------------

## 5.2 DetalleReceta

Representa cada insumo y cantidad necesaria dentro de una receta.

Ejemplo:

``` text
Receta: Cappuccino grande

Café       20 g
Leche     300 ml
```

### Relaciones

-   Pertenece a una **Receta**.
-   Hace referencia a un **Insumo**.
-   Indica la cantidad necesaria del insumo.

------------------------------------------------------------------------

# 6. Inventario

## 6.1 UnidadMedida

Representa las unidades utilizadas para controlar los insumos.

Ejemplos:

-   kilogramo
-   gramo
-   litro
-   mililitro
-   unidad

### Relaciones

-   Una **UnidadMedida** puede utilizarse en múltiples **Insumos**.
-   Cada **Insumo** tendrá una unidad de control definida.

------------------------------------------------------------------------

## 6.2 Insumo

Representa un elemento cuya existencia debe ser controlada.

Ejemplos:

-   Café en grano.
-   Leche.
-   Cacao.
-   Azúcar.
-   Pan.
-   Vaso.
-   Tapa.

Los insumos podrán participar en recetas y compras.

### Relaciones

-   Utiliza una **UnidadMedida**.
-   Puede aparecer en múltiples **DetallesReceta**.
-   Puede aparecer en múltiples **DetallesCompra**.
-   Puede tener múltiples **MovimientosInventario**.

------------------------------------------------------------------------

## 6.3 MovimientoInventario

Representa una entrada o salida que modifica la existencia de un insumo.

Esta entidad permitirá conservar trazabilidad y posteriormente
implementar una visualización tipo Kardex sin tener que rediseñar el
núcleo del inventario.

### Tipos conceptuales de movimiento

-   Entrada por compra.
-   Salida por venta/receta.
-   Merma.
-   Ajuste de entrada.
-   Ajuste de salida.
-   Otros tipos futuros si fueran necesarios.

### Ejemplo

``` text
Café en grano

+ 5 kg      Compra
- 20 g      Venta
- 40 g      Venta
- 100 g     Merma
+ 50 g      Ajuste
```

### Relaciones

-   Cada movimiento corresponde a un **Insumo**.
-   Puede estar relacionado con la operación que lo originó.
-   Puede registrar al **Usuario** responsable cuando el movimiento sea
    manual.

------------------------------------------------------------------------

# 7. Compras

## 7.1 Proveedor

Representa a una persona o empresa que abastece insumos a Domina.

No se establecerá una relación fija que obligue a comprar determinado
insumo a un único proveedor. El historial de compras permitirá conocer
qué proveedores han suministrado cada insumo.

### Relaciones

-   Un **Proveedor** puede tener múltiples **Compras**.

------------------------------------------------------------------------

## 7.2 Compra

Representa una operación de adquisición de insumos.

### Relaciones

-   Pertenece a un **Proveedor**.
-   Es registrada por un **Usuario**.
-   Contiene uno o más **DetallesCompra**.

En la primera versión una compra confirmada no podrá anularse.

------------------------------------------------------------------------

## 7.3 DetalleCompra

Representa cada insumo adquirido dentro de una compra.

Ejemplo:

``` text
Compra #25

Proveedor: Proveedor X

- Café       5 kg
- Leche     20 L
- Azúcar     4 kg
```

### Relaciones

-   Pertenece a una **Compra**.
-   Hace referencia a un **Insumo**.
-   Registra la cantidad y costo correspondiente.

Al confirmar la compra, sus detalles originarán entradas en
`MovimientoInventario`.

------------------------------------------------------------------------

# 8. Ventas

## 8.1 Venta

Representa una operación comercial realizada en Domina.

### Relaciones

-   Es registrada por un **Usuario**.
-   Puede estar asociada opcionalmente a un **Cliente**.
-   Pertenece a una **SesionCaja**.
-   Contiene uno o más **DetallesVenta**.
-   Tiene uno o más **Pagos**.

### Estados conceptuales

Para la primera versión bastará con manejar un proceso simple:

``` text
EN PROCESO
     ↓
CONFIRMADA
```

Una vez confirmada, la venta:

-   queda registrada definitivamente;
-   registra sus pagos;
-   afecta la caja;
-   descuenta el inventario;
-   permite generar el ticket;
-   no puede anularse.

------------------------------------------------------------------------

## 8.2 DetalleVenta

Representa cada variante de producto incluida en una venta.

Ejemplo:

``` text
Venta

2 × Cappuccino grande
1 × Cheesecake
```

### Relaciones

-   Pertenece a una **Venta**.
-   Hace referencia a una **VarianteProducto**.
-   Registra cantidad, precio aplicado y subtotal de la línea.

El precio aplicado debe conservarse en el detalle para mantener el
historial aunque posteriormente cambie el precio actual de la variante.

------------------------------------------------------------------------

## 8.3 MedioPago

Representa un medio habilitado para cobrar ventas.

Ejemplos posibles:

-   Efectivo.
-   Yape.
-   Plin.
-   Tarjeta.

Los medios exactos utilizados por Domina deben validarse con la empresa.

### Relaciones

-   Un **MedioPago** puede utilizarse en múltiples **Pagos**.

------------------------------------------------------------------------

## 8.4 Pago

Representa un importe pagado mediante un medio específico.

Se mantiene como entidad independiente porque la primera versión
permitirá pagos mixtos.

Ejemplo:

``` text
Venta: S/ 30

Pago 1: Yape      S/ 20
Pago 2: Efectivo  S/ 10
```

### Relaciones

-   Pertenece a una **Venta**.
-   Utiliza un **MedioPago**.

La suma de los pagos correspondientes debe cubrir el importe requerido
por la venta según las reglas que se definan en el modelo lógico.

------------------------------------------------------------------------

# 9. Caja

## 9.1 Caja

Representa la caja física utilizada por el establecimiento.

Aunque la primera versión tendrá una sola caja, mantener esta entidad
permite separar correctamente el concepto de caja física de las sesiones
diarias.

### Relaciones

-   Una **Caja** puede tener múltiples **SesionesCaja** a lo largo del
    tiempo.

------------------------------------------------------------------------

## 9.2 SesionCaja

Representa una apertura y cierre de caja.

Ejemplo:

``` text
Caja principal
    ↓
Sesión 28/09/2026

Monto inicial
Operaciones
Monto esperado
Monto contado
Diferencia
Cierre
```

### Relaciones

-   Pertenece a una **Caja**.
-   Tiene un **Usuario** responsable.
-   Puede contener múltiples **Ventas**.
-   Puede contener múltiples **MovimientosCaja**.

Solo debe existir la sesión abierta permitida por las reglas de
operación de la caja.

------------------------------------------------------------------------

## 9.3 MovimientoCaja

Representa movimientos de dinero adicionales que deban registrarse
dentro de una sesión de caja.

Ejemplos futuros:

-   Ingreso manual.
-   Egreso manual.

Los pagos de ventas mantienen su propia entidad `Pago`; no es necesario
duplicar cada pago como un movimiento manual de caja. El saldo de la
sesión podrá calcularse considerando pagos y movimientos adicionales.

### Relaciones

-   Pertenece a una **SesionCaja**.
-   Puede registrar el **Usuario** responsable.

------------------------------------------------------------------------

# 10. Producto preparado y producto de reventa

Existe una diferencia importante entre ambos tipos de producto.

## Producto preparado

Ejemplo:

``` text
Cappuccino grande
        ↓
      Receta
        ↓
20 g café + 300 ml leche
        ↓
Movimiento de inventario
```

Al confirmar la venta se valida que existan los insumos necesarios y
posteriormente se registran las salidas correspondientes.

## Producto de reventa

Ejemplo:

``` text
Botella de agua 600 ml
        ↓
Se vende directamente
        ↓
Debe disminuir una existencia controlada
```

Para no forzar una receta artificial, el modelo conceptual reconoce que
los productos de reventa requieren control directo de existencia.

**Decisión para la siguiente etapa:** durante el modelo lógico se deberá
definir la forma más simple de relacionar una variante de reventa con la
existencia controlada. Una alternativa es relacionarla con un
insumo/unidad inventariable equivalente. No se fija todavía la
implementación física para evitar introducir una estructura innecesaria
antes de revisar el modelo.

------------------------------------------------------------------------

# 11. Validación de stock antes de una venta

Antes de confirmar una venta, el sistema deberá determinar el consumo
total requerido.

Ejemplo:

``` text
Venta:

2 × Cappuccino grande

Cada uno requiere:
20 g café
300 ml leche

Total requerido:
40 g café
600 ml leche
```

Si existe:

``` text
Café:   500 g  ✓
Leche:  450 ml ✗
```

la venta no podrá confirmarse.

### Regla conceptual

> Una venta no puede confirmarse cuando las existencias disponibles sean
> insuficientes para satisfacer el consumo requerido por cualquiera de
> sus productos.

La validación deberá considerar la cantidad total requerida por toda la
venta y no validar cada línea de forma aislada.

------------------------------------------------------------------------

# 12. Kardex como ampliación futura

No se creará una entidad independiente llamada `Kardex`.

El historial se obtendrá a partir de:

``` text
Insumo
   ↓
MovimientoInventario
```

Por tanto, aunque la primera versión solo muestre el stock actual,
posteriormente podrá añadirse una pantalla:

``` text
KARDEX – Café en grano

Fecha       Tipo              Entrada    Salida
------------------------------------------------
01/10       Compra            5 kg
01/10       Venta                        20 g
01/10       Venta                        40 g
01/10       Merma                        100 g
```

sin modificar el núcleo del modelo.

------------------------------------------------------------------------

# 13. Ticket de venta

La primera versión utilizará un ticket interno y no facturación
electrónica SUNAT.

El ticket se genera a partir de la información ya existente en:

-   Venta.
-   DetalleVenta.
-   Pago.
-   Cliente, cuando exista.
-   Usuario.
-   SesionCaja.

Por esta razón, inicialmente no es obligatorio introducir una entidad
adicional `Comprobante`.

Si posteriormente se implementan boletas, facturas electrónicas, series,
correlativos o integración SUNAT, el modelo deberá ampliarse con un
módulo de comprobantes.

------------------------------------------------------------------------

# 14. Relaciones y cardinalidades conceptuales

## Seguridad

``` text
Rol 1 ---------------- 0..N Usuario
Usuario N ------------ 1 Rol
```

## Clientes y ventas

``` text
Cliente 1 ------------ 0..N Venta
Venta 0..N ----------- 0..1 Cliente
```

Una venta puede realizarse sin cliente identificado.

## Catálogo

``` text
CategoriaProducto 1 -- 0..N Producto
Producto N ----------- 1 CategoriaProducto

Producto 1 ----------- 1..N VarianteProducto
VarianteProducto N --- 1 Producto
```

## Recetas

``` text
VarianteProducto 1 --- 0..1 Receta
Receta 1 ------------- 1..N DetalleReceta
DetalleReceta N ------ 1 Insumo
Insumo 1 ------------- 0..N DetalleReceta
```

## Ventas

``` text
Usuario 1 ------------ 0..N Venta
SesionCaja 1 --------- 0..N Venta

Venta 1 -------------- 1..N DetalleVenta
DetalleVenta N ------- 1 VarianteProducto

Venta 1 -------------- 1..N Pago
Pago N --------------- 1 MedioPago
MedioPago 1 ---------- 0..N Pago
```

## Compras

``` text
Proveedor 1 ---------- 0..N Compra
Usuario 1 ------------ 0..N Compra

Compra 1 ------------- 1..N DetalleCompra
DetalleCompra N ------ 1 Insumo
Insumo 1 ------------- 0..N DetalleCompra
```

## Inventario

``` text
UnidadMedida 1 ------- 0..N Insumo
Insumo N ------------- 1 UnidadMedida

Insumo 1 ------------- 0..N MovimientoInventario
Usuario 1 ------------ 0..N MovimientoInventario
```

## Caja

``` text
Caja 1 ---------------- 0..N SesionCaja
Usuario 1 ------------- 0..N SesionCaja

SesionCaja 1 ---------- 0..N Venta
SesionCaja 1 ---------- 0..N MovimientoCaja
Usuario 1 ------------- 0..N MovimientoCaja
```

------------------------------------------------------------------------

# 15. DER conceptual en Mermaid

``` mermaid
erDiagram

    ROL ||--o{ USUARIO : asigna

    CLIENTE o|--o{ VENTA : realiza

    CATEGORIA_PRODUCTO ||--o{ PRODUCTO : clasifica
    PRODUCTO ||--|{ VARIANTE_PRODUCTO : posee

    VARIANTE_PRODUCTO ||--o| RECETA : puede_tener
    RECETA ||--|{ DETALLE_RECETA : contiene
    INSUMO ||--o{ DETALLE_RECETA : participa

    UNIDAD_MEDIDA ||--o{ INSUMO : mide

    PROVEEDOR ||--o{ COMPRA : abastece
    USUARIO ||--o{ COMPRA : registra
    COMPRA ||--|{ DETALLE_COMPRA : contiene
    INSUMO ||--o{ DETALLE_COMPRA : comprado

    USUARIO ||--o{ VENTA : registra
    CAJA ||--o{ SESION_CAJA : posee
    USUARIO ||--o{ SESION_CAJA : responsable
    SESION_CAJA ||--o{ VENTA : agrupa

    VENTA ||--|{ DETALLE_VENTA : contiene
    VARIANTE_PRODUCTO ||--o{ DETALLE_VENTA : vendido_como

    VENTA ||--|{ PAGO : recibe
    MEDIO_PAGO ||--o{ PAGO : utiliza

    INSUMO ||--o{ MOVIMIENTO_INVENTARIO : genera
    USUARIO ||--o{ MOVIMIENTO_INVENTARIO : registra

    SESION_CAJA ||--o{ MOVIMIENTO_CAJA : contiene
    USUARIO ||--o{ MOVIMIENTO_CAJA : registra
```

------------------------------------------------------------------------

# 16. Flujo conceptual de una venta

``` text
Usuario/Cajero
      ↓
SesionCaja abierta
      ↓
Nueva Venta
      ↓
Seleccionar VarianteProducto
      ↓
Agregar DetalleVenta
      ↓
Calcular total
      ↓
Cliente opcional
      ↓
Registrar uno o varios Pagos
      ↓
Validar stock requerido
      ↓
¿Stock suficiente?
   ┌───────┴───────┐
   NO              SÍ
   ↓                ↓
Bloquear        Confirmar venta
                    ↓
              Registrar pagos
                    ↓
              Descontar insumos
                    ↓
         MovimientoInventario
                    ↓
               Generar ticket
```

------------------------------------------------------------------------

# 17. Flujo conceptual de una compra

``` text
Usuario/Compras
      ↓
Seleccionar Proveedor
      ↓
Nueva Compra
      ↓
Agregar Insumos
      ↓
DetalleCompra
      ↓
Cantidades + costos
      ↓
Confirmar compra
      ↓
Registrar entradas
      ↓
MovimientoInventario
      ↓
Actualizar existencias
```

------------------------------------------------------------------------

# 18. Reglas estructurales derivadas

1.  Un usuario pertenece a un único rol.
2.  Una venta puede existir sin cliente identificado.
3.  Un producto debe pertenecer a una categoría.
4.  Un producto debe tener al menos una variante vendible.
5.  Una variante preparada puede tener una receta.
6.  Una receta debe contener al menos un insumo.
7.  Una venta debe contener al menos un detalle.
8.  Una compra debe contener al menos un detalle.
9.  Una venta puede tener múltiples pagos.
10. Cada pago utiliza un medio de pago.
11. Toda venta confirmada pertenece a una sesión de caja.
12. Una venta confirmada no puede anularse en la primera versión.
13. Una compra confirmada no puede anularse en la primera versión.
14. Una venta no puede confirmarse con stock insuficiente.
15. Confirmar una venta genera las salidas de inventario
    correspondientes.
16. Confirmar una compra genera las entradas de inventario
    correspondientes.
17. Las mermas y ajustes deben conservarse como movimientos de
    inventario.
18. Los movimientos de inventario deben conservar trazabilidad
    suficiente para permitir un futuro Kardex.
19. Los precios utilizados en ventas deben conservarse en el detalle de
    la operación para que cambios futuros de precio no alteren el
    historial.
20. La primera versión manejará una sola caja física, aunque el modelo
    conserva la entidad `Caja`.

------------------------------------------------------------------------

# 19. Aspectos que se resolverán en el modelo lógico

El modelo conceptual ya define la estructura principal, pero los
siguientes detalles deben resolverse en la siguiente etapa:

-   Forma física de representar persona natural y empresa dentro de
    `Cliente`.
-   Tipos y restricciones de documento.
-   Relación definitiva entre productos de reventa e inventario.
-   Forma de mantener o calcular el stock actual.
-   Conversión entre unidades de compra y unidades de consumo, si fuera
    necesaria.
-   Restricciones de unicidad.
-   Estados concretos de las entidades.
-   Forma de representar referencias entre `MovimientoInventario` y la
    operación que lo originó.
-   Tratamiento del efectivo recibido y vuelto cuando el medio de pago
    sea efectivo.
-   Campos concretos del ticket.
-   Restricciones para garantizar que la suma de pagos corresponda a la
    venta.
-   Definición exacta de stock mínimo.

------------------------------------------------------------------------

# 20. Entidades resultantes

El modelo conceptual queda compuesto inicialmente por las siguientes
entidades:

### Seguridad

1.  Rol
2.  Usuario

### Clientes

3.  Cliente

### Catálogo

4.  CategoriaProducto
5.  Producto
6.  VarianteProducto

### Recetas

7.  Receta
8.  DetalleReceta

### Inventario

9.  UnidadMedida
10. Insumo
11. MovimientoInventario

### Compras

12. Proveedor
13. Compra
14. DetalleCompra

### Ventas

15. Venta
16. DetalleVenta
17. MedioPago
18. Pago

### Caja

19. Caja
20. SesionCaja
21. MovimientoCaja

**Total inicial: 21 entidades conceptuales.**

Este número no representa todavía 21 tablas definitivas. Durante el
modelo lógico algunas estructuras podrán simplificarse o ajustarse si se
identifica una solución más adecuada.

------------------------------------------------------------------------

# 21. Próximo paso

Una vez revisado y aprobado este modelo conceptual, el siguiente paso
será elaborar el **modelo lógico de la base de datos**.

En esa etapa se definirá:

-   Identificador de cada entidad.
-   Atributos.
-   Claves primarias.
-   Claves foráneas.
-   Campos obligatorios y opcionales.
-   Restricciones `UNIQUE`.
-   Estados.
-   Cardinalidades implementadas mediante claves.
-   Resolución de productos de reventa.
-   Estrategia de stock.
-   Normalización hasta una estructura adecuada para el proyecto.

Después de validar el modelo lógico se podrá construir el modelo físico
con tipos de datos concretos y finalmente generar el SQL de la base de
datos.
