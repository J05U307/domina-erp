# Informe Parcial del Proyecto — Semana 7

## ERP básico para Domina — Café de Especialidad

---

## 1. Carátula

| Campo | Detalle |
|---|---|
| **Título del proyecto** | ERP básico para Domina — Café de Especialidad |
| **Organización / caso** | MAGNO CAFE S.A.C. — Domina, Café de Especialidad |
| **Asignatura** | Sistemas Empresariales |
| **Institución** | _(completar)_ |
| **Docente** | _(completar)_ |
| **Integrante 1** | Cipriano Gómez Alison |
| **Integrante 2** | Cusquisiban Alcantara Josue |
| **Integrante 3** | Ibañez Araujo Luis Piero |
| **Integrante 4** | Alva Alvarez Camila Luciana |
| **Periodo** | Semana 7 — Avance parcial |
| **Fecha de entrega** | _(completar)_ |

---

## 2. Introducción

El presente informe documenta el avance del proyecto **Domina ERP**, un sistema
de planificación de recursos empresariales (ERP) básico pero funcional,
desarrollado para la cafetería de especialidad **Domina (MAGNO CAFE S.A.C.)**.

A la semana 7 el equipo ha construido la base tecnológica del sistema y cuenta
con funcionalidad operativa real en los módulos de **seguridad, catálogos,
productos y recetas e inventario**. La aplicación es de escritorio, implementada
con **Java Swing** sobre **Spring Boot** (sin servidor web), con lógica de
negocio en la capa *Service* y persistencia con **Spring Data JPA / Hibernate**
sobre **H2** (con migración prevista a **PostgreSQL**).

El documento se organiza siguiendo la estructura solicitada: contexto de la
empresa, descripción del problema, objetivos, justificación, tipo de sistema
empresarial, metodología ágil (XP), historias de usuario, diseño preliminar,
evidencias del sistema, validación y pruebas iniciales, y dificultades
encontradas. Se incluye además la trazabilidad entre lo ya implementado, lo que
está en proceso y lo pendiente, de modo que el lector pueda comprobar el avance
real y no solo la idea del proyecto.

---

## 3. Contexto de la empresa o caso seleccionado

**Empresa:** Domina — Café de Especialidad (MAGNO CAFE S.A.C.).

**Tipo de organización.** Es una pequeña empresa peruana del sector de
gastronomía dedicada a la venta de **café de especialidad** y productos
complementarios (bebidas preparadas y productos de reventa). Atiende
principalmente mediante una cafetería física con atención directa al cliente y
un punto de caja.

**Proceso que necesita mejorar.** La operación diaria del negocio:
ventas y cobros, control del consumo de insumos, control de existencias,
compras a proveedores y cierre de caja. En la actualidad estos procesos
dependen de registros manuales o de herramientas aisladas (cuadernos, hojas de
cálculo), sin integración entre áreas.

**Problema identificado.** Al no existir un sistema integrado, la información de
ventas, inventario, compras y caja no se relaciona. Esto impide conocer con
exactitud el consumo de insumos, las existencias reales, el abastecimiento
necesario y los resultados del día. El café preparado, al depender de recetas
(café, leche, etc.), es especialmente sensible a la falta de control del
inventario.

**Por qué es necesaria una solución informática.** Porque solo un sistema
integrado permite que una venta descuente automáticamente los insumos de su
receta, que una compra aumente las existencias y que la caja refleje las
operaciones, evitando el retrabajo y los errores propios del registro manual.
Un ERP básico adaptado al tamaño del negocio aporta control operativo sin
introducir la complejidad (ni el costo) de un ERP corporativo.

**Plataforma tecnológica elegida.** Aplicación de escritorio con interfaz en
**Java Swing**, lógica de negocio con **Spring** (sin servidor web), persistencia
con **Spring Data JPA e Hibernate**, base de datos **H2** durante el desarrollo y
**PostgreSQL** como base final. No se expone API HTTP en esta primera versión.

---

## 4. Descripción del problema

El problema principal que atiende la aplicación es la **falta de integración y
control de las operaciones clave de Domina**, que se manifiesta en hechos
concretos:

1. **Ventas sin respaldo de inventario.** El café de especialidad se prepara a
   partir de insumos. Sin un sistema que relacione producto → receta → insumo,
   no se sabe cuánto café o leche consume cada venta ni cuándo reabastecer.
2. **Existencias poco confiables.** El control manual no detecta a tiempo
   insumos agotados o por debajo del mínimo, provocando quiebres de stock en
   plena jornada.
3. **Compras desconectadas.** Las compras a proveedores no se reflejan
   automáticamente en el inventario, por lo que el stock registrado se aleja del
   stock físico.
4. **Pérdidas no controladas.** Mermas, desperdicios y ajustes no se registran
   de forma trazable, ocultando el origen de las diferencias de inventario.
5. **Caja sin arqueo sistemático.** La apertura y el cierre de caja no se
   calculan a partir de las operaciones reales, lo que dificulta el arqueo.

**Consecuencias.** Pérdidas económicas por desabastecimiento o sobrecompra,
decisiones tomadas con información poco confiable y dificultad para medir la
rentabilidad de la operación.

**Necesidad concreta a resolver.** Un sistema de escritorio que integre los
procesos de ventas, recetas, inventario, compras, caja y clientes, con reglas de
negocio explícitas, control de acceso por roles y persistencia consistente. En
esta primera versión el objetivo es dejar operativos los cimientos
(seguridad, configuración y catálogos) y el núcleo de productos/recetas e
inventario, que son el motor del resto del ERP.

---

## 5. Objetivos del proyecto

### 5.1. Objetivo general

Desarrollar un **ERP básico, funcional y de escritorio** para Domina — Café de
Especialidad, que integre las operaciones esenciales del negocio (ventas,
recetas, inventario, compras, caja y clientes) mediante una arquitectura por
capas, reglas de negocio centralizadas y control de acceso por roles.

### 5.2. Objetivos específicos

