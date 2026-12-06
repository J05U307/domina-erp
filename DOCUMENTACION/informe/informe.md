<!-- PORTADA: DOCUMENTACION/informe/generar_word.py arma la portada del Word con estos mismos datos -->
<div align="center">

**UNIVERSIDAD PRIVADA ANTENOR ORREGO**

Facultad de Ingeniería  
Escuela Profesional de Ingeniería de Sistemas e Inteligencia Artificial

<img src="../img/logo-upao.jpg" alt="Logo UPAO" width="180">

**INFORME FINAL DEL PROYECTO ERP**

**“Domina ERP: sistema de planificación de recursos empresariales para la cafetería Domina (MAGNO CAFE S.A.C.)”**

**Curso:** Sistemas Empresariales (NRC 4990)  
**Docente:** Baylon Carranza, Jorge

**Integrantes:**  
Alva Alvarez, Camila Luciana  
Cipriano Gómez, Alison  
Cusquisiban Alcantara, Josue  
Ibañez Araujo, Luis Piero

Trujillo – Perú  
Diciembre de 2026

</div>

# 1. Introducción

El presente informe documenta la versión final de **Domina ERP**, un sistema de planificación de recursos empresariales de escritorio desarrollado para la cafetería Domina (MAGNO CAFE S.A.C.), ubicada en Trujillo. El sistema integra en una sola base de datos las operaciones diarias del negocio: la venta en el punto de venta, el consumo de insumos según las recetas, el control del inventario, las compras a proveedores, la caja con su arqueo, los clientes y los reportes para la toma de decisiones, todo con control de acceso por roles.

El informe consolida el avance presentado en la semana 7 y lo actualiza con el estado real del código que se sustenta. Se describen el contexto de la empresa, los sistemas empresariales relacionados, la metodología XP aplicada, los procesos de negocio automatizados, el diseño de la arquitectura y de la base de datos, la implementación, la integración de los módulos, las evidencias de funcionamiento, la seguridad, las pruebas finales y las dificultades encontradas.

## 1.1 Cambios respecto al informe parcial

Entre la semana 7 y la versión final el proyecto cambió de forma sustancial. La Tabla 1 resume las diferencias, de modo que el lector pueda comparar ambos informes.

Tabla 1. Cambios entre el informe parcial (semana 7) y la versión final

| Aspecto | Informe parcial (semana 7) | Versión final |
|---|---|---|
| Interfaz | Java Swing con SwingWorker | JavaFX 23 con el tema AtlantaFX, sistema de diseño y componentes propios |
| Módulos operativos | Seguridad, catálogos, productos, recetas e inventario | Además: clientes, proveedores, compras, caja, ventas (POS y ticket), reportes, inicio por rol y configuración inicial |
| Historias de usuario | 15 (10 implementadas, 5 pendientes) | 56, todas implementadas |
| Transacciones TPS | Solo movimientos de inventario | Venta, pago, compra, entrada y salida de stock, apertura y cierre de caja, ingresos y egresos |
| Usuario inicial | `admin` / `admin123` creado por el sistema | Sin usuario de fábrica: el primer administrador se crea en la pantalla Configuración inicial |
| Pruebas automatizadas | 62 | 631, sin fallos |
| Base de datos | H2; PostgreSQL previsto | H2 por defecto y PostgreSQL verificado; esquema en una sola migración |
| Datos de prueba | Script SQL manual | Cargador `--datos-demo` que usa las reglas de negocio del sistema |

# 2. Contexto de la empresa, objetivos y justificación

## 2.1 La empresa

Domina es una cafetería de especialidad de Trujillo, operada por la empresa MAGNO CAFE S.A.C. Vende bebidas preparadas a base de café (espresso, americano, cappuccino, latte, cold brew, entre otras), bebidas sin café, postres, panadería, sándwiches y productos de reventa como café en grano y agua embotellada. Atiende en su local, para llevar y mediante plataformas de delivery.

Tabla 2. Datos generales de la empresa

| Campo | Detalle |
|---|---|
| Nombre comercial | Domina |
| Razón social | MAGNO CAFE S.A.C. |
| RUC | 20612800490 |
| Ubicación | Trujillo, La Libertad |
| Rubro | Cafetería y servicios de alimentos y bebidas |
| Tamaño | Pequeña empresa con un local, una o más cajas y pocos trabajadores |

En la operación participan varias áreas que el ERP debe conectar.

Tabla 3. Áreas del negocio y su participación en el ERP

| Área | Participación en el ERP |
|---|---|
| Ventas | Pedido, productos y variantes vendidos, cobro con uno o varios medios de pago, ticket |
| Producción (barra) | Recetas: qué insumos y en qué cantidad consume cada bebida o alimento |
| Inventario / almacén | Existencias, mermas, ajustes, kardex y alertas de bajo stock |
| Compras | Proveedores, compras de insumos, comprobantes y costo de lo comprado |
| Caja / finanzas | Apertura, ingresos y egresos, cierre con arqueo; ganancia y margen |
| Clientes | Clientes identificados para el ticket y su historial |
| Administración | Usuarios, roles, catálogo, precios, medios de pago, cajas e indicadores |

## 2.2 Problema

Antes del sistema, la información de ventas, inventario, compras y caja se registraba en cuadernos y hojas de cálculo separadas. Esto provocaba problemas concretos:

- **Consumo de insumos desconocido.** Cada bebida usa café, leche, jarabes y empaques. Sin relacionar producto, receta e insumo, no se sabía cuánto se consumía ni cuándo reponer.
- **Quiebres de stock.** El control manual no avisaba a tiempo de los insumos agotados o por debajo del mínimo.
- **Compras desconectadas.** Lo comprado no se reflejaba en el inventario y el stock registrado se alejaba del físico.
- **Pérdidas ocultas.** Las mermas y ajustes no quedaban registrados con su motivo.
- **Caja sin arqueo confiable.** El efectivo esperado al cierre no se calculaba a partir de las ventas reales.
- **Sin información para decidir.** No era posible conocer con rapidez los productos más vendidos, las horas punta, la ganancia o el valor del inventario.

## 2.3 Objetivos

**Objetivo general.** Desarrollar un ERP de escritorio para la cafetería Domina que integre ventas, recetas, inventario, compras, caja y clientes en una sola base de datos, con reglas de negocio centralizadas y control de acceso por roles, y que entregue información útil para la toma de decisiones.

**Objetivos específicos.**

1. Implementar la autenticación con contraseñas cifradas (BCrypt) y la autorización por cuatro roles: ADMINISTRADOR, CAJERO, COMPRAS y ALMACEN.
2. Modelar productos, variantes y recetas para que cada venta descuente automáticamente los insumos consumidos.
3. Controlar el inventario con movimientos trazables (entradas, salidas, mermas y ajustes) sin permitir stock negativo.
4. Registrar las compras a proveedores con conversión de unidades, entrada de stock y costo promedio ponderado.
5. Automatizar la caja: apertura, ingresos, egresos y cierre con el cálculo del efectivo esperado y de la diferencia.
6. Ofrecer reportes de ventas, inventario y compras, y un inicio con indicadores y alertas según el rol.
7. Aplicar la metodología XP con historias de usuario, iteraciones cortas y pruebas automatizadas.
8. Mantener una arquitectura portable entre H2 y PostgreSQL para operar con varias cajas.

