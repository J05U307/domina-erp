# Historias de usuario — Semana 10

**Total: 30 historias de usuario.**

Este documento define **30 historias de usuario** distribuidas en **3 módulos**
del sistema Domina ERP:

| Módulo | Historias | Códigos |
|---|---:|---|
| Seguridad | 10 | SEG-01 a SEG-10 |
| Catálogo | 10 | CAT-01 a CAT-10 |
| Inventario | 10 | INV-01 a INV-10 |
| **Total** | **30** | |

Las historias se basan en las entidades, reglas de negocio y pantallas que ya
existen en el sistema. Los roles considerados son:

- **ADMINISTRADOR:** acceso total.
- **CAJERO:** consulta de catálogo y operación de venta.
- **COMPRAS:** abastecimiento y consulta de inventario.
- **ALMACEN:** control de existencias y movimientos.

---

# 1. Módulo Seguridad

## SEG-01 — Iniciar sesión en el sistema

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Todos los usuarios |
| **Prioridad** | Alta (10) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como usuario necesito iniciar sesión con mi nombre de usuario y
contraseña para acceder únicamente a las funciones de mi rol.

**Beneficio.** Controla el acceso al ERP y garantiza que ninguna operación se
ejecute sin identificación.

**Criterios de aceptación**
- [ ] El sistema valida el usuario y la contraseña contra el hash BCrypt almacenado.
- [ ] Un usuario con estado INACTIVO no puede iniciar sesión.
- [ ] Credenciales incorrectas muestran un mensaje de error y no abren la aplicación.
- [ ] Tras el inicio de sesión se abre la ventana principal con el menú del rol.
- [ ] La contraseña nunca se muestra ni se almacena en texto plano.

---

## SEG-02 — Restringir el acceso según el rol

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Todos los usuarios |
| **Prioridad** | Alta (10) |
| **Puntos** | 5 |
| **Riesgo** | Medio (4) |
| **Estado** | Implementada |

**Necesidad.** Como usuario necesito ver solo las páginas y acciones permitidas
para mi rol, para evitar operar funciones que no me corresponden.

**Beneficio.** Separa responsabilidades y protege la información sensible del
negocio.

**Criterios de aceptación**
- [ ] El menú se construye con las páginas permitidas para el rol del usuario.
- [ ] Una página sin permiso no se muestra en el menú.
- [ ] El servicio rechaza la operación si el rol no está autorizado.
- [ ] ADMINISTRADOR accede a todas las páginas del sistema.
- [ ] CAJERO, COMPRAS y ALMACEN solo acceden a sus páginas asignadas.

---

## SEG-03 — Registrar usuarios

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito registrar nuevos usuarios con sus
datos personales, identificador de acceso y rol, para incorporar al personal que
operará el ERP.

**Beneficio.** Permite delegar funciones sin compartir una cuenta común.

**Criterios de aceptación**
- [ ] Se registra nombres, apellidos, nombre de usuario, contraseña y rol.
- [ ] El nombre de usuario es obligatorio y único.
- [ ] Un nombre de usuario duplicado se rechaza con un mensaje claro.
- [ ] La contraseña se guarda cifrada con BCrypt.
- [ ] El rol asignado debe existir y estar ACTIVO.

---

## SEG-04 — Editar datos de usuarios

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito actualizar los nombres, apellidos y
rol de un usuario, para mantener sus datos correctos cuando cambie de puesto o
corrija información.

**Beneficio.** Conserva actualizada la información del personal sin crear cuentas
nuevas.

**Criterios de aceptación**
- [ ] Se pueden modificar nombres, apellidos y rol del usuario.
- [ ] El nombre de usuario no se modifica desde la edición.
- [ ] El rol seleccionado debe estar ACTIVO.
- [ ] Los cambios se reflejan en el listado de usuarios.
- [ ] Solo ADMINISTRADOR puede editar usuarios.

---

## SEG-05 — Activar y desactivar usuarios

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito activar o desactivar usuarios sin
eliminarlos, para retirar el acceso a personal que ya no opera sin perder su
historial.

**Beneficio.** Protege el acceso al sistema y conserva la trazabilidad de las
operaciones realizadas por cada usuario.

