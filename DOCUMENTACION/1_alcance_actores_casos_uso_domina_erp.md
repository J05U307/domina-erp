# Definición inicial del ERP -- Domina Café de Especialidad

## 1. Alcance de la primera versión

El sistema será un **ERP básico pero funcional** para Domina -- Café de
Especialidad. Su objetivo será integrar las operaciones esenciales del
negocio sin incorporar procesos avanzados que aumenten innecesariamente
la complejidad del proyecto.

La primera versión comprenderá los siguientes módulos:

1.  **Ventas**
2.  **Productos y recetas**
3.  **Inventario**
4.  **Compras**
5.  **Proveedores**
6.  **Caja**
7.  **Clientes**
8.  **Administración y usuarios**
9.  **Reportes básicos**

### Funcionalidades fuera del alcance

En esta primera versión no se implementarán:

-   Integración con Rappi u otras plataformas de delivery.
-   Fidelización, puntos o promociones personalizadas.
-   Reservas.
-   Múltiples sucursales.
-   Contabilidad completa.
-   Recursos humanos y planillas.
-   Facturación electrónica real integrada con SUNAT.
-   Integraciones bancarias.
-   Órdenes de compra y flujos de aprobación complejos.
-   Múltiples almacenes.
-   Gestión avanzada de lotes y vencimientos.
-   Pronósticos de demanda.
-   CRM avanzado.
-   Costeo contable avanzado.
-   API REST, interfaz web o aplicación móvil.

### Plataforma tecnológica

La primera versión se desarrollará como una **aplicación de escritorio**
con las siguientes características:

-   Interfaz gráfica en **Java Swing**.
-   Lógica de negocio con **Spring** (sin servidor web) organizada en
    capas: Controller, Service y Repository.
-   Persistencia con **Spring Data JPA e Hibernate**.
-   Base de datos **H2** en modo archivo durante el desarrollo inicial y
    **PostgreSQL** como base de datos final.
-   No se expone una API HTTP; la interfaz se comunica directamente con
    los controladores de la aplicación.

Consideraciones:

-   Mientras se utilice H2 en modo archivo, la aplicación funcionará en
    **un solo equipo** a la vez. El uso desde varios equipos o cajas
    simultáneas requiere PostgreSQL.
-   Los actores y casos de uso definidos en este documento no dependen
    de la tecnología; la plataforma solo determina cómo se implementan
    las pantallas y los controladores.

El detalle técnico se encuentra en el documento de arquitectura del
proyecto y en el contrato de controladores y servicios.

------------------------------------------------------------------------

## 2. Actores del sistema

Para mantener el sistema sencillo se consideran cuatro actores
principales.

### A01 -- Administrador

Responsable de administrar la información principal del sistema. Podrá
gestionar usuarios, productos, insumos, recetas, proveedores y clientes,
además de consultar reportes.

### A02 -- Personal de atención / Cajero

Responsable de registrar las ventas y sus pagos, consultar ventas cuando
sea necesario y realizar la apertura y cierre de caja.

Para la primera versión se considera al personal de atención y al cajero
como un mismo actor funcional, evitando separar innecesariamente ambos
puestos.

### A03 -- Encargado de compras

Responsable de registrar las compras de insumos realizadas a los
proveedores y consultar la información necesaria para el abastecimiento.

### A04 -- Encargado de almacén

Responsable de consultar las existencias y registrar mermas o ajustes de
inventario.

> Una misma persona puede desempeñar más de uno de estos roles dentro
> del negocio.

------------------------------------------------------------------------

## 3. Casos de uso de la primera versión

  -----------------------------------------------------------------------
  Código                  Caso de uso             Actor principal
  ----------------------- ----------------------- -----------------------
  CU-01                   Iniciar sesión          Todos

  CU-02                   Gestionar usuarios      Administrador

  CU-03                   Gestionar productos     Administrador

  CU-04                   Gestionar insumos       Administrador

  CU-05                   Gestionar recetas       Administrador

  CU-06                   Registrar venta         Personal de atención /
                                                  Cajero

  CU-07                   Registrar pago          Personal de atención /
                                                  Cajero

  CU-08                   Consultar ventas        Administrador /
                                                  Personal de atención /
                                                  Cajero

  CU-09                   Abrir caja              Personal de atención /
                                                  Cajero

  CU-10                   Cerrar caja             Personal de atención /
                                                  Cajero

  CU-11                   Gestionar proveedores   Administrador /
                                                  Encargado de compras

  CU-12                   Registrar compra        Encargado de compras

  CU-13                   Consultar inventario    Encargado de almacén /
                                                  Administrador

  CU-14                   Registrar merma         Encargado de almacén

  CU-15                   Registrar ajuste de     Encargado de almacén
                          inventario              

  CU-16                   Gestionar clientes      Administrador /
                                                  Personal de atención /
                                                  Cajero

  CU-17                   Consultar reporte de    Administrador
                          ventas                  

  CU-18                   Consultar reporte de    Administrador
                          inventario              
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 4. Límites funcionales de los casos de uso

