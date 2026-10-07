# Especificación de Casos de Uso

## ERP -- Domina Café de Especialidad

**Proyecto:** ERP básico para Domina -- Café de Especialidad (MAGNO CAFE
S.A.C.)\
**Versión:** Primera versión funcional\
**Propósito:** Documentar los casos de uso definidos para el alcance
inicial del sistema y extraer las principales reglas de negocio y
entidades candidatas para el posterior diseño de la base de datos.

------------------------------------------------------------------------

# 1. Actores

## A01 -- Administrador

Administra la información principal del sistema. Gestiona usuarios,
productos, insumos, recetas, proveedores y clientes. También consulta
ventas, inventario y reportes.

## A02 -- Personal de atención / Cajero

Registra ventas y pagos, consulta ventas, gestiona clientes cuando sea
necesario y realiza la apertura y cierre de caja.

## A03 -- Encargado de compras

Registra las compras de insumos realizadas a proveedores y participa en
la gestión básica de proveedores.

## A04 -- Encargado de almacén

Consulta las existencias y registra mermas y ajustes de inventario.

> Una misma persona puede desempeñar más de uno de estos roles.

------------------------------------------------------------------------

# 2. Casos de uso

## CU-01 -- Iniciar sesión

**Actor principal:** Todos los usuarios del sistema.

**Objetivo:** Permitir que un usuario autorizado acceda al ERP mediante
sus credenciales.

**Precondiciones:** - El usuario debe estar registrado. - El usuario
debe encontrarse activo.

**Postcondiciones:** - El usuario accede al sistema con las funciones
correspondientes a su rol.

**Flujo principal:** 1. El usuario abre el sistema. 2. El sistema
muestra la pantalla de inicio de sesión. 3. El usuario ingresa sus
credenciales. 4. El sistema valida las credenciales. 5. El sistema
identifica el rol del usuario. 6. El sistema permite el acceso. 7. El
sistema muestra las opciones correspondientes al usuario.

**Flujos alternativos / excepciones:** - Si las credenciales son
incorrectas, el sistema informa que no se pudo iniciar sesión. - Si el
usuario se encuentra inactivo, el sistema rechaza el acceso.

**Reglas relacionadas:** RN-01, RN-02.

------------------------------------------------------------------------

## CU-02 -- Gestionar usuarios

**Actor principal:** Administrador.

**Objetivo:** Mantener las cuentas de los usuarios que utilizarán el
ERP.

**Precondiciones:** - El administrador debe haber iniciado sesión.

**Postcondiciones:** - La información del usuario queda registrada o
actualizada.

**Flujo principal:** 1. El administrador accede a la gestión de
usuarios. 2. El sistema muestra los usuarios registrados. 3. El
administrador selecciona registrar o modificar un usuario. 4. Ingresa o
actualiza los datos requeridos. 5. Asigna el rol correspondiente. 6. El
sistema valida la información. 7. El administrador confirma la
operación. 8. El sistema guarda los cambios.

**Flujos alternativos / excepciones:** - El administrador puede activar
o desactivar un usuario. - Si faltan datos obligatorios, el sistema
solicita completarlos. - Si el identificador de acceso ya pertenece a
otro usuario, el sistema rechaza el registro.

**Reglas relacionadas:** RN-03, RN-04.

------------------------------------------------------------------------

## CU-03 -- Gestionar productos

**Actor principal:** Administrador.

**Objetivo:** Registrar y mantener los productos que Domina ofrece para
la venta.

**Precondiciones:** - El administrador debe haber iniciado sesión.

**Postcondiciones:** - El producto queda registrado o actualizado y
disponible para las operaciones correspondientes.

**Flujo principal:** 1. El administrador accede al módulo de productos.
2. El sistema muestra los productos registrados. 3. El administrador
selecciona registrar o modificar un producto. 4. Ingresa nombre, precio
y demás información básica. 5. El sistema valida la información. 6. El
administrador confirma. 7. El sistema guarda el producto.

**Flujos alternativos / excepciones:** - El administrador puede
desactivar un producto que ya no se ofrece. - Si el precio o los datos
obligatorios no son válidos, el sistema rechaza la operación.

**Reglas relacionadas:** RN-05, RN-06.

------------------------------------------------------------------------

## CU-04 -- Gestionar insumos

**Actor principal:** Administrador.

**Objetivo:** Registrar y mantener los insumos utilizados en las
preparaciones y operaciones de la cafetería.