## 2.4 Justificación

- **Operativa.** Una venta descuenta los insumos de su receta, una compra aumenta el stock y la caja refleja los cobros, sin registrar lo mismo dos veces.
- **Económica.** Es una aplicación propia, sin licencias por usuario. Con H2 funciona en una sola computadora sin servidor; con PostgreSQL, el mismo código sirve para varias cajas.
- **Proporcional al negocio.** Cubre lo que una cafetería pequeña necesita y deja fuera funciones de un ERP corporativo (facturación electrónica, varias sucursales, planificación de producción).
- **Confiable.** Las reglas críticas viven en la capa de negocio, se ejecutan en transacciones y están cubiertas por pruebas automatizadas.

## 2.5 Alcance

**Incluye:** seguridad y roles, configuración inicial, catálogo con recetas, inventario con kardex, clientes y proveedores (con consulta opcional de DNI y RUC), compras, caja, punto de venta con ticket en PDF, historial de ventas, reportes con exportación a PDF y CSV, e inicio con indicadores por rol.

**No incluye:** facturación electrónica ante SUNAT, anulación de ventas o compras confirmadas, varias sucursales, programas de fidelización, planillas ni contabilidad.

# 3. Sistemas empresariales relacionados

Domina ERP es, ante todo, un ERP con un núcleo transaccional, y cubre de forma básica las funciones de CRM y SCM que necesita una cafetería. La Tabla 4 resume esta relación, que se detalla en las secciones siguientes.

Tabla 4. Relación de Domina ERP con los sistemas empresariales

| Sistema | Módulos de Domina ERP | Cobertura |
|---|---|---|
| ERP | Todos, sobre una base de datos común | Principal |
| TPS | Ventas, Compras, Inventario, Caja | Principal |
| CRM | Terceros (clientes), Ventas, Reportes | Básica |
| SCM | Terceros (proveedores), Compras, Inventario | Básica |

## 3.1 ERP

Un ERP integra los procesos de las distintas áreas de una organización sobre una base de datos común, de modo que la información registrada por un área queda disponible para las demás sin volver a ingresarla (Monk & Wagner, 2013). Domina ERP cumple esta definición a la escala de una cafetería: la venta registrada en la caja actualiza el inventario, el efectivo esperado y los reportes en la misma operación.

## 3.2 TPS: el núcleo transaccional

La parte operativa del ERP es un sistema de procesamiento de transacciones (TPS), que registra las operaciones diarias que cambian el estado del negocio (Laudon & Laudon, 2020). Cada transacción se ejecuta de forma atómica: o se guarda completa, o no se guarda nada.

Tabla 5. Transacciones que registra el sistema

| Transacción | Registro principal | Efecto en otros módulos |
|---|---|---|
| Venta | `venta`, `detalle_venta`, `pago` | Descuenta insumos (`SALIDA_VENTA`) y suma el efectivo esperado de la caja |
| Compra confirmada | `compra`, `detalle_compra` | Suma stock (`ENTRADA_COMPRA`) y recalcula el costo promedio |
| Merma o ajuste | `movimiento_inventario` | Corrige el stock con motivo y usuario |
| Apertura de caja | `sesion_caja` | Habilita las ventas en esa caja |
| Ingreso o egreso | `movimiento_caja` | Modifica el efectivo esperado |
| Cierre de caja | `sesion_caja` | Guarda esperado, contado y diferencia |

## 3.3 CRM

El sistema incluye un componente básico de gestión de clientes: registro de personas y empresas, validación de DNI y RUC, autocompletado con datos de RENIEC y SUNAT mediante el servicio Factiliza, asociación opcional del cliente a la venta e historial de ventas filtrable por cliente. No incluye segmentación, campañas ni fidelización, por lo que el CRM es un módulo de apoyo y no el eje del sistema.

## 3.4 SCM

Del lado del abastecimiento, el sistema cubre la parte de la cadena de suministro que corresponde a una cafetería: proveedores, compras con su comprobante, conversión de la unidad de compra a la unidad base del insumo, costo promedio ponderado, alertas de insumos por reponer y reporte de compras por proveedor. No incluye planificación de la demanda ni gestión logística, que excederían el tamaño del negocio.

# 4. Metodología XP

Se aplicó Programación Extrema (XP), adecuada para equipos pequeños, requisitos que cambian y entregas frecuentes (Beck & Andres, 2004). El trabajo se organizó en iteraciones cortas, cada una centrada en un grupo de historias de usuario que terminaba en un módulo usable y probado.

## 4.1 Roles

Tabla 6. Roles de XP en el proyecto

| Rol XP | Responsable | Función |
|---|---|---|
| Cliente | Domina (MAGNO CAFE S.A.C.) | Define prioridades y valida reglas: medios de pago, recetas, arqueo, mermas |
| Coach / líder técnico | Integrante del equipo | Cuida la arquitectura, revisa el código e integra los cambios |
| Programadores | Los cuatro integrantes | Implementan las historias asignadas y sus pruebas |
| Tracker | Integrante del equipo | Registra el avance por iteración en el documento de estado |

## 4.2 Prácticas aplicadas

Tabla 7. Prácticas de XP y cómo se aplicaron

| Práctica | Aplicación en Domina ERP |
|---|---|
| Historias de usuario | 56 historias con rol, necesidad, beneficio y criterios de aceptación |
| Juego de planificación | Prioridad (alta, media, baja) y puntos por historia; las de mayor valor primero |
| Entregas pequeñas | Cada iteración deja un módulo usable y probado |
| Diseño simple | Capas UI, Controller, Service, Repository y Entity; reglas solo en el Service |
| Pruebas | JUnit sobre la capa de negocio y los componentes de la interfaz: 631 pruebas |
| Refactorización | Migración de Swing a JavaFX sin tocar la lógica; consolidación de las migraciones |
| Integración continua | Ramas por tema integradas a `main` mediante *pull requests* |
| Propiedad colectiva | Convenciones de código y documentación compartidas en `DOCUMENTACION/` |
| Estándares de código | Mensajes de commit convencionales (`feat`, `fix`, `docs`, `test`, `refactor`) |

## 4.3 Iteraciones

Las fechas corresponden a los commits registrados en el repositorio.

Tabla 8. Iteraciones del proyecto

| Iteración | Fecha | Contenido | Historias |
|---|---|---|---|
| 0 | 06/10/2026 | Proyecto Maven, Spring Boot, Flyway y H2 | — |
| 1 | 07/10/2026 | Base técnica: excepciones, sesión, validación | — |
| 2 | 07/10/2026 | Seguridad: inicio de sesión, usuarios y roles | SEG-01 a SEG-06 |
| 3 | 07/10/2026 | Catálogos base: categorías, unidades, medios de pago | CAT-01, CAT-02, INV-01, INV-02, CFG-01 |
| 4 | 07/10/2026 | Insumos y existencias | INV-03 a INV-07 |
| 5 | 07/10/2026 | Productos, variantes y recetas | CAT-03 a CAT-10 |
| 6 | 11/10/2026 | Inventario: mermas, ajustes y kardex | INV-08 a INV-10 |
| 7 | 17–21/11/2026 | Migración de la interfaz a JavaFX | Todas las anteriores |
| 8 | 22/11/2026 | Clientes, proveedores y consulta DNI/RUC | TER-01 a TER-04 |
| 9 | 22/11/2026 | Compras | COM-01 a COM-05 |
| 10 | 22/11/2026 | Caja | CAJ-01 a CAJ-05 |
| 11 | 22/11/2026 | Ventas, punto de venta y ticket | VEN-01 a VEN-06 |
| 12 | 22/11/2026 | Reportes e inicio por rol | REP-01 a REP-05 |
| 13 | 22–24/11/2026 | Configuración inicial, permisos por rol, datos de prueba | SEG-07 a SEG-10 |
| 14 | 06/12/2026 | Entrega final: esquema en una migración, PostgreSQL, documentación | — |