### Ventas

El proceso de venta comprenderá la selección de productos, registro de
cantidades, cálculo automático del total, registro del pago y
confirmación de la operación.

El cálculo del total no se considerará un caso de uso independiente,
sino una operación interna de **CU-06 Registrar venta**.

Flujo general:

**Seleccionar productos → indicar cantidades → calcular total →
registrar pago → confirmar venta → actualizar inventario → registrar
operación en caja.**

### Productos y recetas

El administrador podrá mantener los productos que ofrece la cafetería y
definir recetas básicas para aquellos productos preparados con insumos.

Ejemplo:

**Cappuccino → 18 g de café + 200 ml de leche.**

Al confirmarse una venta, el sistema utilizará la receta correspondiente
para descontar automáticamente los insumos utilizados.

### Inventario

El inventario permitirá:

-   Consultar existencias.
-   Registrar entradas provenientes de compras.
-   Registrar salidas automáticas derivadas de ventas y recetas.
-   Registrar mermas.
-   Registrar ajustes.

La actualización de existencias ocasionada por una compra o venta será
automática y no constituirá un caso de uso independiente.

### Compras

El encargado de compras podrá registrar una compra indicando el
proveedor, los insumos adquiridos, las cantidades y los costos.

Al confirmar la compra, el sistema aumentará automáticamente las
existencias correspondientes.

Flujo general:

**Seleccionar proveedor → agregar insumos → registrar cantidades y
costos → confirmar compra → actualizar inventario.**

Para esta primera versión no se separarán procesos complejos de orden de
compra, aprobación y recepción parcial.

### Proveedores

El sistema permitirá registrar, modificar y consultar proveedores. Las
compras realizadas estarán asociadas al proveedor correspondiente.

### Caja

El personal de atención/cajero podrá abrir una sesión de caja indicando
un monto inicial.

Los pagos correspondientes a las ventas quedarán relacionados con la
operación de caja. Al finalizar la jornada, se podrá registrar el monto
contado y realizar el cierre.

Flujo general:

**Abrir caja → registrar operaciones de venta → registrar movimientos →
contar efectivo → cerrar caja.**

### Clientes

La primera versión incluirá gestión básica de clientes.

El sistema permitirá:

-   Registrar clientes.
-   Modificar sus datos básicos.
-   Consultar clientes.
-   Asociar un cliente a una venta cuando corresponda.
-   Consultar las ventas asociadas a un cliente cuando sea necesario.

No será obligatorio identificar al cliente en todas las ventas. Se
permitirá realizar ventas a clientes ocasionales sin crear un registro
individual.

No se incluirán inicialmente funciones de fidelización, puntos,
segmentación o CRM avanzado.

### Reportes

La primera versión incluirá reportes básicos orientados al control del
negocio:

-   Reporte de ventas por periodo.
-   Productos vendidos.
-   Existencias actuales.
-   Insumos con bajo stock.
-   Movimientos básicos de inventario.

Los dashboards avanzados y análisis predictivos quedan fuera del
alcance.

------------------------------------------------------------------------

## 5. Integración principal del ERP

El valor principal del sistema estará en la relación entre sus módulos.

### Flujo de venta

**Producto → Venta → Pago → Caja**

y, cuando el producto tenga receta:

**Producto → Receta → Consumo de insumos → Inventario**

### Flujo de compra

**Proveedor → Compra → Insumos → Entrada de inventario**

### Flujo de cliente

**Cliente (opcional) → Venta → Historial de operaciones**

De esta manera, el sistema no funcionará como un conjunto de CRUD
independientes, sino como un ERP básico donde las operaciones
principales generan efectos en otras áreas.

------------------------------------------------------------------------

## 6. Criterios de simplificación

Para mantener viable el proyecto:

-   No se crearán casos de uso independientes para operaciones
    automáticas del sistema.
-   El cálculo del total formará parte del registro de venta.
-   La actualización de stock por compras será automática.
-   El descuento de insumos por recetas será automático al confirmar una
    venta.
-   La gestión de clientes será básica y opcional durante una venta.
-   No se modelarán procesos empresariales que no sean necesarios para
    demostrar la integración del ERP.
-   Las funcionalidades adicionales se considerarán posibles mejoras
    futuras.

------------------------------------------------------------------------

## 7. Resumen del alcance

La primera versión queda definida con:

-   **4 actores principales.**
-   **9 áreas o módulos funcionales.**
-   **18 casos de uso principales.**
-   **Aplicación de escritorio** en Java Swing, con base de datos H2
    inicial y PostgreSQL final.

El núcleo del sistema será la integración entre **ventas,
productos/recetas, inventario, compras, proveedores, caja y clientes**,
complementada por administración de usuarios y reportes básicos.

Este alcance servirá como base para desarrollar posteriormente el
**diagrama general de casos de uso**, la especificación individual de
cada caso de uso, las reglas de negocio y, a partir de ellas, los modelos
conceptual, lógico y físico de la base de datos, la arquitectura del
proyecto y el contrato de controladores y servicios.