**Criterios de aceptación**
- [ ] Se puede cambiar el estado de un usuario entre ACTIVO e INACTIVO.
- [ ] Un usuario INACTIVO no puede iniciar sesión.
- [ ] El administrador no puede desactivar su propio usuario.
- [ ] El usuario desactivado se conserva en la base de datos.
- [ ] El cambio de estado queda visible en el listado.

---

## SEG-06 — Consultar y filtrar usuarios

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito listar, buscar y filtrar usuarios por
nombre o estado, con paginación, para ubicar rápidamente una cuenta.

**Beneficio.** Facilita la gestión de un número creciente de usuarios sin
bloquear la interfaz.

**Criterios de aceptación**
- [ ] El listado muestra nombres, apellidos, usuario, rol y estado.
- [ ] Se puede buscar por nombre, apellidos o nombre de usuario.
- [ ] Se puede filtrar por estado ACTIVO o INACTIVO.
- [ ] El listado usa paginación.
- [ ] La consulta no bloquea la interfaz.

---

## SEG-07 — Crear roles

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito crear roles con nombre y descripción,
para agrupar las funciones que puede realizar un tipo de usuario.

**Beneficio.** Ordena los permisos y permite adaptar el sistema a nuevos puestos
de trabajo.

**Criterios de aceptación**
- [ ] Se registra el nombre y una descripción opcional del rol.
- [ ] El nombre del rol es obligatorio y único.
- [ ] Un nombre duplicado se rechaza con un mensaje claro.
- [ ] El rol se crea con estado ACTIVO.
- [ ] Solo ADMINISTRADOR puede crear roles.

---

## SEG-08 — Editar roles

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Administrador |
| **Prioridad** | Baja (5) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito actualizar el nombre y la descripción
de un rol, para mantener clara su función dentro del sistema.

**Beneficio.** Evita roles con nombres ambiguos o desactualizados.

**Criterios de aceptación**
- [ ] Se pueden modificar el nombre y la descripción del rol.
- [ ] El nuevo nombre no puede coincidir con otro rol existente.
- [ ] Los usuarios asociados conservan el rol editado.
- [ ] El cambio se refleja en el listado de roles.
- [ ] Solo ADMINISTRADOR puede editar roles.

---

## SEG-09 — Activar y desactivar roles

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito activar o desactivar roles, para
impedir que se asignen roles obsoletos sin eliminar la información asociada.

**Beneficio.** Mantiene ordenada la administración de permisos y evita
asignaciones incorrectas.

**Criterios de aceptación**
- [ ] Se puede cambiar el estado de un rol entre ACTIVO e INACTIVO.
- [ ] Un rol INACTIVO no se puede asignar a un usuario nuevo.
- [ ] Los usuarios que ya tienen el rol no pierden su cuenta.
- [ ] El estado se muestra en el listado de roles.
- [ ] Solo ADMINISTRADOR puede cambiar el estado de un rol.

---

## SEG-10 — Cambiar la contraseña de un usuario

| Campo | Valor |
|---|---|
| **Módulo** | Seguridad |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito asignar una nueva contraseña a un
usuario, para restablecer su acceso cuando la olvide o cuando sea necesario por
seguridad.

**Beneficio.** Evita que el usuario quede bloqueado y mantiene sus credenciales
bajo control.

**Criterios de aceptación**
- [ ] La nueva contraseña debe tener entre 6 y 100 caracteres.
- [ ] La contraseña se almacena cifrada con BCrypt.
- [ ] El cambio aplica al usuario seleccionado.
- [ ] La contraseña anterior deja de funcionar de inmediato.
- [ ] Solo ADMINISTRADOR puede cambiar la contraseña de otro usuario.

---

# 2. Módulo Catálogo

## CAT-01 — Registrar y editar categorías de producto

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito registrar y editar categorías, para
organizar los productos que ofrece Domina.

**Beneficio.** Ordena el catálogo y facilita la búsqueda de productos por tipo.

**Criterios de aceptación**
- [ ] Se registra el nombre y una descripción opcional de la categoría.
- [ ] El nombre es obligatorio y único.
- [ ] Se puede editar el nombre y la descripción.
- [ ] Los roles de consulta ven la pantalla en modo lectura.
- [ ] Solo ADMINISTRADOR puede crear o editar categorías.

---

## CAT-02 — Activar y desactivar categorías

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Baja (5) |
| **Puntos** | 2 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito activar o desactivar categorías, para
retirar del catálogo aquellas que ya no se usan sin eliminarlas.