## 4.4 Historias de usuario

Las historias se agrupan por módulo. Todas están implementadas en la versión final.

Tabla 9. Historias de usuario del sistema

| Código | Historia | Rol | Prioridad |
|---|---|---|---|
| SEG-01 | Iniciar sesión con usuario y contraseña | Todos | Alta |
| SEG-02 | Ver solo las pantallas y acciones de mi rol | Todos | Alta |
| SEG-03 | Registrar usuarios con su rol | Administrador | Alta |
| SEG-04 | Editar los datos de un usuario | Administrador | Media |
| SEG-05 | Activar y desactivar usuarios sin borrarlos | Administrador | Alta |
| SEG-06 | Buscar y filtrar usuarios | Administrador | Media |
| SEG-07 | Consultar los permisos de cada rol | Administrador | Media |
| SEG-08 | Editar la descripción de un rol | Administrador | Baja |
| SEG-09 | Cambiar la contraseña propia o la de otro usuario | Todos / Administrador | Alta |
| SEG-10 | Crear el primer administrador en el primer arranque | Instalador | Alta |
| CAT-01 | Registrar y editar categorías | Administrador | Media |
| CAT-02 | Activar y desactivar categorías | Administrador | Baja |
| CAT-03 | Registrar productos preparados y de reventa | Administrador | Alta |
| CAT-04 | Editar productos sin cambiar su tipo | Administrador | Media |
| CAT-05 | Activar y desactivar productos | Administrador | Media |
| CAT-06 | Buscar y filtrar productos | Administrador, Cajero | Media |
| CAT-07 | Gestionar variantes (tamaños) y precios | Administrador | Alta |
| CAT-08 | Asociar el insumo de reventa a una variante | Administrador | Alta |
| CAT-09 | Definir la receta de una variante preparada | Administrador | Alta |
| CAT-10 | Consultar la receta y si la variante es vendible | Administrador | Media |
| INV-01 | Gestionar unidades de medida con su factor base | Administrador | Media |
| INV-02 | Activar y desactivar unidades de medida | Administrador | Baja |
| INV-03 | Registrar insumos con unidad base y stock mínimo | Administrador | Alta |
| INV-04 | Editar insumos sin modificar el stock | Administrador | Media |
| INV-05 | Activar y desactivar insumos | Administrador | Media |
| INV-06 | Consultar existencias | Almacén, Compras | Alta |
| INV-07 | Filtrar insumos con bajo stock | Almacén, Compras | Alta |
| INV-08 | Registrar mermas | Almacén | Alta |
| INV-09 | Registrar ajustes de entrada y salida | Almacén | Alta |
| INV-10 | Consultar el kardex de movimientos | Almacén | Alta |
| TER-01 | Registrar y editar clientes persona o empresa | Cajero, Administrador | Media |
| TER-02 | Autocompletar datos por DNI o RUC | Cajero, Compras | Baja |
| TER-03 | Registrar y editar proveedores | Compras, Administrador | Media |
| TER-04 | Buscar, activar y desactivar clientes y proveedores | Cajero, Compras | Media |
| COM-01 | Registrar una compra en borrador | Compras | Alta |
| COM-02 | Comprar en otra unidad y que el sistema convierta | Compras | Alta |
| COM-03 | Confirmar la compra para subir el stock y el costo | Compras | Alta |
| COM-04 | Adjuntar el comprobante del proveedor | Compras | Media |
| COM-05 | Consultar compras y eliminar borradores | Compras | Media |
| CAJ-01 | Elegir la caja de esta PC y gestionar cajas | Administrador | Media |
| CAJ-02 | Abrir la caja con un monto inicial | Cajero | Alta |
| CAJ-03 | Registrar ingresos y egresos con motivo | Cajero | Alta |
| CAJ-04 | Cerrar la caja contando el efectivo | Cajero | Alta |
| CAJ-05 | Consultar movimientos y sesiones de caja | Cajero, Administrador | Media |
| VEN-01 | Armar la venta en el punto de venta | Cajero | Alta |
| VEN-02 | Cobrar con uno o varios medios de pago y calcular el vuelto | Cajero | Alta |
| VEN-03 | Descontar los insumos de la receta al vender | Sistema | Alta |
| VEN-04 | Entregar el ticket en PDF | Cajero | Media |
| VEN-05 | Consultar el historial y el detalle de las ventas | Cajero, Administrador | Media |
| VEN-06 | Recuperar la venta en curso si se cierra la aplicación | Cajero | Media |
| REP-01 | Reporte de ventas con ganancia y margen | Administrador | Alta |
| REP-02 | Reporte de inventario valorizado y mermas | Administrador, Almacén | Alta |
| REP-03 | Reporte de compras por proveedor e insumo | Administrador, Compras | Media |
| REP-04 | Inicio con indicadores y alertas según el rol | Todos | Alta |
| REP-05 | Exportar reportes a PDF y CSV | Administrador | Media |
| CFG-01 | Gestionar los medios de pago | Administrador | Media |

## 4.5 Detalle de las historias principales

A continuación se detallan las historias que sostienen los procesos centrales del negocio, con sus criterios de aceptación tal como los verifica el sistema.

**VEN-02 — Cobrar con uno o varios medios de pago.** Como cajero necesito cobrar la venta con efectivo, Yape, Plin o tarjeta, o una combinación de ellos, para concretar la venta y entregar el vuelto correcto.

- El total lo calcula el sistema con el precio vigente; la interfaz nunca envía precios.
- La suma de los pagos debe ser igual al total (`PAGOS_NO_CUADRAN`).
- Solo el efectivo tiene vuelto: el monto recibido no puede ser menor que el monto (`MONTO_RECIBIDO_INSUFICIENTE`).
- Sin una sesión de caja abierta no se puede vender (`CAJA_CERRADA`).
- Si algo falla, no se guarda nada (reversión completa de la transacción).

**VEN-03 — Descontar los insumos de la receta.** Como dueño necesito que cada venta descuente lo que consumió para conocer el stock real.

- Un producto preparado descuenta su receta multiplicada por la cantidad; uno de reventa, su insumo asociado.
- Si falta stock de algún insumo, la venta se rechaza con el detalle de todos los faltantes (`STOCK_INSUFICIENTE`).
- Se registra un movimiento `SALIDA_VENTA` por insumo, con el costo unitario del momento.

**COM-03 — Confirmar la compra.** Como encargado de compras necesito confirmar una compra para que el stock suba y el costo se actualice.