1. Implementar un **módulo de seguridad** con autenticación por credenciales,
   contraseñas cifradas (BCrypt) y autorización por roles
   (ADMINISTRADOR, CAJERO, COMPRAS, ALMACEN).
2. Construir los **catálogos base** (categorías de producto, unidades de medida
   y medios de pago) con operaciones de alta, edición, listado y cambio de
   estado.
3. Gestionar **insumos** y sus existencias, incluyendo la detección de insumos
   por debajo del stock mínimo.
4. Modelar **productos, variantes y recetas**, diferenciando productos
   preparados de productos de reventa y relacionando cada preparación con el
   consumo de insumos.
5. Implementar el **inventario** con registro de movimientos, mermas y ajustes,
   manteniendo la trazabilidad y evitando stock negativo.
6. Aplicar una **metodología ágil (XP)** con historias de usuario, iteraciones
   cortas, desarrollo incremental y pruebas automatizadas de la capa de negocio.
7. Establecer una arquitectura **preparada para migrar de H2 a PostgreSQL** sin
   cambios en Controller, Service ni Repository.

> **Objetivos cumplidos a la semana 7:** los puntos 1, 2, 3, 4, 5, 6 y 7
> corresponden a las etapas 0–6, ya terminadas. Los módulos de clientes,
> proveedores, compras, caja, ventas y reportes quedan como objetivos del
> siguiente tramo del proyecto.

---

## 6. Justificación de la solución propuesta

La solución se justifica por razones **operativas, técnicas y académicas**:

- **Integración real, no CRUD aislados.** El valor del sistema está en las
  relaciones entre módulos: *Producto → Receta → Consumo de insumos →
  Inventario* y *Proveedor → Compra → Entrada de inventario*. Estas relaciones ya
  están preparadas en el código (por ejemplo, la validación de recetas y la
  operación reutilizable de inventario).
- **Ajustada al tamaño del negocio.** Se excluyen deliberadamente funciones
  complejas (facturación electrónica real, múltiples sucursales, CRM avanzado,
  pronósticos) para mantener el proyecto viable y demostrable.
- **Bajo costo de infraestructura.** H2 en modo archivo no requiere servidor y
  permite operar en un solo equipo; PostgreSQL queda como evolución natural
  cuando se necesiten varias cajas simultáneas.
- **Seguridad desde el diseño.** Las contraseñas nunca se almacenan en texto
  plano (BCrypt) y la autorización se valida tanto en la interfaz como en la capa
  de negocio (`SesionUsuario.requerirRol`), de modo que no dependa solo del
  ocultamiento de botones.
- **Calidad verificable.** La lógica crítica vive en los *Service* y está
  respaldada por pruebas automatizadas (62 pruebas al cierre de la etapa 6).
- **Arquitectura mantenible y portable.** La separación UI / Controller /
  Service / Repository / Entity y el uso de JPA permiten migrar de motor de base
  de datos sin tocar la lógica.

---

## 7. Tipo de sistema empresarial relacionado

El sistema se clasifica como un **ERP (Enterprise Resource Planning) básico**
con fuerte componente de **TPS (Transaction Processing System)**.

- **TPS — Sistema de procesamiento de transacciones.** El núcleo del avance es
  transaccional: registro de movimientos de inventario (mermas, ajustes y,
  próximamente, entradas por compra y salidas por venta), actualización
  consistente de stock y control de permisos por rol. Cada operación se ejecuta
  en una transacción (`@Transactional`) para garantizar consistencia.
- **ERP.** El alcance abarca áreas funcionales integradas
  (ventas, productos/recetas, inventario, compras, proveedores, caja, clientes,
  administración y reportes), que es precisamente lo que distingue a un ERP de un
  sistema aislado.
- **Componentes administrativos.** El módulo de seguridad, usuarios y roles
  aporta la administración transversal propia de un ERP.
- **No es CRM ni SCM puros.** Tiene gestión básica de clientes y de proveedores,
  pero sin fidelización, segmentación ni planificación avanzada de la cadena de
  suministro, por lo que estos se consideran módulos de apoyo y no el eje del
  sistema.

En resumen: **ERP de pequeña escala con motor transaccional (TPS)**, orientado al
control operativo de una cafetería.

---

## 8. Metodología de desarrollo empleada (XP)

Se adoptó **Programación Extrema (XP)** por su idoneidad para equipos pequeños,
requisitos cambiantes y entregas incrementales, que es el contexto del proyecto.

### 8.1. Roles XP

| Rol XP | Quién lo asume | Función |
|---|---|---|
| **Cliente** | Domina (MAGNO CAFE S.A.C.) | Define prioridades del negocio y valida reglas (medios de pago, recetas, mermas). |
| **Coach / líder técnico** | Integrante del equipo | Cuida la arquitectura y las buenas prácticas. |
| **Programadores** | Los 4 integrantes | Implementan las historias de usuario. |
| **Tracker** | Integrante del equipo | Registra el avance por iteración (documento de estado de implementación). |

### 8.2. Prácticas XP aplicadas

| Práctica XP | Cómo se aplicó en Domina ERP |
|---|---|
| **Historias de usuario** | 15 historias con rol, necesidad, beneficio y criterios de aceptación (sección 9). |
| **Planning game / priorización** | Historias clasificadas por prioridad de negocio (alta 9–10, media 7) y riesgo (bajo/medio). |
| **Iteraciones cortas** | El trabajo se organizó en etapas/iteraciones semanales (0 a 6 terminadas). |
| **Diseño simple** | Capas claras y sin sobreingeniería: entidad → repositorio → DTO → service → controller → UI. |
| **Desarrollo incremental** | Cada iteración entrega un módulo operativo y usable. |
| **Pruebas unitarias** | Pruebas de la capa *Service* con JUnit sobre H2 en memoria (62 pruebas). |
| **Refactorización** | Ajustes continuos (por ejemplo, reemplazo controlado de detalles de receta). |
| **Integración continua / control de versiones** | Trabajo con Git y mensajes de commit convencionales (`feat`, `fix`, `test`, `docs`). |
| **Ritmo sostenible** | Historias dimensionadas por puntos estimados y repartidas entre integrantes. |