**Beneficio.** Evita que se asignen productos a categorías obsoletas y conserva
el historial.

**Criterios de aceptación**
- [ ] Se puede cambiar el estado de una categoría entre ACTIVO e INACTIVO.
- [ ] Una categoría INACTIVA no se ofrece al crear un producto.
- [ ] Los productos existentes conservan su categoría.
- [ ] El estado se muestra en el listado de categorías.
- [ ] Solo ADMINISTRADOR puede cambiar el estado.

---

## CAT-03 — Registrar productos preparados y de reventa

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito registrar productos indicando nombre,
categoría y tipo (PREPARADO o REVENTA), para construir el catálogo de venta.

**Beneficio.** Distingue los productos elaborados de los que solo se revenden y
prepara las reglas de inventario de cada tipo.

**Criterios de aceptación**
- [ ] Se registra nombre, descripción, categoría y tipo de producto.
- [ ] La categoría seleccionada debe estar ACTIVA.
- [ ] El tipo de producto solo puede ser PREPARADO o REVENTA.
- [ ] El producto se crea con estado ACTIVO.
- [ ] Solo ADMINISTRADOR puede registrar productos.

---

## CAT-04 — Editar productos sin cambiar su tipo

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito actualizar el nombre, la descripción y
la categoría de un producto, sin cambiar su tipo, para corregir o reclasificar
el catálogo sin romper sus reglas.

**Beneficio.** Mantiene la coherencia entre productos, variantes y recetas ya
configuradas.

**Criterios de aceptación**
- [ ] Se pueden modificar nombre, descripción y categoría.
- [ ] El tipo de producto no se puede cambiar una vez creado.
- [ ] La nueva categoría debe estar ACTIVA.
- [ ] Los cambios se reflejan en el listado de productos.
- [ ] Solo ADMINISTRADOR puede editar productos.

---

## CAT-05 — Activar y desactivar productos

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 2 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito activar o desactivar productos, para
retirarlos de la venta sin eliminar sus variantes ni recetas.

**Beneficio.** Conserva el historial del producto y permite reactivarlo cuando
vuelva a ofrecerse.

**Criterios de aceptación**
- [ ] Se puede cambiar el estado de un producto entre ACTIVO e INACTIVO.
- [ ] Un producto INACTIVO no se ofrece para la venta.
- [ ] Sus variantes y recetas se conservan.
- [ ] El estado se muestra en el listado de productos.
- [ ] Solo ADMINISTRADOR puede cambiar el estado.

---

## CAT-06 — Buscar y filtrar productos

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador / Cajero |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como usuario del catálogo necesito buscar productos por nombre y
filtrarlos por estado, categoría y tipo, para encontrar rápidamente lo que
necesito.

**Beneficio.** Agiliza la consulta del catálogo y reduce errores al seleccionar
productos.

**Criterios de aceptación**
- [ ] Se puede buscar por nombre del producto.
- [ ] Se puede filtrar por estado, categoría y tipo de producto.
- [ ] El listado muestra nombre, categoría, tipo y estado.
- [ ] El listado usa paginación.
- [ ] La consulta está disponible para ADMINISTRADOR y CAJERO.

---

## CAT-07 — Gestionar variantes y precios

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Medio (4) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito registrar variantes de un producto
con su nombre y precio, para ofrecer diferentes tamaños o presentaciones.

**Beneficio.** Permite vender un mismo producto en distintas presentaciones sin
duplicar el producto principal.

**Criterios de aceptación**
- [ ] Cada variante pertenece a un producto existente.
- [ ] El nombre de la variante es único dentro del producto.
- [ ] El precio debe ser mayor o igual a cero.
- [ ] Se puede editar el nombre y el precio de la variante.
- [ ] Solo ADMINISTRADOR puede gestionar variantes.

---

## CAT-08 — Asociar insumo de reventa a una variante

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Medio (4) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito asociar un insumo activo a la variante
de un producto de REVENTA, para descontar del inventario lo que se vende.

**Beneficio.** Vincula la venta de productos de reventa con el inventario y evita
diferencias de stock.