- La compra debe tener al menos una línea (`COMPRA_SIN_LINEAS`) y unidades de la misma magnitud que el insumo (`UNIDAD_INCOMPATIBLE`).
- Se registra un `ENTRADA_COMPRA` por insumo y se recalcula el costo promedio ponderado.
- Una compra confirmada no se edita ni se elimina (`COMPRA_NO_EDITABLE`).

**CAJ-04 — Cerrar la caja.** Como cajero necesito cerrar mi turno contando el efectivo para conocer si sobra o falta dinero.

- Esperado = monto inicial + ventas en efectivo + ingresos − egresos.
- Diferencia = contado − esperado. Si no es cero, la observación es obligatoria.
- Puede cerrar un usuario distinto del que abrió; queda registrado quién cerró.

**CAT-09 — Definir la receta.** Como administrador necesito indicar qué insumos y cantidades lleva cada variante preparada para que la venta descuente lo correcto.

- Solo aplica a variantes de productos preparados.
- Al menos un insumo, todos activos, sin repetir y con cantidad mayor que cero.
- Una variante preparada sin receta no se puede vender.

**SEG-02 — Acceso por rol.** Como administrador necesito que cada usuario vea solo lo que le corresponde para proteger la información.

- El menú y los botones se construyen según el rol del usuario.
- Cada operación vuelve a validar el rol en la capa de negocio, aunque se intente invocar desde otra pantalla.

## 4.6 Evidencias de desarrollo

- **Repositorio:** https://github.com/J05U307/domina-erp, con más de 220 commits entre el 6 de octubre y el 6 de diciembre de 2026.
- **Integración por ramas:** el plan y la migración de la interfaz se integraron con los *pull requests* #1 (17/11/2026) y #2 (24/11/2026); la entrega final se integra con su propia rama.
- **Documentación por iteración:** casos de uso, modelos conceptual, lógico y físico, contrato de controladores y servicios, arquitectura y estado de implementación, en la carpeta `DOCUMENTACION/`.
- **Pruebas:** cada iteración agregó las pruebas de sus reglas; la suite completa se ejecuta con `./mvnw test`.

# 5. Gestión de procesos empresariales

## 5.1 Mapa de procesos

Tabla 10. Procesos de negocio automatizados

| Proceso | Áreas | Módulos | Resultado |
|---|---|---|---|
| Ventas | Caja, barra, clientes | Ventas, Catálogo, Inventario, Caja, Terceros | Venta, pagos, ticket, stock descontado y efectivo esperado actualizado |
| Compras | Compras, almacén | Compras, Terceros, Inventario | Compra confirmada, stock aumentado y costo promedio actualizado |
| Caja | Caja, administración | Caja, Ventas | Sesión con arqueo: esperado, contado y diferencia |
| Control de inventario | Almacén | Inventario, Catálogo | Mermas y ajustes trazables, kardex y alertas |
| Análisis | Administración | Reportes, Inicio | Indicadores para decidir qué comprar, qué promover y cuándo |

## 5.2 Proceso de ventas

El cajero arma la venta en el punto de venta y la cobra. En una sola transacción, el sistema valida la caja, la disponibilidad de los productos y el stock; guarda la venta con sus pagos; descuenta los insumos de cada receta y actualiza el efectivo esperado de la caja. Si alguna validación falla, no se guarda nada.

Tabla 11. Proceso de ventas: entradas, procesamiento y resultados

| Elemento | Descripción |
|---|---|
| Entradas | Variantes y cantidades, cliente (opcional), medios de pago y monto recibido |
| Procesamiento | Precio vigente; validación de caja abierta, variantes vendibles y stock; registro de venta y pagos; salida de insumos por receta |
| Resultados | Venta CONFIRMADA, ticket en PDF, stock actualizado, efectivo esperado de caja actualizado |
| Reglas de negocio | Sin caja abierta no se vende; Σ pagos = total; vuelto solo en efectivo; sin stock no se vende; sin descuentos; la venta confirmada no se modifica |
| Aporte a decisiones | Ventas por día, hora, producto, categoría, cajero y medio de pago; ganancia y margen por venta |

![Figura 1. Proceso de ventas](../img/proceso-ventas.png)

*Figura 1. Proceso de ventas modelado con carriles: el cliente pide, el cajero arma y cobra la venta, y Domina ERP valida, registra, descuenta los insumos y actualiza la caja.*

## 5.3 Proceso de compras

El encargado de compras registra la compra en borrador, que puede guardarse incompleta. Al confirmarla, el sistema convierte cada línea a la unidad base del insumo, sube el stock y recalcula el costo promedio ponderado. A partir de ese momento, la compra ya no se puede editar.

Tabla 12. Proceso de compras: entradas, procesamiento y resultados

| Elemento | Descripción |
|---|---|
| Entradas | Proveedor, insumos, unidad de compra, cantidad, costo unitario y comprobante (opcional) |
| Procesamiento | Factor de conversión y cantidad base; subtotales y total; al confirmar, entrada de stock y costo promedio |
| Resultados | Compra CONFIRMADA, stock aumentado, costo promedio y último costo actualizados |
| Reglas de negocio | Proveedor e insumos activos; unidades de la misma magnitud; al menos una línea para confirmar; confirmada no se edita |
| Aporte a decisiones | Gasto por proveedor y por día, insumos más comprados, costo real de cada producto vendido |

El costo promedio ponderado se calcula así:

> costo promedio nuevo = (stock anterior × costo promedio anterior + cantidad comprada × costo de la compra) / (stock anterior + cantidad comprada)

Así la ganancia de cada venta se calcula con el costo real de los insumos y no con un precio fijo.

![Figura 2. Proceso de compras](../img/proceso-compras.png)

*Figura 2. Proceso de compras: el borrador permite preparar la compra; la confirmación actualiza el stock y el costo en una sola transacción.*

## 5.4 Proceso de caja

Tabla 13. Proceso de caja: entradas, procesamiento y resultados

| Elemento | Descripción |
|---|---|
| Entradas | Monto inicial, ingresos y egresos con motivo, conteo de billetes y monedas al cierre |
| Procesamiento | Esperado = inicial + ventas en efectivo + ingresos − egresos; diferencia = contado − esperado |
| Resultados | Sesión CERRADA con esperado, contado, diferencia, observación y usuario que cerró |
| Reglas de negocio | Una sola sesión abierta por caja; un egreso no puede dejar el efectivo en negativo; observación obligatoria si hay diferencia |
| Aporte a decisiones | Cuadre por sesión y por caja; faltantes o sobrantes detectados el mismo día |

Los pagos con Yape, Plin o tarjeta se muestran aparte como "otros medios" y no suman al efectivo esperado, porque no están físicamente en la caja.

## 5.5 Control de inventario

Tabla 14. Control de inventario: entradas, procesamiento y resultados

| Elemento | Descripción |
|---|---|
| Entradas | Insumo, cantidad, tipo de movimiento (merma, ajuste de entrada o de salida) y motivo |
| Procesamiento | Actualización del stock en la misma transacción que registra el movimiento, con el costo unitario del momento |
| Resultados | Kardex con fecha, tipo, cantidad, motivo y usuario; alertas de bajo stock y sin stock |
| Reglas de negocio | El stock nunca queda negativo; el stock no se edita a mano, solo cambia con movimientos |
| Aporte a decisiones | Insumos por reponer, valor del inventario y pérdidas por mermas |

## 5.6 Automatización lograda