### 8.3. Iteraciones ejecutadas

| Iteración | Contenido | Historias relacionadas | Estado |
|---|---|---|---|
| Iteración 0 | Proyecto y arranque (Maven, Spring Boot, Flyway, H2). | — | Terminada |
| Iteración 1 | Base técnica compartida (excepciones, sesión, validación, menú). | — | Terminada |
| Iteración 2 | Seguridad (CU-01, CU-02). | HU-01, HU-02 | Terminada |
| Iteración 3 | Catálogos base (categorías, unidades, medios de pago). | HU-03, HU-04, HU-05 | Terminada |
| Iteración 4 | Insumos (CU-04). | HU-06, HU-07 | Terminada |
| Iteración 5 | Productos, variantes y recetas (CU-03, CU-05). | HU-08, HU-09 | Terminada |
| Iteración 6 | Inventario (CU-13, CU-14, CU-15). | HU-10 | Terminada |
| Iteraciones 7+ | Clientes, proveedores, compras, caja, ventas y reportes. | HU-11 a HU-15 | Pendiente |

### 8.4. Criterio de "terminado" por módulo

Un módulo se considera terminado cuando: las entidades validan con Hibernate
(`ddl-auto=validate`), los métodos del Controller coinciden con el contrato, las
reglas de negocio están en el *Service* con `@Transactional`, los errores usan
`NegocioException`, el rol correcto puede operar y los demás no, y la pantalla
funciona sin congelar la interfaz (operaciones en `SwingWorker`).

---

## 9. Historias de usuario

Se presentan **15 historias de usuario** alineadas al avance real del proyecto.
Las historias **HU-01 a HU-10 están implementadas** (etapas 0–6) y las
**HU-11 a HU-15 están pendientes** (siguiente tramo). Cada una incluye rol,
necesidad, beneficio, prioridad, puntos, riesgo, estado y criterios de
aceptación verificables.

### 9.1. Historias de usuario implementadas

#### HU-01 — Iniciar sesión

| Campo | Valor |
|---|---|
| **Responsable** | Ibañez Araujo Luis Piero |
| **Rol** | Todos los usuarios del sistema |
| **Prioridad** | Alta (10) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Implementada** |

**Necesidad.** Como usuario del sistema necesito iniciar sesión con mis
credenciales para acceder únicamente a las funciones de mi rol.

**Beneficio.** Controla el acceso al ERP y garantiza que ninguna operación se
realice sin identificación ni autorización.

**Criterios de aceptación**
- [ ] El sistema valida usuario y contraseña contra el hash BCrypt almacenado.
- [ ] Un usuario **inactivo** no puede iniciar sesión.
- [ ] Las credenciales incorrectas muestran un mensaje de error y no abren la aplicación.
- [ ] Tras iniciar sesión, el menú se construye según el rol del usuario.
- [ ] Existe un administrador inicial (`admin` / `admin123`) creado la primera vez que la tabla de usuarios está vacía.
- [ ] La contraseña nunca se guarda ni se muestra en texto plano.

---

#### HU-02 — Gestionar usuarios y roles

| Campo | Valor |
|---|---|
| **Responsable** | Alva Alvarez Camila Luciana |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Implementada** |

**Necesidad.** Como administrador necesito registrar, modificar, activar y
desactivar usuarios, así como administrar los roles, para mantener actualizadas
las cuentas que operan el ERP.

**Beneficio.** Permite delegar funciones por rol sin comprometer la seguridad y
sin eliminar el historial de usuarios que ya realizaron operaciones.

**Criterios de aceptación**
- [ ] Se puede crear un usuario con nombre, apellidos, identificador de acceso y rol.
- [ ] El identificador de acceso duplicado se rechaza con un mensaje claro.
- [ ] Se puede activar/desactivar un usuario sin eliminarlo.
- [ ] Se pueden listar y filtrar usuarios, con paginación.
- [ ] Se pueden listar, crear, editar y desactivar roles.
- [ ] Todas las operaciones exigen el rol ADMINISTRADOR.

---

#### HU-03 — Gestionar categorías de producto

| Campo | Valor |
|---|---|
| **Responsable** | Ibañez Araujo Luis Piero |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Implementada** |

**Necesidad.** Como administrador necesito registrar y mantener las categorías
de producto para organizar la oferta del negocio.

**Beneficio.** Ordena el catálogo y sirve de base para clasificar productos y
variantes.

**Criterios de aceptación**
- [ ] Se puede listar, crear, editar y cambiar de estado una categoría.
- [ ] El nombre es obligatorio y único; un duplicado se rechaza con mensaje claro.
- [ ] Los roles de solo consulta ven la pantalla en modo lectura (botones de escritura deshabilitados).
- [ ] La escritura está reservada al rol ADMINISTRADOR.

---

#### HU-04 — Gestionar unidades de medida

| Campo | Valor |
|---|---|
| **Responsable** | Cusquisiban Alcantara Josue |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Implementada** |

**Necesidad.** Como administrador necesito definir las unidades de medida
(gramos, mililitros, unidades, etc.) para cuantificar insumos y productos.

**Beneficio.** Garantiza que todo insumo tenga una unidad válida y permite
conversiones consistentes al comprar o consumir.

**Criterios de aceptación**
- [ ] Se puede listar, crear, editar y cambiar de estado una unidad de medida.
- [ ] El nombre es único y la magnitud debe ser válida.
- [ ] El factor base debe ser mayor que cero (`factorBase > 0`).
- [ ] Lectura permitida a ADMINISTRADOR, CAJERO, COMPRAS y ALMACEN; escritura solo a ADMINISTRADOR.

---

#### HU-05 — Gestionar medios de pago

| Campo | Valor |
|---|---|
| **Responsable** | Alva Alvarez Camila Luciana |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Implementada** |