**Criterios de aceptación**
- [ ] Un producto de tipo REVENTA exige un insumo asociado en su variante.
- [ ] El insumo asociado debe estar ACTIVO.
- [ ] Un producto PREPARADO no permite insumo de reventa.
- [ ] La asociación se puede actualizar mientras el insumo esté activo.
- [ ] Solo ADMINISTRADOR puede definir la asociación.

---

## CAT-09 — Definir la receta de una variante preparada

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Alta (10) |
| **Puntos** | 8 |
| **Riesgo** | Medio (5) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito definir la receta de cada variante
preparada indicando insumos y cantidades, para relacionar la venta con el
consumo de inventario.

**Beneficio.** Permite descontar con exactitud los insumos utilizados y calcular
el costo real de cada preparación.

**Criterios de aceptación**
- [ ] La receta solo aplica a variantes de productos PREPARADOS.
- [ ] La receta debe tener al menos un insumo.
- [ ] Todos los insumos deben estar ACTIVOS y con cantidad mayor que cero.
- [ ] No se permite repetir un insumo en la misma receta.
- [ ] Guardar la receta reemplaza los detalles anteriores de forma transaccional.

---

## CAT-10 — Consultar la receta y el estado vendible de una variante

| Campo | Valor |
|---|---|
| **Módulo** | Catálogo |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito consultar la receta de una variante y
saber si está lista para venderse, para detectar preparaciones sin insumos o
incompletas.

**Beneficio.** Evita vender productos cuya receta no está configurada y facilita
la revisión del catálogo.

**Criterios de aceptación**
- [ ] Se puede consultar la receta de una variante preparada con sus insumos y cantidades.
- [ ] Una variante de REVENTA se considera vendible si tiene un insumo activo asociado.
- [ ] Una variante PREPARADA se considera vendible si tiene una receta registrada.
- [ ] Una variante preparada sin receta se muestra como no vendible.
- [ ] La consulta de recetas está reservada al rol ADMINISTRADOR.

---

# 3. Módulo Inventario

## INV-01 — Gestionar unidades de medida

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito registrar unidades de medida con su
símbolo, magnitud y factor base, para cuantificar correctamente los insumos.

**Beneficio.** Garantiza que todo insumo tenga una unidad válida y permite
conversiones consistentes.

**Criterios de aceptación**
- [ ] Se registra nombre, símbolo, magnitud y factor base.
- [ ] El nombre de la unidad es único.
- [ ] La magnitud debe ser MASA, VOLUMEN o UNIDAD.
- [ ] El factor base debe ser mayor que cero.
- [ ] Solo ADMINISTRADOR puede crear o editar unidades.

---

## INV-02 — Activar y desactivar unidades de medida

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Administrador |
| **Prioridad** | Baja (5) |
| **Puntos** | 2 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito activar o desactivar unidades de
medida, para retirar unidades en desuso sin eliminar los insumos que las
utilizan.

**Beneficio.** Mantiene la consistencia de los insumos y conserva el historial.

**Criterios de aceptación**
- [ ] Se puede cambiar el estado de una unidad entre ACTIVO e INACTIVO.
- [ ] Una unidad INACTIVA no se ofrece al crear un insumo.
- [ ] Los insumos existentes conservan su unidad.
- [ ] El estado se muestra en el listado de unidades.
- [ ] Solo ADMINISTRADOR puede cambiar el estado.

---

## INV-03 — Registrar insumos

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito registrar insumos con su unidad base y
stock mínimo, para llevar el control de existencias del negocio.

**Beneficio.** Es la base del inventario y de las recetas; sin insumos definidos
no hay consumo ni reposición confiables.

**Criterios de aceptación**
- [ ] Se registra nombre, descripción, unidad base y stock mínimo.
- [ ] La unidad base debe existir y estar ACTIVA.
- [ ] El insumo se crea con stock inicial cero.
- [ ] El stock mínimo no puede ser negativo.
- [ ] Solo ADMINISTRADOR puede registrar insumos.

---

## INV-04 — Editar insumos sin modificar el stock

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito actualizar el nombre, la descripción,
la unidad base y el stock mínimo de un insumo, sin editar directamente su stock
actual.

**Beneficio.** Mantiene el stock confiable y obliga a que todo cambio de cantidad
quede registrado como movimiento.