Tabla 15. Antes y después del sistema

| Tarea | Antes | Con Domina ERP |
|---|---|---|
| Calcular el total y el vuelto | A mano o con calculadora | Automático, con el precio vigente |
| Descontar insumos de cada venta | No se hacía | Automático, según la receta |
| Saber qué reponer | Revisión física | Alerta en Inicio y filtro "bajo stock" |
| Registrar compras en el inventario | Doble registro | Automático al confirmar la compra |
| Arqueo de caja | Suma manual de ventas | Efectivo esperado calculado y diferencia registrada |
| Conocer la ganancia | No disponible | Reporte con costo, ganancia y margen |

## 5.7 Aporte a la toma de decisiones

Los reportes convierten las transacciones en información para la gestión. El reporte de ventas responde qué se vende, cuándo y con qué margen; el de inventario, cuánto vale el stock y cuánto se pierde en mermas; el de compras, a quién se compra y cuánto. El Inicio muestra a cada rol sus indicadores del día y las alertas que requieren acción: insumos sin stock, compras en borrador y cajas abiertas.

![Figura 3. Reporte de ventas](../img/reporte-ventas.png)

*Figura 3. Reporte de ventas del mes: total vendido, número de ventas, ticket promedio, unidades, costo, ganancia y margen, con ventas por día y por medio de pago.*

![Figura 4. Reporte de inventario](../img/reporte-inventario.png)

*Figura 4. Reporte de inventario: insumos activos, bajo stock, sin stock y valor del inventario calculado como stock por costo promedio.*

# 6. Diseño del sistema

## 6.1 Arquitectura

Domina ERP es una aplicación de escritorio organizada en capas (Fowler, 2002). Spring Boot se usa solo como contenedor de inyección de dependencias, transacciones y configuración; no hay servidor web. Cada caja ejecuta su propia instancia y todas comparten la base de datos.

![Figura 5. Arquitectura por capas](../img/arquitectura.png)

*Figura 5. Arquitectura por capas de Domina ERP: la interfaz JavaFX solo conversa con los Controller mediante DTO; las reglas, permisos y transacciones están en los Service.*

Decisiones de diseño principales:

- **La interfaz nunca accede a entidades ni repositorios:** solo usa DTO, por lo que un cambio en la base de datos no obliga a cambiar las pantallas.
- **Reglas y permisos en el Service:** con `@Transactional` en cada operación de escritura y `readOnly` en las consultas.
- **Errores de negocio con código:** cada regla incumplida lanza una excepción con un código (por ejemplo, `STOCK_INSUFICIENTE`) que la interfaz traduce en un mensaje claro.
- **Concurrencia entre cajas:** la venta y la confirmación de compras bloquean las filas de los insumos siempre en el mismo orden, para evitar sobreventas y bloqueos mutuos.
- **Tareas largas en segundo plano:** la interfaz no se congela mientras se consulta o guarda.

## 6.2 Prototipos e interfaz

La interfaz se rediseñó en JavaFX con el tema AtlantaFX y un sistema de diseño propio: colores, tipografía y espaciados definidos como *tokens*, tema claro y oscuro, opción para reducir animaciones y un conjunto de componentes reutilizables (tablas con acciones por fila, formularios, modales, tarjetas de indicadores, gráficos, visor de documentos). Los componentes se prototiparon primero en una galería (`--galeria`) antes de usarse en las pantallas.

La ventana principal tiene un menú lateral por módulos, que se arma según el rol, y una barra superior con buscador. El buscador funciona como paleta de comandos (Ctrl+K) para ir a cualquier pantalla. El punto de venta se maneja con atajos de teclado: F3 busca productos y F2 cobra.

![Figura 6. Inicio de sesión](../img/login.jpg)

*Figura 6. Pantalla de inicio de sesión con validación de campos obligatorios.*

![Figura 7. Inicio del administrador](../img/inicio.png)

*Figura 7. Inicio del administrador: alertas de insumos sin stock y compras en borrador, indicadores del día, ventas de la semana, cajas abiertas, más vendidos e insumos por reponer.*

# 7. Diseño de la base de datos

## 7.1 Modelo entidad-relación

La base de datos tiene 21 tablas agrupadas por módulo. La Figura 8 muestra sus claves primarias, claves foráneas, valores únicos y relaciones.

<!-- pagina-horizontal -->

![Figura 8. Modelo entidad-relación](../img/modelo-entidad-relacion.png)

*Figura 8. Modelo entidad-relación de Domina ERP (21 tablas). Las líneas punteadas son claves foráneas opcionales; los colores indican el módulo de cada tabla.*

<!-- fin-pagina-horizontal -->

## 7.2 Descripción de las tablas

Tabla 16. Tablas de la base de datos

| Tabla | Módulo | Propósito |
|---|---|---|
| `rol` | Seguridad | Los cuatro roles fijos del sistema |
| `usuario` | Seguridad | Cuentas con contraseña cifrada y un rol |
| `categoria_producto` | Catálogo | Agrupa los productos de la carta |
| `producto` | Catálogo | Producto PREPARADO o de REVENTA |
| `variante_producto` | Catálogo | Tamaño o presentación con su precio |
| `receta` | Catálogo | Receta de una variante preparada (una por variante) |
| `detalle_receta` | Catálogo | Insumo y cantidad de cada receta |
| `unidad_medida` | Inventario | Unidades con magnitud y factor a la unidad base |
| `insumo` | Inventario | Stock actual, stock mínimo y costo promedio |
| `movimiento_inventario` | Inventario | Kardex: cada entrada, salida, merma o ajuste |
| `proveedor` | Compras | Proveedores con documento único |
| `compra` | Compras | Cabecera de la compra (borrador o confirmada) |
| `detalle_compra` | Compras | Líneas con unidad de compra y cantidad base |
| `cliente` | Ventas | Clientes persona o empresa |
| `venta` | Ventas | Cabecera de la venta, ligada a una sesión de caja |
| `detalle_venta` | Ventas | Variantes vendidas con su precio unitario |
| `medio_pago` | Ventas | Efectivo, Yape, Plin, tarjeta, otros |
| `pago` | Ventas | Pagos de cada venta, con monto recibido y vuelto |
| `caja` | Caja | Cajas del local |
| `sesion_caja` | Caja | Apertura y cierre con esperado, contado y diferencia |
| `movimiento_caja` | Caja | Ingresos y egresos manuales con motivo |

## 7.3 Integridad y restricciones

- **Claves y unicidad:** todas las tablas usan claves primarias de identidad; los nombres de catálogos, los usuarios y los documentos de clientes y proveedores son únicos.
- **Restricciones `CHECK`:** estados y tipos válidos, precios y costos no negativos, cantidades mayores que cero, stock no negativo y coherencia entre el estado de la sesión de caja y su fecha de cierre.
- **Una sola sesión abierta por caja:** en PostgreSQL se garantiza con un índice único parcial (`WHERE estado = 'ABIERTA'`); en H2, con una columna generada y un índice único.
- **Claves foráneas con `ON DELETE RESTRICT`:** no se borra nada que tenga historial; los registros se desactivan.
- **Índices** en las claves foráneas y en las columnas de búsqueda por fecha y estado.

## 7.4 Migraciones y portabilidad