**Precondiciones:** - El administrador debe haber iniciado sesión.

**Postcondiciones:** - El insumo queda disponible para recetas, compras
e inventario.

**Flujo principal:** 1. El administrador accede a la gestión de insumos.
2. El sistema muestra los insumos existentes. 3. El administrador
selecciona registrar o modificar un insumo. 4. Ingresa los datos básicos
y su unidad de medida. 5. El sistema valida la información. 6. El
administrador confirma. 7. El sistema guarda los cambios.

**Flujos alternativos / excepciones:** - El administrador puede
desactivar un insumo que ya no se utiliza. - Si faltan datos
obligatorios, el sistema no permite guardar.

**Reglas relacionadas:** RN-07, RN-08.

------------------------------------------------------------------------

## CU-05 -- Gestionar recetas

**Actor principal:** Administrador.

**Objetivo:** Definir los insumos y cantidades requeridas para preparar
un producto.

**Precondiciones:** - El administrador debe haber iniciado sesión. - El
producto debe existir. - Los insumos deben estar registrados.

**Postcondiciones:** - La receta queda asociada al producto.

**Flujo principal:** 1. El administrador selecciona un producto. 2.
Accede a la configuración de su receta. 3. Agrega los insumos
requeridos. 4. Indica la cantidad de cada insumo. 5. El sistema valida
la información. 6. El administrador confirma la receta. 7. El sistema
guarda la composición del producto.

**Flujos alternativos / excepciones:** - El administrador puede
modificar los componentes de una receta existente. - Si una cantidad es
inválida, el sistema no permite guardar la receta.

**Reglas relacionadas:** RN-09, RN-10.

------------------------------------------------------------------------

## CU-06 -- Registrar venta

**Actor principal:** Personal de atención / Cajero.

**Objetivo:** Registrar la venta de uno o más productos al cliente.

**Precondiciones:** - El usuario debe haber iniciado sesión. - Debe
existir una sesión de caja abierta. - Los productos deben encontrarse
activos.

**Postcondiciones:** - La venta queda registrada. - El pago queda
asociado a la venta. - Los insumos correspondientes se descuentan del
inventario según las recetas aplicables. - La operación queda
relacionada con la caja abierta.

**Flujo principal:** 1. El cajero inicia una nueva venta. 2. El sistema
muestra los productos disponibles. 3. El cajero selecciona uno o más
productos. 4. Indica las cantidades. 5. El sistema calcula
automáticamente el total. 6. El cajero puede asociar un cliente
registrado de forma opcional. 7. El cajero procede al registro del pago.
8. El sistema valida la operación. 9. El cajero confirma la venta. 10.
El sistema registra la venta y su detalle. 11. El sistema registra el
pago. 12. El sistema descuenta los insumos correspondientes según las
recetas. 13. El sistema relaciona la operación con la sesión de caja.

**Flujos alternativos / excepciones:** - El cajero puede cambiar
cantidades o retirar un producto antes de confirmar. - La venta puede
realizarse sin asociar un cliente. - El cajero puede cancelar la
operación antes de confirmarla. - Si no existe una caja abierta, el
sistema no permite confirmar la venta. - Si la información del pago es
inválida, la venta no se confirma.

**Reglas relacionadas:** RN-11, RN-12, RN-13, RN-14, RN-15.

------------------------------------------------------------------------

## CU-07 -- Registrar pago

**Actor principal:** Personal de atención / Cajero.

**Objetivo:** Registrar el pago correspondiente a una venta.

**Precondiciones:** - Debe existir una venta en proceso. - Debe existir
una sesión de caja abierta.

**Postcondiciones:** - El pago queda asociado a la venta.

**Flujo principal:** 1. El sistema muestra el total de la venta. 2. El
cajero selecciona el medio de pago. 3. Registra la información
requerida. 4. El sistema valida el importe. 5. El cajero confirma. 6. El
sistema registra el pago.

**Flujos alternativos / excepciones:** - Si el importe registrado no es
válido, el sistema solicita corregirlo. - Los medios de pago exactos
utilizados por Domina quedan pendientes de validación con la empresa.

**Reglas relacionadas:** RN-16, RN-17.

------------------------------------------------------------------------

## CU-08 -- Consultar ventas

**Actores:** Administrador; Personal de atención / Cajero.

**Objetivo:** Consultar las ventas registradas en el sistema.