**Necesidad.** Como administrador necesito mantener los medios de pago
(efectivo, tarjeta, Yape, etc.) para asociarlos a las ventas.

**Beneficio.** Estandariza el cobro y prepara la integración futura de ventas
con caja.

**Criterios de aceptación**
- [ ] Se puede listar, crear, editar y cambiar de estado un medio de pago.
- [ ] El nombre es único y el tipo debe ser válido.
- [ ] Lectura permitida a ADMINISTRADOR y CAJERO; escritura solo a ADMINISTRADOR.

---

#### HU-06 — Gestionar insumos

| Campo | Valor |
|---|---|
| **Responsable** | Cusquisiban Alcantara Josue |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Implementada** |

**Necesidad.** Como administrador necesito registrar y mantener los insumos
utilizados en las preparaciones, indicando su unidad de medida y stock mínimo.

**Beneficio.** Es la base del control de inventario y de las recetas; sin
insumos correctamente definidos no hay consumo ni reposición confiables.

**Criterios de aceptación**
- [ ] Un insumo se crea con **stock inicial 0**.
- [ ] El **stock no se edita** desde el formulario; solo cambia por movimientos.
- [ ] No se acepta un stock mínimo negativo.
- [ ] La unidad de medida debe existir.
- [ ] Lectura permitida a ADMINISTRADOR, COMPRAS y ALMACEN; escritura solo a ADMINISTRADOR.

---

#### HU-07 — Consultar existencias y bajo stock

| Campo | Valor |
|---|---|
| **Responsable** | Cusquisiban Alcantara Josue |
| **Rol** | Encargado de almacén / Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Implementada** |

**Necesidad.** Como encargado de almacén necesito consultar las existencias
disponibles y filtrar los insumos con bajo stock para decidir el abastecimiento.

**Beneficio.** Permite anticipar quiebres de stock y programar compras a tiempo.

**Criterios de aceptación**
- [ ] La pantalla lista los insumos con su stock actual y mínimo.
- [ ] Se puede buscar por nombre y filtrar por estado.
- [ ] El filtro "solo bajo stock" devuelve los insumos con `stock_actual <= stock_minimo`.
- [ ] El listado tiene paginación y no bloquea la interfaz.

---

#### HU-08 — Gestionar productos y variantes

| Campo | Valor |
|---|---|
| **Responsable** | Ibañez Araujo Luis Piero |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 8 |
| **Riesgo** | Medio (4) |
| **Estado** | **Implementada** |

**Necesidad.** Como administrador necesito registrar y mantener los productos
que ofrece Domina, junto con sus variantes (tamaños/presentaciones) y precios,
diferenciando productos **preparados** de productos de **reventa**.

**Beneficio.** Constituye el catálogo de venta y habilita el cálculo de totales
y el consumo de insumos por receta.

**Criterios de aceptación**
- [ ] Se puede crear un producto con nombre, categoría activa y tipo (PREPARADO o REVENTA).
- [ ] El precio debe ser mayor o igual a cero.
- [ ] El nombre de la variante es único dentro de cada producto.
- [ ] Un producto REVENTA exige que su variante esté vinculada a un insumo activo.
- [ ] Un producto PREPARADO no usa insumo de reventa.
- [ ] El tipo del producto no se puede cambiar una vez creado.
- [ ] La pantalla es maestro-detalle (producto → variantes) y no bloquea la interfaz.

---

#### HU-09 — Gestionar recetas y consumo de insumos

| Campo | Valor |
|---|---|
| **Responsable** | Ibañez Araujo Luis Piero |
| **Rol** | Administrador |
| **Prioridad** | Alta (10) |
| **Puntos** | 8 |
| **Riesgo** | Medio (5) |
| **Estado** | **Implementada** |

**Necesidad.** Como administrador necesito definir la receta de cada variante
preparada, indicando insumos y cantidades, para relacionar lo vendido con el
consumo de inventario.

**Beneficio.** Es la pieza que enlaza ventas con inventario: al confirmar una
venta, la receta permitirá descontar exactamente los insumos utilizados.

**Criterios de aceptación**
- [ ] La receta solo aplica a variantes de productos PREPARADOS.
- [ ] La receta debe tener al menos un insumo, todos activos, con cantidad mayor que cero.
- [ ] No se permiten insumos repetidos en la misma receta.
- [ ] Guardar la receta reemplaza los detalles anteriores de forma transaccional.
- [ ] Una variante preparada sin receta queda marcada como **no vendible**.

---

#### HU-10 — Registrar mermas y ajustes de inventario

| Campo | Valor |
|---|---|
| **Responsable** | Cusquisiban Alcantara Josue |
| **Rol** | Encargado de almacén / Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 8 |
| **Riesgo** | Medio (4) |
| **Estado** | **Implementada** |

**Necesidad.** Como encargado de almacén necesito registrar mermas y ajustes de
inventario, indicando insumo, cantidad y motivo, y consultar el historial de
movimientos (kardex), para mantener las existencias y la trazabilidad.

**Beneficio.** Explica las diferencias entre stock registrado y stock físico, y
evita pérdidas ocultas.

**Criterios de aceptación**
- [ ] Una merma o un ajuste de salida **no puede dejar el stock negativo** (`STOCK_INSUFICIENTE`).
- [ ] Cada operación crea un movimiento con tipo, cantidad, usuario y motivo.
- [ ] El stock se actualiza en la **misma transacción** que registra el movimiento.
- [ ] La lista de movimientos se filtra por insumo, rango de fechas y tipo.
- [ ] Registrar merma y ajuste requiere el rol ALMACEN; la consulta de movimientos admite ADMINISTRADOR y ALMACEN.

---

### 9.2. Historias de usuario pendientes

#### HU-11 — Gestionar clientes

| Campo | Valor |
|---|---|
| **Responsable** | Alva Alvarez Camila Luciana |
| **Rol** | Administrador / Cajero |
| **Prioridad** | Media (7) |
| **Puntos** | 5 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Pendiente** |