**Criterios de aceptación**
- [ ] Se pueden modificar nombre, descripción, unidad base y stock mínimo.
- [ ] El stock actual no se edita desde el formulario de insumo.
- [ ] La unidad base seleccionada debe estar ACTIVA.
- [ ] El stock mínimo debe ser mayor o igual a cero.
- [ ] Solo ADMINISTRADOR puede editar insumos.

---

## INV-05 — Activar y desactivar insumos

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Administrador |
| **Prioridad** | Media (7) |
| **Puntos** | 2 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como administrador necesito activar o desactivar insumos, para
retirar de circulación los que ya no se usan sin perder su historial.

**Beneficio.** Evita que insumos obsoletos se usen en recetas o compras y conserva
los movimientos anteriores.

**Criterios de aceptación**
- [ ] Se puede cambiar el estado de un insumo entre ACTIVO e INACTIVO.
- [ ] Un insumo INACTIVO no se ofrece para nuevas recetas.
- [ ] Los movimientos históricos se conservan.
- [ ] El estado se muestra en el listado de insumos.
- [ ] Solo ADMINISTRADOR puede cambiar el estado.

---

## INV-06 — Consultar existencias de insumos

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Almacén / Compras / Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 3 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como encargado de almacén necesito consultar las existencias
disponibles de cada insumo, para conocer qué hay y qué falta.

**Beneficio.** Facilita el control diario del inventario y la toma de decisiones
de abastecimiento.

**Criterios de aceptación**
- [ ] El listado muestra insumo, unidad base, stock actual y stock mínimo.
- [ ] Se puede buscar por nombre del insumo.
- [ ] Se puede filtrar por estado.
- [ ] El listado usa paginación.
- [ ] La consulta está permitida a ADMINISTRADOR, COMPRAS y ALMACEN.

---

## INV-07 — Filtrar insumos con bajo stock

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Almacén / Compras / Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 2 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como encargado de almacén necesito filtrar los insumos cuyo stock
actual está en o por debajo del mínimo, para priorizar la reposición.

**Beneficio.** Anticipa quiebres de stock y permite programar compras a tiempo.

**Criterios de aceptación**
- [ ] El filtro de bajo stock devuelve los insumos con stock actual menor o igual al mínimo.
- [ ] El filtro se puede combinar con la búsqueda por nombre.
- [ ] El listado indica el stock actual y el stock mínimo.
- [ ] La consulta no bloquea la interfaz.
- [ ] La consulta está permitida a ADMINISTRADOR, COMPRAS y ALMACEN.

---

## INV-08 — Registrar mermas de inventario

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Almacén / Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Medio (4) |
| **Estado** | Implementada |

**Necesidad.** Como encargado de almacén necesito registrar mermas indicando
insumo, cantidad y motivo, para explicar las pérdidas de inventario.

**Beneficio.** Explica diferencias entre el stock registrado y el stock físico, y
evita pérdidas ocultas.

**Criterios de aceptación**
- [ ] Se registra el insumo, la cantidad y el motivo de la merma.
- [ ] La cantidad debe ser mayor que cero.
- [ ] La merma no puede dejar el stock en negativo (`STOCK_INSUFICIENTE`).
- [ ] Se genera un movimiento de tipo MERMA en el kardex.
- [ ] Solo ADMINISTRADOR y ALMACEN pueden registrar mermas.

---

## INV-09 — Registrar ajustes de entrada y salida

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Almacén / Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Medio (4) |
| **Estado** | Implementada |

**Necesidad.** Como encargado de almacén necesito registrar ajustes de entrada o
salida indicando insumo, cantidad y motivo, para corregir diferencias detectadas
en el conteo físico.

**Beneficio.** Mantiene el stock alineado con la realidad y deja evidencia de
cada corrección.

**Criterios de aceptación**
- [ ] El tipo de ajuste debe ser AJUSTE_ENTRADA o AJUSTE_SALIDA.
- [ ] La cantidad debe ser mayor que cero.
- [ ] Un ajuste de salida no puede dejar el stock en negativo.
- [ ] Se genera un movimiento con tipo, cantidad, usuario, fecha y motivo.
- [ ] Solo ADMINISTRADOR y ALMACEN pueden registrar ajustes.

---

## INV-10 — Consultar el kardex de movimientos

| Campo | Valor |
|---|---|
| **Módulo** | Inventario |
| **Rol** | Almacén / Administrador |
| **Prioridad** | Alta (9) |
| **Puntos** | 5 |
| **Riesgo** | Bajo (2) |
| **Estado** | Implementada |