**Precondiciones:** - El usuario debe haber iniciado sesión.

**Postcondiciones:** - No modifica información del sistema.

**Flujo principal:** 1. El usuario accede a la consulta de ventas. 2. El
sistema muestra las ventas registradas. 3. El usuario aplica filtros
básicos, como fecha, si lo requiere. 4. Selecciona una venta. 5. El
sistema muestra su detalle, productos, total, pago y cliente asociado
cuando exista.

**Flujos alternativos / excepciones:** - Si no existen resultados para
los filtros indicados, el sistema informa que no se encontraron ventas.

**Reglas relacionadas:** RN-18.

------------------------------------------------------------------------

## CU-09 -- Abrir caja

**Actor principal:** Personal de atención / Cajero.

**Objetivo:** Iniciar una sesión de caja para registrar las operaciones
de la jornada.

**Precondiciones:** - El cajero debe haber iniciado sesión. - No debe
existir otra sesión de caja abierta para el mismo contexto de operación.

**Postcondiciones:** - Se crea una sesión de caja abierta con su monto
inicial.

**Flujo principal:** 1. El cajero accede a la opción de apertura de
caja. 2. El sistema solicita el monto inicial. 3. El cajero ingresa el
monto. 4. El sistema valida la información. 5. El cajero confirma. 6. El
sistema registra la apertura.

**Flujos alternativos / excepciones:** - Si ya existe una sesión abierta
que impide una nueva apertura, el sistema rechaza la operación. - Si el
monto ingresado es inválido, el sistema solicita corregirlo.

**Reglas relacionadas:** RN-19, RN-20.

------------------------------------------------------------------------

## CU-10 -- Cerrar caja

**Actor principal:** Personal de atención / Cajero.

**Objetivo:** Finalizar una sesión de caja y registrar el conteo final.

**Precondiciones:** - Debe existir una sesión de caja abierta.

**Postcondiciones:** - La sesión queda cerrada. - Queda registrado el
monto final y la diferencia calculada por el sistema.

**Flujo principal:** 1. El cajero accede al cierre de caja. 2. El
sistema muestra un resumen de las operaciones de la sesión. 3. El cajero
registra el monto contado. 4. El sistema calcula el monto esperado. 5.
El sistema calcula la diferencia. 6. El cajero confirma el cierre. 7. El
sistema registra el cierre de caja.

**Flujos alternativos / excepciones:** - Si no existe una sesión
abierta, no se permite realizar el cierre. - Si el monto contado es
inválido, el sistema solicita corregirlo.

**Reglas relacionadas:** RN-21, RN-22.

------------------------------------------------------------------------

## CU-11 -- Gestionar proveedores

**Actores:** Administrador; Encargado de compras.

**Objetivo:** Registrar y mantener los datos básicos de los proveedores.

**Precondiciones:** - El usuario debe haber iniciado sesión.

**Postcondiciones:** - El proveedor queda registrado o actualizado.

**Flujo principal:** 1. El usuario accede a proveedores. 2. El sistema
muestra los proveedores existentes. 3. El usuario selecciona registrar o
modificar. 4. Ingresa los datos requeridos. 5. El sistema valida la
información. 6. El usuario confirma. 7. El sistema guarda los cambios.

**Flujos alternativos / excepciones:** - Se puede desactivar un
proveedor que ya no se utiliza. - Si faltan datos obligatorios, el
sistema no permite guardar.

**Reglas relacionadas:** RN-23.

------------------------------------------------------------------------

## CU-12 -- Registrar compra

**Actor principal:** Encargado de compras.

**Objetivo:** Registrar una compra de insumos realizada a un proveedor y
actualizar las existencias.

**Precondiciones:** - El encargado debe haber iniciado sesión. - El
proveedor debe estar registrado. - Los insumos deben existir.

**Postcondiciones:** - La compra y su detalle quedan registrados. - El
inventario aumenta según las cantidades adquiridas.

**Flujo principal:** 1. El encargado inicia el registro de una compra.
2. Selecciona el proveedor. 3. Agrega los insumos adquiridos. 4.
Registra cantidades y costos. 5. El sistema calcula el total de la
compra. 6. El encargado confirma. 7. El sistema registra la compra. 8.
El sistema registra las entradas correspondientes en inventario. 9. Las
existencias quedan actualizadas.