El esquema completo se crea con una única migración de Flyway por motor (`V1__esquema_inicial.sql`), que además inserta los datos base: los cuatro roles, cinco unidades de medida, la caja principal y cuatro medios de pago. Hibernate valida al arrancar que las entidades coincidan con las tablas (`ddl-auto=validate`). Los scripts se incluyen también en la carpeta `database/` del proyecto.

La persistencia usa solo JPQL, sin SQL nativo, y H2 corre en modo compatible con PostgreSQL. Gracias a ello, el mismo código funciona en H2 (una sola computadora) y en PostgreSQL (varias cajas en red). La migración se verificó en PostgreSQL 18 con la carga completa de los datos de prueba.

# 8. Implementación

## 8.1 Tecnologías

Tabla 17. Tecnologías y versiones

| Componente | Tecnología y versión |
|---|---|
| Lenguaje | Java 21 o superior |
| Construcción | Maven 3.9.16 (wrapper incluido) |
| Contenedor | Spring Boot 4.1.1 (Spring Framework 7.0.9) |
| Interfaz | JavaFX 23.0.2, AtlantaFX 2.1.0, Ikonli 12.4.0 |
| Persistencia | Spring Data JPA, Hibernate 7.4.5, Flyway 12.4.0 |
| Base de datos | H2 2.4.240 o PostgreSQL 14+ (driver 42.7.13) |
| Seguridad | Spring Security Crypto 7.1.1 (BCrypt) |
| Documentos | Apache PDFBox 3.0.8 (ticket y reportes en PDF) |
| Servicios externos | Factiliza (DNI/RUC) y Cloudflare R2 (comprobantes), ambos opcionales |
| Pruebas | JUnit 6.0.3 sobre H2 en memoria |

## 8.2 Organización del código

El código está en el paquete `com.domina.erp`, organizado por módulo de negocio y, dentro de cada uno, por capa: `controller`, `dto`, `entity`, `repository` y `service`.

```
com.domina.erp
├── seguridad        usuarios, roles e inicio de sesión
├── instalacion      configuración inicial
├── catalogo         categorías, productos, variantes, recetas
├── inventario       unidades, insumos, movimientos
├── terceros         clientes, proveedores, consulta DNI/RUC
├── compras          compras y su confirmación
├── caja             cajas, sesiones y movimientos
├── ventas           ventas, pagos y ticket
├── reportes         reportes e indicadores de Inicio
├── configuracion    medios de pago
├── demo             cargador de datos de prueba
├── shared           excepciones, sesión, validación, archivos
└── ui               app, shell, modulos, componentes, tema
```

## 8.3 Módulos implementados

Tabla 18. Módulos y pantallas de la versión final

| Módulo | Pantallas | Historias |
|---|---|---|
| Inicio | Panel por rol con indicadores y alertas | REP-04 |
| Ventas | Punto de Venta, Historial de Ventas | VEN-01 a VEN-06 |
| Caja | Apertura y Cierre, Movimientos de Caja | CAJ-02 a CAJ-05 |
| Catálogo | Categorías, Productos y Variantes, Recetas | CAT-01 a CAT-10 |
| Inventario | Insumos, Unidades de Medida, Movimientos, Mermas y Ajustes | INV-01 a INV-10 |
| Compras | Proveedores, Compras | TER-03, COM-01 a COM-05 |
| Clientes | Clientes | TER-01, TER-02, TER-04 |
| Reportes | Reporte de Ventas, de Inventario y de Compras | REP-01 a REP-03, REP-05 |
| Seguridad | Usuarios, Roles | SEG-01 a SEG-09 |
| Configuración | Medios de Pago, Cajas | CFG-01, CAJ-01 |
| Instalación | Configuración inicial | SEG-10 |

# 9. Integración de módulos y flujo de información

Los módulos no son pantallas aisladas: comparten la base de datos y se llaman entre sí desde la capa de negocio. La Figura 9 muestra qué información fluye entre ellos.

![Figura 9. Integración de módulos](../img/integracion-modulos.png)

*Figura 9. Flujo de información entre los módulos de Domina ERP. La seguridad es transversal: toda operación valida el usuario y su rol.*

Tabla 19. Puntos de integración entre módulos

| Origen | Destino | Información | Momento |
|---|---|---|---|
| Terceros | Compras | Proveedor de la compra | Al registrar la compra |
| Compras | Inventario | `ENTRADA_COMPRA`, costo promedio y último costo | Al confirmar la compra |
| Inventario | Catálogo | Insumos y unidades de las recetas | Al definir la receta |
| Catálogo | Ventas | Variantes vendibles, precio vigente y receta | Al armar y cobrar la venta |
| Terceros | Ventas | Cliente (opcional) | Al cobrar |
| Configuración | Ventas | Medios de pago activos | Al cobrar |
| Ventas | Inventario | `SALIDA_VENTA` por insumo y costo unitario | En la misma transacción de la venta |
| Ventas | Caja | Pagos en efectivo de la sesión abierta | En la misma transacción de la venta |
| Caja, Ventas, Compras, Inventario | Reportes e Inicio | Totales, costos, márgenes, alertas | Al consultar |

**Consistencia.** La venta es la operación más integrada. En una sola transacción bloquea la sesión de caja y los insumos involucrados, valida el stock de todos ellos, guarda la venta y sus pagos, registra las salidas de inventario y la deja confirmada. Una prueba automática fuerza un error a mitad del proceso y comprueba que no queda ningún cambio parcial. Otra simula dos cobros simultáneos por el último stock disponible y comprueba que solo una de las ventas se registra.

# 10. Evidencias funcionales

Las capturas se tomaron de la versión final con los datos de prueba (`--datos-demo`), que generan 30 días de operación hasta la fecha de ejecución.

## 10.1 Instalación y acceso

En el primer arranque, con la base vacía, el sistema pide crear el administrador. No existe ningún usuario ni contraseña de fábrica.

![Figura 10. Configuración inicial](../img/configuracion-inicial.jpg)

*Figura 10. Configuración inicial: creación del primer administrador con validación de contraseña (mínimo seis caracteres) y confirmación.*

![Figura 11. Inicio del cajero](../img/inicio-cajero.png)

*Figura 11. Inicio del rol CAJERO: el menú lateral solo muestra sus módulos. El panel resume sus ventas del día, el efectivo esperado de su caja y sus últimos tickets.*

## 10.2 Ventas

![Figura 12. Punto de venta](../img/punto-de-venta.png)

*Figura 12. Punto de venta: productos por categoría a la izquierda y venta en curso con cantidades, subtotales y total a la derecha.*

![Figura 13. Cobro](../img/cobro.jpg)

*Figura 13. Cobro de S/ 51.50 en efectivo con S/ 60.00 recibidos: el sistema calcula un vuelto de S/ 8.50. Se pueden combinar medios de pago.*

![Figura 14. Ticket](../img/ticket.jpg)

*Figura 14. Ticket de la venta N.º 000754, con detalle, medio de pago y vuelto, listo para guardar en PDF de 80 o 58 mm.*

![Figura 15. Venta en curso recuperada](../img/venta-en-curso.jpg)

*Figura 15. Recuperación de la venta en curso: si la aplicación se cierra antes de cobrar, al volver se ofrece continuar la venta.*

![Figura 16. Historial de ventas](../img/historial-ventas.png)