**Necesidad.** Como encargado de almacén necesito consultar el historial de
movimientos de un insumo filtrando por tipo y rango de fechas, para auditar las
entradas y salidas del inventario.

**Beneficio.** Aporta trazabilidad sobre cada cambio de stock y facilita la
detección de irregularidades.

**Criterios de aceptación**
- [ ] El kardex muestra tipo de movimiento, cantidad, fecha, motivo y usuario.
- [ ] Se puede filtrar por insumo, tipo de movimiento y rango de fechas.
- [ ] Los movimientos se ordenan por fecha.
- [ ] El listado usa paginación.
- [ ] La consulta está permitida a ADMINISTRADOR y ALMACEN.

---

# Resumen de las 30 historias de usuario

| Código | Historia | Módulo | Prioridad | Puntos | Estado |
|---|---|---|---|---|---|
| SEG-01 | Iniciar sesión en el sistema | Seguridad | Alta | 3 | Implementada |
| SEG-02 | Restringir el acceso según el rol | Seguridad | Alta | 5 | Implementada |
| SEG-03 | Registrar usuarios | Seguridad | Alta | 5 | Implementada |
| SEG-04 | Editar datos de usuarios | Seguridad | Media | 3 | Implementada |
| SEG-05 | Activar y desactivar usuarios | Seguridad | Alta | 3 | Implementada |
| SEG-06 | Consultar y filtrar usuarios | Seguridad | Media | 3 | Implementada |
| SEG-07 | Crear roles | Seguridad | Media | 3 | Implementada |
| SEG-08 | Editar roles | Seguridad | Baja | 3 | Implementada |
| SEG-09 | Activar y desactivar roles | Seguridad | Media | 3 | Implementada |
| SEG-10 | Cambiar la contraseña de un usuario | Seguridad | Alta | 3 | Implementada |
| CAT-01 | Registrar y editar categorías | Catálogo | Media | 3 | Implementada |
| CAT-02 | Activar y desactivar categorías | Catálogo | Baja | 2 | Implementada |
| CAT-03 | Registrar productos preparados y de reventa | Catálogo | Alta | 5 | Implementada |
| CAT-04 | Editar productos sin cambiar su tipo | Catálogo | Media | 3 | Implementada |
| CAT-05 | Activar y desactivar productos | Catálogo | Media | 2 | Implementada |
| CAT-06 | Buscar y filtrar productos | Catálogo | Media | 3 | Implementada |
| CAT-07 | Gestionar variantes y precios | Catálogo | Alta | 5 | Implementada |
| CAT-08 | Asociar insumo de reventa a una variante | Catálogo | Alta | 5 | Implementada |
| CAT-09 | Definir la receta de una variante preparada | Catálogo | Alta | 8 | Implementada |
| CAT-10 | Consultar receta y estado vendible | Catálogo | Media | 3 | Implementada |
| INV-01 | Gestionar unidades de medida | Inventario | Media | 3 | Implementada |
| INV-02 | Activar y desactivar unidades de medida | Inventario | Baja | 2 | Implementada |
| INV-03 | Registrar insumos | Inventario | Alta | 5 | Implementada |
| INV-04 | Editar insumos sin modificar el stock | Inventario | Media | 3 | Implementada |
| INV-05 | Activar y desactivar insumos | Inventario | Media | 2 | Implementada |
| INV-06 | Consultar existencias de insumos | Inventario | Alta | 3 | Implementada |
| INV-07 | Filtrar insumos con bajo stock | Inventario | Alta | 2 | Implementada |
| INV-08 | Registrar mermas de inventario | Inventario | Alta | 5 | Implementada |
| INV-09 | Registrar ajustes de entrada y salida | Inventario | Alta | 5 | Implementada |
| INV-10 | Consultar el kardex de movimientos | Inventario | Alta | 5 | Implementada |

**Distribución final:** Seguridad 10, Catálogo 10, Inventario 10. **Total: 30
historias de usuario.**

## Relación con los módulos del sistema

Estas 30 historias cubren los tres módulos con mayor funcionalidad operativa del
sistema. Los módulos de **Configuración**, **Ventas**, **Compras**, **Caja**,
**Clientes** y **Reportes** se documentan por separado según su avance.