**Necesidad.** Como cajero/administrador necesito registrar, modificar y
consultar clientes para asociarlos opcionalmente a las ventas.

**Beneficio.** Permite identificar al cliente cuando corresponda y conservar su
historial de compras, sin obligar a registrarlo en todas las ventas.

**Criterios de aceptación** _(previstos)_
- [ ] Un cliente de tipo PERSONA exige nombres y apellidos; uno de tipo EMPRESA exige razón social.
- [ ] El número de documento es opcional, pero único cuando existe.
- [ ] Se puede buscar por nombre o documento.
- [ ] Una venta puede realizarse sin cliente registrado.

---

#### HU-12 — Gestionar proveedores

| Campo | Valor |
|---|---|
| **Responsable** | Cusquisiban Alcantara Josue |
| **Rol** | Administrador / Encargado de compras |
| **Prioridad** | Media (7) |
| **Puntos** | 5 |
| **Riesgo** | Bajo (2) |
| **Estado** | **Pendiente** |

**Necesidad.** Como encargado de compras necesito registrar y mantener los datos
de los proveedores y consultar las compras asociadas a cada uno.

**Beneficio.** Mantiene organizada la información de abastecimiento y habilita el
registro de compras.

**Criterios de aceptación** _(previstos)_
- [ ] Se puede registrar, editar, listar y desactivar proveedores.
- [ ] Un proveedor de tipo PERSONA/EMPRESA valida los campos obligatorios según el tipo.
- [ ] El documento es opcional, pero único cuando existe.
- [ ] Se puede consultar las compras de un proveedor.

---

#### HU-13 — Registrar compras de insumos

| Campo | Valor |
|---|---|
| **Responsable** | Cusquisiban Alcantara Josue |
| **Rol** | Encargado de compras |
| **Prioridad** | Alta (9) |
| **Puntos** | 8 |
| **Riesgo** | Medio (4) |
| **Estado** | **Pendiente** |

**Necesidad.** Como encargado de compras necesito registrar las compras
realizadas a un proveedor, con insumos, cantidades y costos, para actualizar el
abastecimiento y el inventario.

**Beneficio.** Al confirmar la compra, el inventario se incrementa
automáticamente, cerrando el ciclo *Proveedor → Compra → Inventario*.

**Criterios de aceptación** _(previstos)_
- [ ] Una compra debe tener al menos un insumo y un proveedor registrado.
- [ ] El total y la cantidad base los calcula el **Service**, no la interfaz.
- [ ] Unidades de magnitud incompatible se rechazan con `UNIDAD_INCOMPATIBLE`.
- [ ] Al confirmar, la compra pasa a CONFIRMADA y genera la entrada de inventario en una sola transacción.
- [ ] Una compra confirmada no se puede editar.

---

#### HU-14 — Apertura y cierre de caja

| Campo | Valor |
|---|---|
| **Responsable** | Alva Alvarez Camila Luciana |
| **Rol** | Cajero |
| **Prioridad** | Alta (9) |
| **Puntos** | 8 |
| **Riesgo** | Medio (4) |
| **Estado** | **Pendiente** |

**Necesidad.** Como cajero necesito abrir una sesión de caja con un monto
inicial, registrar movimientos y realizar el cierre con el monto contado, para
controlar la jornada.

**Beneficio.** Permite el arqueo y la conciliación del efectivo al final del día.

**Criterios de aceptación** _(previstos)_
- [ ] No se puede abrir una segunda sesión si ya existe una abierta (`CAJA_YA_ABIERTA`); la base de datos también lo impide.
- [ ] Al cerrar, el sistema calcula el monto esperado y la diferencia con el monto contado.
- [ ] Los pagos de ventas no se duplican como movimientos manuales.

---

#### HU-15 — Registrar venta, cálculo de total y pago

| Campo | Valor |
|---|---|
| **Responsable** | Cipriano Gómez Alison |
| **Rol** | Cajero |
| **Prioridad** | Alta (10) |
| **Puntos** | 13 |
| **Riesgo** | Alto (5) |
| **Estado** | **Pendiente** |

**Necesidad.** Como cajero necesito registrar una venta seleccionando
productos/variantes y cantidades, con cálculo automático del total y registro del
pago, para concretar la operación y descontar los insumos correspondientes.

**Beneficio.** Es la operación central del negocio e integra ventas, recetas,
inventario y caja.

**Criterios de aceptación** _(previstos)_
- [ ] El total se calcula en el sistema a partir de precios vigentes y cantidades.
- [ ] Confirmar la venta exige una sesión de caja abierta (`CAJA_CERRADA` en caso contrario).
- [ ] Una venta con producto preparado descuenta los insumos de su receta; una venta de reventa descuenta su insumo asociado.
- [ ] Con stock insuficiente se rechaza con `STOCK_INSUFICIENTE` y el detalle (insumo, requerido, disponible) sin cambiar nada.
- [ ] La suma de pagos debe igualar el total; el vuelto se calcula en el Service.
- [ ] Una venta confirmada es inmutable y, ante un fallo, no quedan cambios parciales (rollback).

---

### 9.3. Resumen de historias y trazabilidad

| HU | Título | Prioridad | Estado | Módulo |
|---|---|---|---|---|
| HU-01 | Iniciar sesión | Alta | Implementada | Seguridad |
| HU-02 | Gestionar usuarios y roles | Alta | Implementada | Seguridad |
| HU-03 | Gestionar categorías de producto | Media | Implementada | Catálogo |
| HU-04 | Gestionar unidades de medida | Media | Implementada | Inventario/Catálogo |
| HU-05 | Gestionar medios de pago | Media | Implementada | Configuración |
| HU-06 | Gestionar insumos | Alta | Implementada | Inventario |
| HU-07 | Consultar existencias y bajo stock | Alta | Implementada | Inventario |
| HU-08 | Gestionar productos y variantes | Alta | Implementada | Catálogo |
| HU-09 | Gestionar recetas y consumo de insumos | Alta | Implementada | Catálogo |
| HU-10 | Registrar mermas y ajustes de inventario | Alta | Implementada | Inventario |
| HU-11 | Gestionar clientes | Media | Pendiente | Clientes |
| HU-12 | Gestionar proveedores | Media | Pendiente | Compras |
| HU-13 | Registrar compras de insumos | Alta | Pendiente | Compras |
| HU-14 | Apertura y cierre de caja | Alta | Pendiente | Caja |
| HU-15 | Registrar venta, cálculo de total y pago | Alta | Pendiente | Ventas |