**Flujos alternativos / excepciones:** - El encargado puede retirar o
modificar un insumo antes de confirmar. - Si la cantidad o costo no son
válidos, el sistema no permite confirmar. - El procedimiento real de
recepción de compras queda pendiente de validación con Domina.

**Reglas relacionadas:** RN-24, RN-25, RN-26.

------------------------------------------------------------------------

## CU-13 -- Consultar inventario

**Actores:** Encargado de almacén; Administrador.

**Objetivo:** Consultar las existencias actuales de los insumos.

**Precondiciones:** - El usuario debe haber iniciado sesión.

**Postcondiciones:** - No modifica las existencias.

**Flujo principal:** 1. El usuario accede al inventario. 2. El sistema
muestra los insumos y sus existencias. 3. El usuario puede buscar o
filtrar los registros. 4. El sistema muestra la información solicitada.

**Flujos alternativos / excepciones:** - El sistema puede identificar
los insumos que se encuentren por debajo del stock mínimo definido.

**Reglas relacionadas:** RN-27.

------------------------------------------------------------------------

## CU-14 -- Registrar merma

**Actor principal:** Encargado de almacén.

**Objetivo:** Registrar la pérdida o desperdicio de un insumo
manteniendo trazabilidad del movimiento.

**Precondiciones:** - El encargado debe haber iniciado sesión. - El
insumo debe existir.

**Postcondiciones:** - La merma queda registrada. - La existencia del
insumo queda actualizada.

**Flujo principal:** 1. El encargado selecciona registrar merma. 2.
Selecciona el insumo. 3. Ingresa la cantidad. 4. Registra el motivo. 5.
El sistema valida la información. 6. El encargado confirma. 7. El
sistema registra el movimiento de salida. 8. El sistema actualiza la
existencia.

**Flujos alternativos / excepciones:** - Si la cantidad es inválida, el
sistema rechaza la operación. - El manejo exacto de mermas utilizado por
Domina queda pendiente de validación.

**Reglas relacionadas:** RN-28, RN-29.

------------------------------------------------------------------------

## CU-15 -- Registrar ajuste de inventario

**Actor principal:** Encargado de almacén.

**Objetivo:** Corregir una diferencia detectada entre la existencia
registrada y la existencia física.

**Precondiciones:** - El encargado debe haber iniciado sesión. - El
insumo debe existir.

**Postcondiciones:** - El ajuste queda registrado. - La existencia queda
corregida.

**Flujo principal:** 1. El encargado selecciona el insumo. 2. Selecciona
la opción de ajuste. 3. Registra la cantidad o diferencia
correspondiente. 4. Indica el motivo. 5. El sistema valida la
información. 6. El encargado confirma. 7. El sistema registra el
movimiento. 8. El sistema actualiza la existencia.

**Flujos alternativos / excepciones:** - El ajuste puede representar un
incremento o una disminución. - Si la información es inválida, el
sistema no permite confirmar.

**Reglas relacionadas:** RN-30, RN-31.

------------------------------------------------------------------------

## CU-16 -- Gestionar clientes

**Actores:** Administrador; Personal de atención / Cajero.

**Objetivo:** Mantener información básica de clientes que puedan ser
identificados en las ventas.

**Precondiciones:** - El usuario debe haber iniciado sesión.

**Postcondiciones:** - El cliente queda registrado o actualizado y puede
asociarse a ventas.

**Flujo principal:** 1. El usuario accede a la gestión de clientes. 2.
El sistema muestra los clientes registrados. 3. El usuario selecciona
registrar o modificar un cliente. 4. Ingresa los datos básicos
requeridos. 5. El sistema valida la información. 6. El usuario confirma.
7. El sistema guarda los datos.

**Flujos alternativos / excepciones:** - El usuario puede buscar y
consultar un cliente existente. - Puede consultarse el historial de
ventas asociadas al cliente. - Una venta puede realizarse sin registrar
o seleccionar un cliente. - Los datos exactos que Domina desea conservar
de sus clientes deben validarse con la empresa.

**Reglas relacionadas:** RN-32, RN-33.

------------------------------------------------------------------------

## CU-17 -- Consultar reporte de ventas

**Actor principal:** Administrador.

**Objetivo:** Obtener información resumida de las ventas realizadas.

**Precondiciones:** - El administrador debe haber iniciado sesión.

**Postcondiciones:** - No modifica información del sistema.