*Figura 16. Historial de ventas con filtros por fecha, cajero y cliente, medios de pago de cada venta y total del periodo.*

## 10.3 Caja

![Figura 17. Apertura y cierre de caja](../img/caja.png)

*Figura 17. Caja abierta: monto inicial, ventas en efectivo, ingresos y egresos, efectivo esperado y otros medios de pago que no entran en la caja.*

## 10.4 Catálogo e inventario

![Figura 18. Receta](../img/receta.jpg)

*Figura 18. Receta del Cappuccino mediano: café en grano, leche, vaso y tapa con sus cantidades. Es lo que se descuenta en cada venta.*

![Figura 19. Insumos](../img/insumos.png)

*Figura 19. Insumos con su stock frente al mínimo; el indicador de bajo stock y el filtro permiten ver qué reponer.*

![Figura 20. Kardex](../img/kardex.png)

*Figura 20. Movimientos de inventario (kardex): salidas por venta, mermas y ajustes con motivo y usuario.*

## 10.5 Compras

![Figura 21. Compras](../img/compras.png)

*Figura 21. Compras con su proveedor, comprobante, total y estado (borrador o confirmada).*

![Figura 22. Reporte de compras](../img/reporte-compras.png)

*Figura 22. Reporte de compras: total comprado, compras por día, participación de cada proveedor e insumos más comprados.*

# 11. Seguridad, roles, permisos y validaciones

## 11.1 Autenticación

- Las contraseñas se guardan solo como *hash* BCrypt; nunca en texto plano.
- Un usuario inactivo no puede iniciar sesión.
- No hay usuario por defecto: el primer administrador se crea en la Configuración inicial y, con varias cajas, solo la primera que guarde puede crearlo.
- La contraseña debe tener entre 6 y 100 caracteres. El administrador puede cambiar la de otro usuario y cada usuario la suya.

## 11.2 Roles y permisos

El sistema tiene cuatro roles fijos. El administrador accede a todo; los demás, solo a lo que necesitan para su trabajo. Dentro de una pantalla, cada rol puede tener permiso de gestión o de solo lectura.

Tabla 20. Matriz de acceso por rol

| Pantalla | Administrador | Cajero | Compras | Almacén |
|---|---|---|---|---|
| Inicio | Sí | Sí | Sí | Sí |
| Punto de Venta, Historial de Ventas | Sí | Sí | — | — |
| Apertura y Cierre, Movimientos de Caja | Sí | Sí | — | — |
| Categorías, Unidades de Medida | Sí | Sí | Sí | Sí |
| Productos y Variantes | Sí | Sí | — | — |
| Recetas | Sí | — | — | — |
| Insumos | Sí | — | Sí | Sí |
| Movimientos, Mermas y Ajustes | Sí | — | — | Sí |
| Proveedores, Compras | Sí | — | Sí | — |
| Clientes | Sí | Sí | — | — |
| Reporte de Ventas | Sí | — | — | — |
| Reporte de Inventario | Sí | — | — | Sí |
| Reporte de Compras | Sí | — | Sí | — |
| Usuarios, Roles, Cajas | Sí | — | — | — |
| Medios de Pago | Sí | Sí | — | — |

**Autorización en dos niveles.** El menú solo muestra lo permitido y, además, cada Service vuelve a validar el rol antes de operar. Así la seguridad no depende de ocultar botones.

![Figura 23. Permisos del rol cajero](../img/permisos-rol.jpg)

*Figura 23. Panel de permisos del rol CAJERO: qué pantallas ve y si su acceso es de gestión o de solo lectura.*

![Figura 24. Usuarios](../img/usuarios.png)

*Figura 24. Usuarios del sistema con su rol y estado; se desactivan en lugar de borrarse para conservar su historial.*

## 11.3 Validaciones

Tabla 21. Validaciones principales del sistema

| Tipo | Ejemplos |
|---|---|
| Datos de entrada | Campos obligatorios, longitudes máximas, correo válido, DNI de 8 dígitos, RUC de 11 dígitos con dígito verificador |
| Unicidad | Usuario, nombres de catálogos y documento de cliente o proveedor no se repiten |
| Catálogo | Precio ≥ 0; el tipo de producto no cambia; receta con insumos activos, sin repetir y cantidad > 0 |
| Inventario | El stock nunca queda negativo y solo cambia mediante movimientos |
| Compras | Unidades de la misma magnitud; al menos una línea; confirmada no se edita |
| Ventas | Caja abierta; variantes vendibles; stock suficiente; Σ pagos = total; recibido ≥ monto en efectivo |
| Caja | Una sesión abierta por caja; egreso que no deje el efectivo negativo; observación si hay diferencia |
| Archivos | Solo PDF, PNG o JPG de hasta 10 MB |

![Figura 25. Validación de stock](../img/stock-insuficiente.jpg)

*Figura 25. Validación de stock: la venta de un Iced latte de avellana se rechaza porque falta jarabe de avellana; el sistema indica lo requerido, lo disponible y el faltante, y no cobra nada.*

## 11.4 Protección de datos y configuración

Los datos sensibles de configuración (el token de Factiliza y las llaves de Cloudflare R2) se leen de variables de entorno o de un archivo `config/local.properties` que está excluido del repositorio, y nunca se escriben en el log. La contraseña de PostgreSQL también se toma de una variable de entorno.

# 12. Pruebas finales y resultados

## 12.1 Pruebas automatizadas

Las pruebas se ejecutan con `./mvnw test` sobre una base H2 en memoria, que se crea con la misma migración que la aplicación. En la ejecución final del 6 de diciembre de 2026 se corrieron 631 pruebas en 109 clases, sin fallos ni errores.

Tabla 22. Pruebas automatizadas por módulo

| Módulo | Clases | Pruebas |
|---|---|---|
| Seguridad | 3 | 13 |
| Instalación | 1 | 9 |
| Catálogo | 3 | 16 |
| Inventario | 3 | 20 |
| Terceros y consulta DNI/RUC | 7 | 58 |
| Compras | 2 | 19 |
| Caja | 3 | 32 |
| Ventas | 5 | 31 |
| Reportes | 1 | 10 |
| Configuración | 1 | 3 |
| Base técnica (shared) | 6 | 24 |
| Datos de prueba | 1 | 1 |
| Arranque y esquema | 2 | 3 |
| Interfaz (componentes y pantallas) | 71 | 392 |
| **Total** | **109** | **631** |

Entre ellas destacan las pruebas de integridad: la reversión completa de una venta o de una compra cuando falla a mitad del proceso, la concurrencia de dos cajas que venden o cierran a la vez y la comprobación de que los scripts de la carpeta `database/` coinciden con la migración.

## 12.2 Pruebas funcionales

Las pruebas funcionales se realizaron sobre la aplicación en ejecución, con los datos de prueba y en una base nueva.

Tabla 23. Pruebas funcionales de la versión final