**Backlog adicional pendiente:** reporte de ventas (CU-17), reporte de inventario
(CU-18) y consulta/historial de ventas (CU-08), previstos para las iteraciones de
reportes.

---

## 10. Diseño preliminar del sistema

### 10.1. Arquitectura por capas

Aplicación de escritorio de un solo proceso, organizada en capas con separación
estricta de responsabilidades:

```text
┌──────────────────────────┐
│       Swing / UI         │   Ventanas, formularios, tablas (solo DTO)
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│        Controller        │   Delega al Service (sin reglas)
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│          Service         │   Reglas · @Transactional · permisos por rol
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│        Repository        │   Spring Data JPA
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│     JPA / Hibernate      │   Entidades
└────────────┬─────────────┘
             ↓
       ┌─────┴─────┐
       ↓           ↓
      H2       PostgreSQL
   (inicial)     (final)
```

Decisiones de diseño principales:
- Spring Boot solo como contenedor de inyección, configuración y transacciones
  (sin servidor web, sin API REST, sin JSON/JWT).
- La UI **nunca** accede a repositorios ni a entidades; solo usa DTO.
- `@Transactional` exclusivamente en la capa *Service*; las consultas usan
  `readOnly = true`.
- Un único conjunto de Controller/Service/Repository sirve para H2 y para
  PostgreSQL.

### 10.2. Estructura de paquetes (por módulo y por capa)

```text
com.domina.erp
├── DominaErpApplication
├── seguridad    (controller, dto, entity, repository, service)
├── catalogo     (categorías, productos, variantes, recetas)
├── inventario   (unidades, insumos, movimientos)
├── configuracion
├── ui
│   ├── comun    (login, ventana principal, menú, temas)
│   ├── seguridad, catalogo, inventario, configuracion
├── shared
│   ├── config, exception, session, dto, validation
```

### 10.3. Módulos y pantallas

La ventana principal (`VentanaPrincipal`) es un sidebar con módulos en acordeón
cuya visibilidad depende del rol del usuario. Pantallas implementadas hasta la
fecha:

| Módulo | Pantalla | Clase principal | Roles |
|---|---|---|---|
| Seguridad | Login | `VentanaLogin` | Todos |
| Seguridad | Usuarios | `VentanaUsuarios` | Administrador |
| Seguridad | Roles | `VentanaRoles` | Administrador |
| Catálogo | Categorías | `VentanaCategorias` | Admin, Cajero, Compras, Almacén |
| Catálogo | Productos y Variantes | `VentanaProductos` | Admin, Cajero |
| Catálogo | Recetas | `VentanaRecetas` | Administrador |
| Inventario | Insumos | `VentanaInsumos` | Admin, Compras, Almacén |
| Inventario | Unidades de Medida | `VentanaUnidadesMedida` | Admin, Cajero, Compras, Almacén |
| Inventario | Movimientos (kardex) | `VentanaMovimientos` | Admin, Almacén |
| Inventario | Mermas y Ajustes | `VentanaMermasAjustes` | Admin, Almacén |
| Configuración | Medios de Pago | `VentanaMediosPago` | Admin, Cajero |

Las pantallas de solo consulta abren en **modo lectura** (botones de escritura
deshabilitados) según la matriz de permisos.

### 10.4. Modelo de datos

El esquema relacional consta de **21 tablas**, creadas mediante migración Flyway
(`V1__esquema_inicial.sql`). Entidades principales por área:

- **Seguridad:** `rol`, `usuario`.
- **Catálogo:** `categoria_producto`, `producto`, `variante_producto`, `receta`, `detalle_receta`.
- **Inventario:** `unidad_medida`, `insumo`, `movimiento_inventario`.
- **Compras:** `proveedor`, `compra`, `detalle_compra`.
- **Caja:** `caja`, `sesion_caja`, `movimiento_caja`.
- **Ventas:** `venta`, `detalle_venta`, `medio_pago`, `pago`.
- **Clientes:** `cliente`.

Relaciones conceptuales clave:

```text
Rol 1 ── N Usuario
Categoría 1 ── N Producto
Producto 1 ── N VarianteProducto
VarianteProducto 1 ── 0..1 Receta ── N DetalleReceta N ── 1 Insumo
Insumo 1 ── N MovimientoInventario
Proveedor 1 ── N Compra ── N DetalleCompra N ── 1 Insumo
Cliente 1 ── N Venta ── N DetalleVenta N ── 1 VarianteProducto
Venta 1 ── N Pago N ── 1 MedioPago
Usuario 1 ── N SesionCaja ── N MovimientoCaja
```

Restricciones relevantes ya implementadas: stock mínimo no negativo, precio ≥ 0,
factor de unidad > 0, unicidad de nombres en catálogos, y nombres de variante
únicos por producto.

### 10.5. Seguridad y control de acceso

- Autenticación validando usuario activo y contraseña con **BCrypt**.
- Sesión en memoria (`SesionUsuario`) con métodos `requerirSesion` y
  `requerirRol` (autorización estricta, sin superusuario).
- Cuatro roles: **ADMINISTRADOR, CAJERO, COMPRAS, ALMACEN**.
- Menú y botones se construyen según el rol, y además el *Service* valida el rol
  en cada operación.

### 10.6. Modelado de la integración (diseño conceptual)

El diseño anticipa las tres cadenas de integración del ERP:

```text
Venta:   Producto → Venta → Pago → Caja
         Producto → Receta → Consumo de insumos → Inventario

Compra:  Proveedor → Compra → Insumos → Entrada de inventario

Cliente: Cliente (opcional) → Venta → Historial de operaciones
```

Las dos primeras ya cuentan con sus entidades y con la operación reutilizable de
inventario (`InventarioService.registrarMovimiento`), que será invocada por las
compras y las ventas en las etapas siguientes.

---

## 11. Evidencias del sistema

> **Nota de uso:** en cada recuadro, reemplace el texto por la captura de pantalla
> correspondiente. Se indica qué debe mostrar cada imagen y con qué rol conviene
> tomarla para que sirva como evidencia.

### 11.1. Evidencia 1 — Autenticación y control por roles

> **[ESPACIO PARA CAPTURA — Ventana de inicio de sesión (`VentanaLogin`)]**
> *Descripción:* pantalla de login del sistema. Capturar con credenciales
> incorrectas (mensaje de error) y con el administrador (`admin` / `admin123`).
> Evidencia de: HU-01.

> **[ESPACIO PARA CAPTURA — Menú por rol]**
> *Descripción:* comparación lado a lado del sidebar al ingresar como
> ADMINISTRADOR y como ALMACEN, mostrando que solo aparecen los módulos
> permitidos. Evidencia de: HU-01, HU-02.

### 11.2. Evidencia 2 — Gestión de usuarios y roles

> **[ESPACIO PARA CAPTURA — `VentanaUsuarios`]**
> *Descripción:* listado de usuarios con filtros, paginación y botones de alta,
> edición y cambio de estado. Evidencia de: HU-02.

> **[ESPACIO PARA CAPTURA — `VentanaRoles`]**
> *Descripción:* listado de roles y formulario de creación/edición. Evidencia de:
> HU-02.

### 11.3. Evidencia 3 — Catálogos base

> **[ESPACIO PARA CAPTURA — `VentanaCategorias`]**
> *Descripción:* CRUD de categorías y mensaje de rechazo por nombre duplicado.
> Evidencia de: HU-03.

> **[ESPACIO PARA CAPTURA — `VentanaUnidadesMedida`]**
> *Descripción:* unidades de medida con su magnitud y factor base; intento de
> guardar con `factorBase = 0` rechazado. Evidencia de: HU-04.

> **[ESPACIO PARA CAPTURA — `VentanaMediosPago`]**
> *Descripción:* medios de pago registrados y formulario. Evidencia de: HU-05.

### 11.4. Evidencia 4 — Insumos e inventario

> **[ESPACIO PARA CAPTURA — `VentanaInsumos` con filtro "solo bajo stock"]**
> *Descripción:* listado de insumos mostrando stock actual y mínimo, con el filtro
> de bajo stock activado. Evidencia de: HU-06, HU-07.

> **[ESPACIO PARA CAPTURA — `VentanaMermasAjustes`]**
> *Descripción:* diálogo de registro de merma/ajuste con insumo, cantidad y
> motivo; intento de salida que dejaría stock negativo rechazado. Evidencia de:
> HU-10.

> **[ESPACIO PARA CAPTURA — `VentanaMovimientos` (kardex)]**
> *Descripción:* historial de movimientos filtrado por insumo, rango de fechas y
> tipo. Evidencia de: HU-10.

### 11.5. Evidencia 5 — Productos, variantes y recetas

> **[ESPACIO PARA CAPTURA — `VentanaProductos` (maestro-detalle)]**
> *Descripción:* producto seleccionado con su lista de variantes; producto
> PREPARADO y producto de REVENTA. Evidencia de: HU-08.

> **[ESPACIO PARA CAPTURA — `VentanaRecetas`]**
> *Descripción:* receta de una variante preparada con varios insumos y
> cantidades; intento de receta con insumo repetido o inactivo rechazado.
> Evidencia de: HU-09.

### 11.6. Evidencia 6 — Base de datos y arquitectura

> **[ESPACIO PARA CAPTURA — Consola/visor de la base de datos H2 o PostgreSQL]**
> *Descripción:* listado de las 21 tablas del esquema (`V1__esquema_inicial.sql`)
> y de los datos base (roles, unidades, medios de pago). Evidencia de: diseño
> preliminar (sección 10.4).

> **[ESPACIO PARA CAPTURA — Consola de pruebas (`mvnw test`)]**
> *Descripción:* salida de la suite con **62 pruebas, 0 fallos, 0 errores**.
> Evidencia de: validación y pruebas (sección 12).

### 11.7. Estructura del proyecto (referencia de código)

Rutas de referencia para sustentar el avance en el código fuente:

- Seguridad: `src/main/java/com/domina/erp/seguridad/`
- Catálogo (productos, variantes, recetas): `src/main/java/com/domina/erp/catalogo/`
- Inventario (insumos, unidades, movimientos): `src/main/java/com/domina/erp/inventario/`
- Configuración (medios de pago): `src/main/java/com/domina/erp/configuracion/`
- Interfaz Swing: `src/main/java/com/domina/erp/ui/`
- Esquema de base de datos: `src/main/resources/db/migration/h2/V1__esquema_inicial.sql`
- Pruebas: `src/test/java/com/domina/erp/`

---

## 12. Validación y pruebas iniciales

La validación se realizó a dos niveles: **manual sobre la interfaz** y
**automatizada sobre la capa de negocio**.

### 12.1. Pruebas automatizadas (JUnit + H2 en memoria)

Las pruebas cubren la capa *Service*, que concentra las reglas de negocio y las
transacciones. Al cierre de la etapa 6 el proyecto cuenta con **62 pruebas, con
0 fallos y 0 errores**.

