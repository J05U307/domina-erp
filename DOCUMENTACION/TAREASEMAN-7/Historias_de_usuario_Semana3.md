# Historias de usuario — Semana 3

**Total: 15 historias de usuario.**

Fuente: archivo Excel `Historias de usuario Semana3.xlsx`.

## Historia de usuario 1: Registro de pedidos y ventas

- **Responsable:** CIPRIANO GÓMEZ ALISON
- **Modificación o extensión:** —
- **Usuario:** Personal de atención
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 10
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará una funcionalidad que permita registrar los pedidos de los clientes, seleccionando los productos, cantidades y precios correspondientes, con la finalidad de registrar correctamente las ventas realizadas en Domina.

### Observaciones

El proceso de registro de ventas forma parte de los procesos principales propuestos para el ERP.

## Historia de usuario 2: Cálculo del total de la venta

- **Responsable:** CIPRIANO GÓMEZ ALISON
- **Modificación o extensión:** —
- **Usuario:** Personal de atención
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 9
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará el cálculo automático del importe total de un pedido considerando los productos y cantidades registrados, para facilitar el proceso de cobro y reducir errores de cálculo.

### Observaciones

El total calculado forma parte del registro de una venta.

## Historia de usuario 3: Registro de pagos de las ventas

- **Responsable:** CIPRIANO GÓMEZ ALISON
- **Modificación o extensión:** —
- **Usuario:** Cajero / Personal de atención
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 10
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará una funcionalidad que permita registrar el pago asociado a cada venta, indicando el importe y medio de pago correspondiente, para mantener el control de los cobros realizados.

### Observaciones

Los medios de pago utilizados actualmente por la empresa deben validarse con Domina.

## Historia de usuario 4: Generación de comprobantes de venta

- **Responsable:** CIPRIANO GÓMEZ ALISON
- **Modificación o extensión:** —
- **Usuario:** Sistema
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 10
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Medio - 4

### Descripción

Se implementará una funcionalidad que permita generar el comprobante correspondiente a una venta registrada, utilizando los datos de la operación y del cliente cuando corresponda.

### Observaciones

El tipo y procedimiento específico de comprobante deberá validarse de acuerdo con la operación real de la empresa y los requisitos tributarios aplicables en Perú.

## Historia de usuario 5: Registro de compras de insumos

- **Responsable:** CUSQUISIBAN ALCANTARA JOSUE
- **Modificación o extensión:** —
- **Usuario:** Encargado de compras
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 9
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará una funcionalidad que permita registrar las compras realizadas a los proveedores, incluyendo los insumos adquiridos, cantidades, costos y documento de compra, para mantener un control del abastecimiento.

### Observaciones

El procedimiento real de compras y recepción debe ser validado con la empresa.

## Historia de usuario 6: Actualización de inventario por recepción de compras

- **Responsable:** CUSQUISIBAN ALCANTARA JOSUE
- **Modificación o extensión:** —
- **Usuario:** Encargado de almacén
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 10
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Medio - 4

### Descripción

Se implementará una funcionalidad que permita actualizar automáticamente las existencias cuando se registre la recepción de insumos adquiridos, para mantener actualizado el inventario.

### Observaciones

El ERP propuesto contempla la integración entre compras e inventario.

## Historia de usuario 7: Consulta de existencias de inventario

- **Responsable:** CUSQUISIBAN ALCANTARA JOSUE
- **Modificación o extensión:** —
- **Usuario:** Encargado de almacén
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 9
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará una funcionalidad que permita consultar las cantidades disponibles de los insumos registrados, para facilitar el control de las existencias del negocio.

### Observaciones

El método actual de control y frecuencia de conteo deben validarse con la empresa.

## Historia de usuario 8: Registro de mermas y ajustes de inventario

- **Responsable:** CUSQUISIBAN ALCANTARA JOSUE
- **Modificación o extensión:** —
- **Usuario:** Encargado de almacén
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 9
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Medio - 4

### Descripción