| N.º | Caso | Resultado esperado | Resultado obtenido |
|---|---|---|---|
| 1 | Primer arranque con base vacía | Pide crear el administrador | Correcto (Figura 10) |
| 2 | Carga de datos de prueba en H2 | Crea el escenario completo | 753 ventas, 47 compras, 3 alertas de bajo stock y 1 sin stock |
| 3 | Inicio de sesión como administradora | Inicio con indicadores y alertas | Correcto (Figura 7) |
| 4 | Inicio de sesión como cajero | Menú reducido al rol | Correcto (Figura 11) |
| 5 | Venta de 6 productos (S/ 51.50) con S/ 60.00 en efectivo | Vuelto S/ 8.50 y ticket | Venta N.º 754 y ticket generado (Figuras 13 y 14) |
| 6 | Efectivo esperado tras la venta | Aumenta en S/ 51.50 | Pasó de S/ 304.50 a S/ 356.00 |
| 7 | Venta con un insumo sin stock | Rechazo sin cobrar | `STOCK_INSUFICIENTE` con el detalle del faltante (Figura 25) |
| 8 | Cerrar la aplicación con una venta sin cobrar | Recuperar la venta al volver | Correcto (Figura 15) |
| 9 | Permisos por rol | Panel de permisos coherente con el menú | Correcto (Figura 23) |
| 10 | Esquema y datos de prueba en PostgreSQL 18 | Migración aplicada y escenario cargado | 21 tablas, 753 ventas y 47 compras |
| 11 | Suite automatizada completa | Sin fallos | 631 pruebas, 0 fallos |

## 12.3 Instalación en otro equipo

El archivo `README.md` describe la instalación paso a paso: instalar Java 21, descomprimir el proyecto, ejecutar `./mvnw spring-boot:run` (o `mvnw.cmd` en Windows), crear el administrador y cargar los datos de prueba. Maven se descarga con el *wrapper* y JavaFX con las dependencias, por lo que no hace falta instalar nada más. También se pueden generar jars para Windows y Linux con scripts que verifican la versión de Java.

# 13. Dificultades encontradas y soluciones

Tabla 24. Dificultades y soluciones aplicadas

| Dificultad | Solución aplicada |
|---|---|
| La interfaz en Swing se veía anticuada y era difícil de mantener | Migración a JavaFX con AtlantaFX, sistema de diseño y componentes reutilizables, sin cambiar la lógica de negocio |
| Dos cajas podían vender el último stock a la vez | Bloqueo de las filas de insumos en un orden fijo durante la venta y la compra; índice único para una sola sesión abierta por caja |
| Una falla a mitad de la venta podía dejar datos incompletos | Toda la venta en una transacción, con pruebas que fuerzan el error y verifican la reversión |
| Los insumos se compran en kilos o litros y se consumen en gramos o mililitros | Unidades con magnitud y factor base; el Service convierte y rechaza unidades incompatibles |
| La ganancia no era confiable con precios de costo fijos | Costo promedio ponderado por insumo y costo unitario guardado en cada movimiento |
| El usuario de fábrica `admin/admin123` era un riesgo | Pantalla de Configuración inicial; el sistema no trae credenciales |
| Probar con datos reales tomaba mucho tiempo | Cargador de datos de prueba que usa las mismas reglas del sistema y fechas relativas al día de ejecución |
| Cinco migraciones acumuladas y un perfil PostgreSQL que no arrancaba | Esquema consolidado en una sola migración y módulo de PostgreSQL para Flyway; verificado en PostgreSQL 18 |
| Diferencias entre H2 y PostgreSQL | Solo JPQL, H2 en modo PostgreSQL y scripts separados para el índice único parcial |

# 14. Conclusiones y recomendaciones

## Conclusiones

1. Se desarrolló un ERP de escritorio funcional que integra ventas, recetas, inventario, compras, caja, clientes y reportes sobre una base de datos común. Una venta actualiza en una sola operación el stock, la caja y los reportes.
2. Las reglas de negocio están centralizadas en la capa de servicio, se ejecutan en transacciones y se validan con 631 pruebas automatizadas, lo que da confianza en la consistencia de los datos.
3. El control de acceso por roles, en el menú y en cada operación, protege la información sin depender de la interfaz.
4. Los reportes de ventas, inventario y compras, junto con el Inicio por rol, convierten las transacciones en información para decidir qué reponer, qué promover y dónde se pierde dinero.
5. La metodología XP permitió entregar el sistema por iteraciones, incorporar cambios importantes como el rediseño de la interfaz y mantener el código probado en cada paso.

## Recomendaciones

1. Pasar a PostgreSQL (por ejemplo, Supabase) cuando el local opere con varias cajas, con los comprobantes en Cloudflare R2.
2. Integrar la facturación electrónica con SUNAT mediante un proveedor autorizado.
3. Agregar la anulación de ventas con nota de crédito y reversión del stock.
4. Incorporar descuentos y promociones, y un programa de fidelización a partir del historial de clientes.
5. Añadir respaldos automáticos de la base de datos y una prueba con PostgreSQL en la integración continua.

# 15. Referencias

- AtlantaFX. (s.f.). *AtlantaFX: Modern JavaFX CSS theme collection*. GitHub. Recuperado el 6 de diciembre de 2026, de https://github.com/mkpaz/atlantafx
- Beck, K., & Andres, C. (2004). *Extreme programming explained: Embrace change* (2nd ed.). Addison-Wesley.
- Domina Café. (s.f.). *Domina Café de Especialidad*. Recuperado el 6 de diciembre de 2026, de https://dominacafe.com/
- Fowler, M. (2002). *Patterns of enterprise application architecture*. Addison-Wesley.
- Laudon, K. C., & Laudon, J. P. (2020). *Management information systems: Managing the digital firm* (16th ed.). Pearson.
- Monk, E., & Wagner, B. (2013). *Concepts in enterprise resource planning* (4th ed.). Cengage Learning.
- OpenJFX. (s.f.). *JavaFX documentation*. Recuperado el 6 de diciembre de 2026, de https://openjfx.io/
- PostgreSQL Global Development Group. (s.f.). *PostgreSQL documentation*. Recuperado el 6 de diciembre de 2026, de https://www.postgresql.org/docs/
- Rappi. (s.f.). *Domina Café de Especialidad*. Recuperado el 6 de diciembre de 2026, de https://www.rappi.com.pe/restaurantes/72735-domina-cafe-de-especialidad
- Redgate. (s.f.). *Flyway documentation*. Recuperado el 6 de diciembre de 2026, de https://documentation.red-gate.com/flyway
- Spring. (s.f.). *Spring Boot reference documentation*. Recuperado el 6 de diciembre de 2026, de https://docs.spring.io/spring-boot/
- UniversidadPeru. (s.f.). *MAGNO CAFE S.A.C.* Recuperado el 6 de diciembre de 2026, de https://www.universidadperu.com/empresas/magno-cafe.php

# Anexos

## Anexo A. Repositorio y ejecución

- Repositorio: https://github.com/J05U307/domina-erp
- Instrucciones de instalación, configuración y ejecución: `README.md` en la raíz del proyecto.
- Scripts de la base de datos: carpeta `database/`.
- Documentación técnica complementaria: carpeta `DOCUMENTACION/`.

## Anexo B. Usuarios de demostración

Se crean al cargar los datos de prueba. Son credenciales de prueba, no reales.

Tabla 25. Usuarios de demostración

| Usuario | Contraseña | Rol |
|---|---|---|
| (creado en la configuración inicial) | (la elegida) | Administrador |
| `alison` | `alison123` | Administrador |
| `josue` | `josue123` | Cajero |
| `luis` | `luis123` | Compras |
| `camila` | `camila123` | Almacén |