| Clase de prueba | Pruebas | Qué valida |
|---|---:|---|
| `AuthServiceTest` | 4 | Login, usuario inactivo, cierre de sesión, usuario actual |
| `UsuarioServiceTest` | 5 | Alta, duplicado, estado, filtros, permisos |
| `RolServiceTest` | 3 | CRUD de roles y permisos |
| `CategoriaServiceTest` | 4 | Nombre único, estado, modo lectura |
| `UnidadMedidaServiceTest` | 4 | `factorBase > 0`, magnitud válida, nombre único |
| `MedioPagoServiceTest` | 3 | Nombre único, tipo válido, permisos |
| `InsumoServiceTest` | 6 | Stock inicial 0, stock no editable, bajo stock, permisos |
| `ProductoServiceTest` | 6 | Precio ≥ 0, reventa con insumo, variante única |
| `RecetaServiceTest` | 6 | Insumos repetidos/inactivos/cantidad ≤ 0, reemplazo transaccional |
| `InventarioServiceTest` | 9 | Merma, ajuste, stock negativo, filtros por fecha/tipo |
| `NegocioExceptionTest` | 4 | Jerarquía y códigos de error |
| `SesionUsuarioTest` | 3 | `requerirSesion` y `requerirRol` |
| `ValidadorTest` | 3 | Validación de Request DTO |
| `DialogosTest` / `DominaErpApplicationTests` | 2 | Utilidades y arranque |
| **Total** | **62** | |

### 12.2. Criterios de terminado verificados

- Login con el administrador inicial y rechazo de usuario inactivo.
- Contraseña almacenada únicamente como hash BCrypt.
- CRUD completo de categorías, unidades de medida, medios de pago, insumos,
  productos, variantes y recetas.
- Un insumo se crea con stock 0 y el stock no se edita desde el formulario.
- El filtro de bajo stock devuelve los insumos correctos.
- Una merma o un ajuste de salida no deja stock negativo.
- Cada movimiento actualiza el stock en la misma transacción y registra usuario
  y motivo.
- Los permisos por rol se respetan en la UI y en el Service.

### 12.3. Recorrido de prueba manual sugerido

```text
1. Iniciar sesión como admin.
2. Crear un usuario CAJERO y un usuario ALMACEN; ingresar con cada uno y
   comprobar el menú reducido.
3. Crear categoría, unidad de medida, insumo y producto con variantes.
4. Definir la receta de una variante preparada.
5. Verificar el insumo en el listado con el filtro de bajo stock.
6. Registrar una merma y un ajuste; revisar el kardex.
7. Intentar una salida que dejaría stock negativo (debe rechazarse).
```

---

## 13. Dificultades encontradas

1. **Definición del alcance.** Riesgo de sobredimensionar el ERP. Se resolvió
   aplicando criterios de simplificación (operaciones automáticas no son casos de
   uso, clientes opcionales, sin procesos de aprobación complejos).
2. **Ejecución del esquema de base de datos.** Con `ddl-auto=validate` la
   estructura debe existir antes de que Hibernate valide, y H2 en modo archivo
   conserva datos. Se optó por **Flyway** con migración por perfil.
3. **Diferencias entre H2 y PostgreSQL.** La regla de *una sola sesión de caja
   abierta* se implementa distinto en cada motor (índice único parcial en
   PostgreSQL, columna generada con índice único en H2). Se resolvió a nivel de
   script, sin afectar el código Java.
4. **Un rol por usuario.** El modelo V1 asigna un solo rol por usuario
   (`usuario.id_rol`); se documentó como decisión y se dejó la puerta abierta a
   roles compuestos en una versión futura.
5. **Relación venta–caja y “monto esperado”.** La fórmula exacta del monto
   esperado en el cierre de caja depende de información de la empresa y quedó
   pendiente de validar antes de la etapa de caja.
6. **Manejo de recetas al editar.** El reemplazo de detalles chocaba con la
   restricción de unicidad `UNIQUE(id_receta, id_insumo)`; se corrigió
   vaciando los detalles con `flush` previo dentro de la transacción.
7. **UI Swing y pruebas.** Abrir ventanas en el entorno de pruebas headless
   rompía los tests; se resolvió declarando las ventanas como beans `@Lazy` y
   ejecutando las operaciones largas con `SwingWorker`.
8. **Reglas de negocio dispersas.** Riesgo de que la seguridad dependiera solo
   de la interfaz; se centralizó la validación de permisos en el *Service* con
   `SesionUsuario.requerirRol`.
9. **Pendientes con el cliente.** Aspectos operativos (medios de pago reales,
   procedimiento de arqueo, recetas estandarizadas, manejo de mermas y
   recepción de compras) requieren validación directa con Domina y condicionan
   las etapas siguientes.

---

## Anexos

### A. Documentación de diseño del proyecto

- `1_alcance_actores_casos_uso_domina_erp.md` — alcance, actores y 18 casos de uso.
- `2_diagrama_casos_uso_domina_erp.md` — diagrama general de casos de uso.
- `3_especificacion_casos_uso_domina_erp.md` — flujos y reglas de negocio (RN-01 a RN-35).
- `4_modelo_conceptual_domina_erp.md`, `5_modelo_logico_domina_erp.md`, `6_modelo_fisico_domina_erp.md`.
- `7_contrato_controladores_servicios_v1_domina_erp.md`.
- `8_arquitectura_proyecto_domina_erp.md`.
- `9_orden_implementacion_domina_erp.md`.
- `10_estado_implementacion.md` — avance real por etapa.
- `11_estructura_menus.md` — módulos, páginas y menú por rol.

### B. Datos base del sistema

- Administrador inicial: `admin` / `admin123` (contraseña encriptada con BCrypt).
- Roles: ADMINISTRADOR, CAJERO, COMPRAS, ALMACEN.
- Datos iniciales: 4 roles, 5 unidades de medida, 1 caja y 4 medios de pago.
- 21 tablas creadas por Flyway (`V1__esquema_inicial.sql`).

### C. Glosario breve

- **ERP:** sistema integrado de planificación de recursos empresariales.
- **TPS:** sistema de procesamiento de transacciones.
- **Kardex:** historial de movimientos de un insumo.
- **Merma:** pérdida o desperdicio de un insumo.
- **BCrypt:** algoritmo de hash para contraseñas.
- **Flyway:** herramienta de versionado de la base de datos.