**Flujo principal:** 1. El administrador accede a reportes de ventas. 2.
Selecciona un periodo. 3. El sistema consulta las ventas
correspondientes. 4. El sistema muestra información resumida. 5. El
administrador consulta los resultados.

**Información básica propuesta:** - Total de ventas del periodo. -
Cantidad de ventas. - Productos vendidos. - Productos más vendidos.

**Flujos alternativos / excepciones:** - Si no existen ventas en el
periodo, el sistema informa que no hay información disponible.

**Reglas relacionadas:** RN-34.

------------------------------------------------------------------------

## CU-18 -- Consultar reporte de inventario

**Actor principal:** Administrador.

**Objetivo:** Obtener información resumida sobre existencias y
movimientos de inventario.

**Precondiciones:** - El administrador debe haber iniciado sesión.

**Postcondiciones:** - No modifica información del sistema.

**Flujo principal:** 1. El administrador accede al reporte de
inventario. 2. El sistema consulta las existencias registradas. 3. El
sistema muestra el stock actual. 4. El sistema identifica insumos con
stock bajo cuando corresponda. 5. El administrador puede consultar
movimientos básicos de inventario.

**Flujos alternativos / excepciones:** - Si no existen movimientos para
los filtros utilizados, el sistema informa que no se encontraron
resultados.

**Reglas relacionadas:** RN-35.

------------------------------------------------------------------------

# 3. Reglas de negocio detectadas

## Seguridad y usuarios

**RN-01.** Solo los usuarios registrados y activos pueden acceder al
sistema.\
**RN-02.** Las funciones disponibles para un usuario dependen de su
rol.\
**RN-03.** Todo usuario debe tener al menos un rol definido para operar
en el sistema.\
**RN-04.** Los usuarios que ya participaron en operaciones deben poder
desactivarse sin eliminar su historial.

## Productos, insumos y recetas

**RN-05.** Todo producto destinado a la venta debe tener un precio
válido mayor o igual a cero.\
**RN-06.** Los productos que ya no se comercialicen podrán desactivarse
conservando su historial.\
**RN-07.** Todo insumo debe utilizar una unidad de medida definida.\
**RN-08.** Los insumos utilizados históricamente no deben eliminarse de
forma que se pierda la trazabilidad de operaciones anteriores.\
**RN-09.** Una receta corresponde a un producto y puede contener uno o
más insumos.\
**RN-10.** Cada componente de una receta debe indicar una cantidad
válida del insumo correspondiente.

## Ventas y pagos

**RN-11.** Una venta debe contener al menos un producto.\
**RN-12.** El total de la venta será calculado por el sistema a partir
de sus productos, cantidades y precios.\
**RN-13.** Para confirmar una venta debe existir una sesión de caja
abierta.\
**RN-14.** La asociación de un cliente a una venta es opcional.\
**RN-15.** Al confirmar una venta, el sistema descontará del inventario
los insumos correspondientes a las recetas de los productos vendidos.\
**RN-16.** Todo pago debe estar asociado a una venta.\
**RN-17.** El medio de pago utilizado debe encontrarse habilitado en el
sistema.\
**RN-18.** Las ventas registradas deben conservar su detalle para
permitir consultas posteriores.

## Caja

**RN-19.** Una sesión de caja debe registrar el usuario responsable y el
monto inicial.\
**RN-20.** No se permitirá una nueva apertura cuando exista una sesión
abierta que impida iniciar otra para el mismo contexto de operación.\
**RN-21.** Solo una sesión abierta puede cerrarse.\
**RN-22.** En el cierre, el sistema calculará la diferencia entre el
monto esperado y el monto contado.

## Proveedores y compras

**RN-23.** Las compras deben asociarse a un proveedor registrado.\
**RN-24.** Una compra debe contener al menos un insumo.\
**RN-25.** Las cantidades y costos registrados en una compra deben ser
válidos.\
**RN-26.** Confirmar una compra generará las entradas correspondientes
en el inventario.

## Inventario

**RN-27.** El stock disponible debe obtenerse a partir de las
operaciones que afectan las existencias o mantenerse actualizado de
manera consistente con ellas.\
**RN-28.** Toda merma debe indicar el insumo, la cantidad y el motivo.\
**RN-29.** Registrar una merma genera una salida de inventario.\
**RN-30.** Todo ajuste de inventario debe conservar el motivo que lo
originó.\
**RN-31.** Un ajuste puede incrementar o disminuir la existencia según
la diferencia detectada.