Se implementará una funcionalidad que permita registrar mermas o ajustes de inventario indicando el insumo, cantidad y motivo, para mantener actualizadas las existencias y conservar la trazabilidad de los movimientos.

### Observaciones

El manejo real de mermas, productos vencidos y desperdicios debe ser validado con Domina.

## Historia de usuario 9: Registro de productos y precios

- **Responsable:** IBAÑEZ ARAUJO LUIS PIERO
- **Modificación o extensión:** —
- **Usuario:** Administrador
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 9
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará una funcionalidad que permita registrar y actualizar los productos ofrecidos por Domina, junto con sus precios y demás información necesaria para realizar las ventas.

### Observaciones

La oferta comercial publicada puede servir como referencia inicial, pero el catálogo definitivo debe validarse con la empresa.

## Historia de usuario 10: Gestión de recetas y consumo de insumos

- **Responsable:** IBAÑEZ ARAUJO LUIS PIERO
- **Modificación o extensión:** —
- **Usuario:** Administrador
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 10
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Medio - 5

### Descripción

Se implementará una funcionalidad que permita registrar la composición de las preparaciones mediante recetas e insumos asociados, para relacionar los productos vendidos con el consumo de inventario.

### Observaciones

La existencia de recetas estandarizadas y la forma real de descontar los insumos deben ser validadas con la empresa.

## Historia de usuario 11: Gestión de proveedores

- **Responsable:** IBAÑEZ ARAUJO LUIS PIERO
- **Modificación o extensión:** —
- **Usuario:** Administrador
- **Iteración asignada:** —
- **Prioridad en negocio:** Media - 7
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará una funcionalidad que permita registrar y actualizar la información de los proveedores, así como consultar las compras asociadas a cada uno, para mantener organizada la información de abastecimiento.

### Observaciones

Los proveedores reales utilizados por Domina deben obtenerse mediante información proporcionada por la empresa.

## Historia de usuario 12: Gestión de clientes

- **Responsable:** IBAÑEZ ARAUJO LUIS PIERO
- **Modificación o extensión:** —
- **Usuario:** Personal de atención
- **Iteración asignada:** —
- **Prioridad en negocio:** Media - 7
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará una funcionalidad que permita registrar y actualizar los datos de los clientes cuando sea necesario, para asociar dicha información con las operaciones correspondientes.

### Observaciones

No se debe asumir que Domina mantiene actualmente una base de datos de clientes; esto debe validarse con la empresa.

## Historia de usuario 13: Apertura y cierre de caja

- **Responsable:** ALVA ALVAREZ CAMILA LUCIANA
- **Modificación o extensión:** —
- **Usuario:** Cajero
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 9
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Medio - 4

### Descripción

Se implementará una funcionalidad que permita registrar el monto inicial de caja, los movimientos realizados durante la jornada y el conteo final, para facilitar el control de caja.

### Observaciones

El procedimiento actual de apertura, arqueo y cierre debe validarse mediante entrevista con la empresa.

## Historia de usuario 14: Reporte de ventas

- **Responsable:** ALVA ALVAREZ CAMILA LUCIANA
- **Modificación o extensión:** —
- **Usuario:** Administrador
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 9
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Bajo - 2

### Descripción

Se implementará una funcionalidad que permita generar reportes de ventas utilizando filtros como periodo y productos, para facilitar el análisis de las operaciones comerciales.

### Observaciones

El sistema propuesto contempla reportes operativos y administrativos.

## Historia de usuario 15: Reporte consolidado de operaciones

- **Responsable:** ALVA ALVAREZ CAMILA LUCIANA
- **Modificación o extensión:** —
- **Usuario:** Administrador
- **Iteración asignada:** —
- **Prioridad en negocio:** Alta - 10
- **Puntos estimados:** —
- **Puntos reales:** —
- **Riesgo en desarrollo:** Medio - 4

### Descripción

Se implementará una funcionalidad que permita consultar información consolidada de ventas, compras, inventario, caja y consumo de insumos, para apoyar el control operativo y la toma de decisiones.

### Observaciones

Los reportes específicos que utiliza actualmente la empresa deben validarse con Domina.