## Clientes

**RN-32.** No será obligatorio registrar un cliente para realizar una
venta.\
**RN-33.** Cuando una venta tenga un cliente identificado, deberá
conservarse la relación entre ambos.

## Reportes

**RN-34.** Los reportes de ventas se generarán a partir de las
operaciones registradas en el sistema.\
**RN-35.** Los reportes de inventario se generarán a partir de las
existencias y movimientos registrados.

------------------------------------------------------------------------

# 4. Entidades candidatas para la base de datos

Estas entidades se identifican a partir de los casos de uso y reglas
anteriores. Todavía no representan el modelo lógico definitivo.

## Seguridad

-   Usuario
-   Rol

## Catálogo y preparación

-   Producto
-   Insumo
-   UnidadMedida
-   Receta
-   RecetaDetalle

## Ventas

-   Venta
-   DetalleVenta
-   Pago
-   MedioPago

## Clientes

-   Cliente

## Compras

-   Proveedor
-   Compra
-   DetalleCompra

## Inventario

-   MovimientoInventario

## Caja

-   SesionCaja
-   MovimientoCaja

------------------------------------------------------------------------

# 5. Relaciones conceptuales preliminares

Sin definir todavía claves, tipos de datos o tablas definitivas, los
casos de uso permiten anticipar relaciones como:

``` text
Rol 1 -------- N Usuario

Cliente 1 ---- N Venta
                 (cliente opcional en la venta)

Usuario 1 ---- N Venta

Venta 1 ------ N DetalleVenta
Producto 1 --- N DetalleVenta

Producto 1 --- 0..1 Receta
Receta 1 ----- N RecetaDetalle
Insumo 1 ----- N RecetaDetalle

Venta 1 ------ N Pago
MedioPago 1 -- N Pago

Proveedor 1 -- N Compra
Compra 1 ----- N DetalleCompra
Insumo 1 ----- N DetalleCompra

Insumo 1 ----- N MovimientoInventario

Usuario 1 ---- N SesionCaja
SesionCaja 1 - N MovimientoCaja
```

> Estas relaciones deberán revisarse durante el modelado conceptual. Su
> inclusión aquí sirve únicamente como punto de partida derivado de los
> procesos definidos.

------------------------------------------------------------------------

# 6. Información pendiente de validar con Domina

Los siguientes aspectos no deben asumirse como definitivos porque
requieren información directa de la empresa:

1.  Medios de pago utilizados actualmente.
2.  Procedimiento real de apertura, arqueo y cierre de caja.
3.  Existencia y forma actual de las recetas estandarizadas.
4.  Forma exacta en que se controlan las existencias.
5.  Procedimiento real de recepción de compras.
6.  Manejo de mermas, desperdicios y productos vencidos.
7.  Datos que se desean almacenar de los clientes.
8.  Datos exactos que se desean almacenar de los proveedores.
9.  Reportes utilizados actualmente por la administración.
10. Política real ante falta de stock de un insumo.
11. Uso de comprobantes y procedimiento tributario real.

------------------------------------------------------------------------

# 7. Límites mantenidos para la primera versión

El sistema se mantendrá deliberadamente básico. Quedan fuera de esta
versión:

-   Integración con delivery.
-   Fidelización y puntos.
-   Reservas.
-   Múltiples sucursales.
-   Contabilidad completa.
-   Recursos humanos y planillas.
-   Facturación electrónica real integrada con SUNAT.
-   Integraciones bancarias.
-   Flujos complejos de aprobación de compras.
-   Múltiples almacenes.
-   Gestión avanzada de lotes y vencimientos.
-   CRM avanzado.
-   Pronósticos de demanda.
-   Costeo contable avanzado.

------------------------------------------------------------------------

# 8. Próximo paso del diseño

Con los casos de uso, reglas de negocio y entidades candidatas
documentados, el siguiente paso será construir el **modelo conceptual de
datos**.

En esa etapa se deberá:

1.  Revisar las entidades candidatas.
2.  Definir cuáles son realmente necesarias.
3.  Establecer relaciones y cardinalidades.
4.  Resolver conceptos que puedan estar duplicados.
5.  Elaborar el diagrama entidad-relación conceptual.
6.  Posteriormente transformar ese modelo en el modelo lógico de la base
    de datos.

No se deben definir todavía tipos SQL o sentencias `CREATE TABLE` hasta
revisar el modelo conceptual.
