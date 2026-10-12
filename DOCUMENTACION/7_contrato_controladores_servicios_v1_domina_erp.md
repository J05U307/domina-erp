# Contrato de Controladores y Servicios V1

## ERP -- Domina Café de Especialidad

**Proyecto:** ERP básico para Domina -- Café de Especialidad\
**Aplicación:** Escritorio (Java Swing)\
**Backend:** Java + Spring (sin servidor web) + Spring Data JPA + Hibernate\
**Base de datos:** H2 (etapa inicial) → PostgreSQL (etapa final)\
**Arquitectura:** Capas: UI Swing → Controller → Service → Repository → JPA/Hibernate\
**Versión del contrato:** V1

> Este documento reemplaza al antiguo *Contrato API REST V1*. No existen
> endpoints HTTP, JSON, tokens ni prefijo `/api/v1`. Cada antiguo endpoint
> es ahora un **método de un Controller** invocado directamente desde la
> interfaz Swing.

------------------------------------------------------------------------

# 1. Objetivo

Este documento define el contrato entre la **interfaz Swing** y la
**lógica de negocio** del ERP.

El objetivo es establecer antes de programar:

-   qué controllers existirán;
-   qué métodos expone cada uno;
-   qué datos reciben (Request DTO);
-   qué datos devuelven (Response DTO);
-   qué operaciones son CRUD;
-   qué operaciones representan acciones de negocio;
-   qué validaciones y reglas deberán aplicarse;
-   qué operaciones deberán ejecutarse de manera transaccional;
-   cómo se comunican los errores a la interfaz;
-   qué rol puede usar cada operación.

El contrato se basa en el alcance, los casos de uso y los modelos
conceptual, lógico y físico definidos previamente.

------------------------------------------------------------------------

# 2. Principios

## 2.1 Entidades JPA no llegan a la interfaz

La UI nunca recibe ni modifica directamente entidades JPA.

Flujo de entrada:

``` text
Formulario Swing
    ↓
Request DTO
    ↓
Controller
    ↓
Service
    ↓
Repository
    ↓
JPA / Hibernate / Base de datos
```

Flujo de salida:

``` text
Entity
   ↓
Response DTO   (construido dentro del Service, dentro de la transacción)
   ↓
Service
   ↓
Controller
   ↓
Tabla / Formulario Swing
```

Motivo técnico: la sesión de Hibernate se cierra al terminar el Service.
Si la UI recibiera una entidad con relaciones `LAZY`, aparecería
`LazyInitializationException`. Por eso el **Response DTO se arma dentro
del Service**.

------------------------------------------------------------------------

## 2.2 Sin HTTP

No se utilizan:

``` text
@RestController   @RequestMapping   ResponseEntity
@RestControllerAdvice   JWT   CORS   códigos HTTP (200, 404, 409...)
```

El Controller es una clase Spring normal:

``` java
@Component
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteResponse crear(ClienteCreateRequest request) { ... }
}
```

La UI Swing obtiene el Controller por inyección o desde el contexto de
Spring y lo invoca como cualquier objeto Java.

------------------------------------------------------------------------

## 2.3 Responsabilidades

  Capa             Responsabilidad
  ---------------- ------------------------------------------------------
  UI Swing         Formularios, tablas, validación visual, mostrar errores
  Controller       Recibir la acción de la UI, invocar el Service,
                   devolver el resultado. Sin reglas de negocio
  Service          Reglas de negocio, validaciones, transacciones,
                   construcción de Response DTO, control de rol
  Repository       Acceso a datos (Spring Data JPA)
  Entity           Mapeo de tablas

Regla de oro: **el Controller no contiene reglas de negocio y no
accede a Repository.**

------------------------------------------------------------------------

## 2.4 Service sin interfaz

Se utilizan clases `@Service` directas, sin `ServiceImpl`:

``` java
@Service
public class VentaService { ... }
```

Solo se creará una interfaz si en el futuro aparece una segunda
implementación real.

------------------------------------------------------------------------

## 2.5 DTO solo cuando aportan

Se usan DTO para:

-   listados de tablas;
-   operaciones de negocio con varias líneas (compra, venta, receta);
-   reportes;
-   ticket.

Para catálogos simples (rol, categoría, unidad, medio de pago) se
utilizan `Request`/`Response` pequeños; no se crean clases adicionales
sin necesidad.

------------------------------------------------------------------------

## 2.6 Tipos de datos

  Concepto            Tipo Java
  ------------------- -----------------------------------------------
  Identificadores     `Long`
  Dinero y cantidades `BigDecimal` (nunca `double`)
  Fechas con hora     `LocalDateTime` en DTO (zona horaria del equipo)
  Fechas simples      `LocalDate`
  Estados y tipos     `enum` Java mapeado a `VARCHAR`
                      (`@Enumerated(EnumType.STRING)`)

Los valores de los enum coinciden con los `CHECK` del script SQL
(`ACTIVO`, `INACTIVO`, `EN_PROCESO`, `CONFIRMADA`, `ABIERTA`,
`CERRADA`, etc.).

------------------------------------------------------------------------

# 3. Manejo de errores

Los códigos HTTP desaparecen. Los errores se comunican mediante
**excepciones** que el Service lanza y que la UI captura para mostrar un
mensaje.

## 3.1 Jerarquía

``` text
NegocioException (RuntimeException)
├── ValidacionException       → datos de entrada inválidos
├── NoEncontradoException     → registro inexistente
├── ReglaNegocioException     → regla de negocio incumplida
├── ConflictoException        → conflicto con el estado actual
└── NoAutorizadoException     → sin sesión o sin permiso
```

Cualquier otra excepción se considera error técnico inesperado y la UI
muestra un mensaje genérico (el detalle va al log).

## 3.2 Contenido de la excepción

``` java
public class NegocioException extends RuntimeException {
    private final String codigo;          // p. ej. "STOCK_INSUFICIENTE"
    private final List<DetalleError> detalles;
}

public record DetalleError(String campo, String mensaje) { }
```

## 3.3 Equivalencia con el contrato anterior

  Antes (HTTP)                  Ahora
  ----------------------------- ----------------------------
  400 `VALIDATION_ERROR`        `ValidacionException`
  401 No autenticado            `NoAutorizadoException` (`SIN_SESION`)
  403 Sin permiso               `NoAutorizadoException` (`SIN_PERMISO`)
  404 No encontrado             `NoEncontradoException`
  409 Conflicto                 `ConflictoException`
  422 Regla de negocio          `ReglaNegocioException`
  500 Error interno             Excepción técnica + log

## 3.4 Códigos de negocio principales

``` text
VALIDACION
NO_ENCONTRADO
SIN_SESION
SIN_PERMISO
CREDENCIALES_INVALIDAS
USUARIO_INACTIVO
DOCUMENTO_DUPLICADO
USERNAME_DUPLICADO
STOCK_INSUFICIENTE
CAJA_CERRADA
CAJA_YA_ABIERTA
VENTA_NO_EDITABLE
COMPRA_NO_EDITABLE
PAGO_INCORRECTO
VARIANTE_SIN_RECETA
VARIANTE_SIN_INSUMO
UNIDAD_INCOMPATIBLE
```

## 3.5 Cómo los muestra la UI

``` java
try {
    ventaController.confirmar(idVenta, request);
} catch (NegocioException ex) {
    JOptionPane.showMessageDialog(this, ex.getMessage(),
            "No se pudo confirmar", JOptionPane.WARNING_MESSAGE);
}
```

Los `detalles` (por ejemplo, insumos con stock insuficiente) se muestran
en el mismo diálogo o en una tabla auxiliar.

------------------------------------------------------------------------

# 4. Listados y paginación

Se utiliza `Page` y `Pageable` de Spring Data.

``` java
Page<ClienteResponse> listar(ClienteFiltro filtro, Pageable pageable);
```

Ejemplo de uso desde la UI:

``` java
Pageable p = PageRequest.of(0, 20, Sort.by("nombres").ascending());
Page<ClienteResponse> pagina = clienteController.listar(filtro, p);
```

`Page` ofrece `getContent()`, `getTotalElements()` y `getTotalPages()`,
suficientes para los botones *Anterior / Siguiente* de una tabla Swing.

Se recomienda paginar: clientes, productos, insumos, proveedores,
compras y ventas.

Los catálogos pequeños (roles, categorías, unidades, medios de pago)
devuelven `List<...>`.

Los filtros se reciben en un objeto `...Filtro` (por ejemplo
`ClienteFiltro(buscar, estado, numeroDocumento)`), en lugar de
parámetros de URL.

------------------------------------------------------------------------

# 5. Módulos

``` text
Controllers
│
├── AuthController
├── RolController
├── UsuarioController
├── ClienteController
├── CategoriaController
├── UnidadMedidaController
├── InsumoController            (incluye merma, ajuste, movimientos)
├── ProductoController          (incluye variantes)
├── RecetaController
├── ProveedorController
├── CompraController
├── CajaController
├── MedioPagoController
├── VentaController             (incluye confirmación y ticket)
└── ReporteController
```

Cada Controller tiene un Service con el mismo nombre
(`ClienteController` → `ClienteService`). Los Services pueden llamarse
entre sí cuando una operación cruza módulos (por ejemplo `VentaService`
usa `InventarioService`).

------------------------------------------------------------------------

# 6. Sesión de usuario y autenticación

## 6.1 Sesión en memoria

No hay token. Al iniciar sesión se guarda el usuario en un bean:

``` java
@Component
public class SesionUsuario {
    private UsuarioSesionResponse usuario;

    public boolean haySesion();
    public UsuarioSesionResponse getUsuario();
    public void iniciar(UsuarioSesionResponse usuario);
    public void cerrar();
    public void requerirSesion();                 // lanza SIN_SESION
    public void requerirRol(String... roles);     // lanza SIN_PERMISO
}
```

Los Services la utilizan para saber quién ejecuta la operación (por
ejemplo, el usuario responsable de una compra, una apertura de caja o una
venta).

## 6.2 AuthController

``` java
UsuarioSesionResponse iniciarSesion(LoginRequest request);   // CU-01
void cerrarSesion();
UsuarioSesionResponse usuarioActual();
```

### LoginRequest

``` json
{
  "username": "admin",
  "password": "********"
}
```

### UsuarioSesionResponse

``` json
{
  "id": 1,
  "username": "admin",
  "nombres": "Administrador",
  "apellidos": "Sistema",
  "rol": "ADMINISTRADOR"
}
```

### Reglas

-   el usuario debe existir;
-   el usuario debe estar `ACTIVO`;
-   la contraseña debe coincidir con `password_hash`;
-   nunca se devuelve `password_hash` ni la contraseña;
-   el hash se genera con **BCrypt** (solo la librería de cifrado
    `spring-security-crypto`; no se incorpora Spring Security completo).

Al iniciar sesión correctamente, el Service llama a
`sesionUsuario.iniciar(...)`.

------------------------------------------------------------------------

# 7. Roles

Catálogo administrativo.

``` java
List<RolResponse> listar();
RolResponse obtener(Long id);
RolResponse crear(RolRequest request);
RolResponse actualizar(Long id, RolRequest request);
RolResponse cambiarEstado(Long id, EstadoRequest request);
```

### RolRequest

``` json
{
  "nombre": "SUPERVISOR",
  "descripcion": "Supervisión de operaciones"
}
```

No existe eliminación física.

------------------------------------------------------------------------

# 8. Usuarios (CU-02)

``` java
Page<UsuarioResponse> listar(UsuarioFiltro filtro, Pageable pageable);
UsuarioResponse obtener(Long id);
UsuarioResponse crear(UsuarioCreateRequest request);
UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request);
UsuarioResponse cambiarEstado(Long id, EstadoRequest request);
void cambiarPassword(Long id, CambioPasswordRequest request);
```

### UsuarioCreateRequest

``` json
{
  "idRol": 2,
  "nombres": "Juan",
  "apellidos": "Pérez",
  "username": "jperez",
  "password": "ClaveSegura123"
}
```

### UsuarioResponse

``` json
{
  "id": 5,
  "rol": { "id": 2, "nombre": "CAJERO" },
  "nombres": "Juan",
  "apellidos": "Pérez",
  "username": "jperez",
  "estado": "ACTIVO"
}
```

### Reglas

-   `username` único;
-   rol existente y activo;
-   contraseña almacenada mediante hash BCrypt;
-   no devolver contraseña ni hash;
-   un usuario no puede desactivarse a sí mismo.

------------------------------------------------------------------------

# 9. Clientes (CU-16)

``` java
Page<ClienteResponse> listar(ClienteFiltro filtro, Pageable pageable);
ClienteResponse obtener(Long id);
ClienteResponse crear(ClienteCreateRequest request);
ClienteResponse actualizar(Long id, ClienteUpdateRequest request);
ClienteResponse cambiarEstado(Long id, EstadoRequest request);
```

### ClienteFiltro

``` text
buscar            (texto libre: nombre, razón social, documento)
estado            (ACTIVO / INACTIVO)
numeroDocumento
```

### Crear cliente persona

``` json
{
  "tipoCliente": "PERSONA",
  "tipoDocumento": "DNI",
  "numeroDocumento": "12345678",
  "nombres": "Josue",
  "apellidos": "Cusquisiban",
  "telefono": "999999999",
  "correo": "correo@ejemplo.com"
}
```

### Crear empresa

``` json
{
  "tipoCliente": "EMPRESA",
  "tipoDocumento": "RUC",
  "numeroDocumento": "20123456789",
  "razonSocial": "Empresa Ejemplo S.A.C.",
  "telefono": "999999999",
  "correo": "empresa@ejemplo.com"
}
```

### Reglas

-   documento opcional;
-   documento único cuando exista;
-   `PERSONA` requiere nombres y apellidos;
-   `EMPRESA` requiere razón social;
-   no se elimina físicamente.

------------------------------------------------------------------------

# 10. Categorías de producto

``` java
List<CategoriaResponse> listar();
CategoriaResponse obtener(Long id);
CategoriaResponse crear(CategoriaRequest request);
CategoriaResponse actualizar(Long id, CategoriaRequest request);
CategoriaResponse cambiarEstado(Long id, EstadoRequest request);
```

### CategoriaRequest

``` json
{
  "nombre": "Cafés",
  "descripcion": "Bebidas preparadas a base de café"
}
```

------------------------------------------------------------------------

# 11. Unidades de medida

``` java
List<UnidadMedidaResponse> listar();
UnidadMedidaResponse obtener(Long id);
UnidadMedidaResponse crear(UnidadMedidaRequest request);
UnidadMedidaResponse actualizar(Long id, UnidadMedidaRequest request);
UnidadMedidaResponse cambiarEstado(Long id, EstadoRequest request);
```

### UnidadMedidaRequest

``` json
{
  "nombre": "onza",
  "simbolo": "oz",
  "magnitud": "MASA",
  "factorBase": 28.349523
}
```

### Reglas

Magnitudes V1:

``` text
MASA
VOLUMEN
UNIDAD
```

`factorBase` debe ser mayor que cero.

------------------------------------------------------------------------

# 12. Insumos e inventario (CU-04, CU-13, CU-14, CU-15)

``` java
Page<InsumoResponse> listar(InsumoFiltro filtro, Pageable pageable);
InsumoResponse obtener(Long id);
InsumoResponse crear(InsumoCreateRequest request);
InsumoResponse actualizar(Long id, InsumoUpdateRequest request);
InsumoResponse cambiarEstado(Long id, EstadoRequest request);

MovimientoInventarioResponse registrarMerma(Long idInsumo, MermaRequest request);
MovimientoInventarioResponse registrarAjuste(Long idInsumo, AjusteInventarioRequest request);
Page<MovimientoInventarioResponse> listarMovimientos(
        Long idInsumo, MovimientoFiltro filtro, Pageable pageable);
```

### InsumoFiltro

``` text
buscar
estado
bajoStock   (true = stock_actual <= stock_minimo)
```

### Crear insumo

``` json
{
  "idUnidadBase": 1,
  "nombre": "Café en grano",
  "descripcion": "Café utilizado en preparaciones",
  "stockMinimo": 1000
}
```

El stock inicial es `0`. El stock solo cambia mediante movimientos de
inventario (compra, venta, merma o ajuste).

------------------------------------------------------------------------

## Registrar merma

``` json
{
  "cantidad": 100,
  "motivo": "Producto derramado durante preparación"
}
```

### Acción

Genera:

``` text
movimiento_inventario = MERMA
```

y descuenta el stock. Es transaccional.

### Reglas

-   cantidad mayor que cero;
-   motivo obligatorio;
-   no puede dejar el stock en negativo.

------------------------------------------------------------------------

## Registrar ajuste

``` json
{
  "tipo": "AJUSTE_ENTRADA",
  "cantidad": 50,
  "motivo": "Corrección después de conteo físico"
}
```

Tipos permitidos:

``` text
AJUSTE_ENTRADA
AJUSTE_SALIDA
```

Reglas: cantidad mayor que cero, motivo obligatorio y stock final no
negativo.

------------------------------------------------------------------------

## Movimientos (futuro Kardex)

### MovimientoFiltro

``` text
desde   (LocalDate)
hasta   (LocalDate)
tipo    (ENTRADA_COMPRA | SALIDA_VENTA | MERMA | AJUSTE_ENTRADA | AJUSTE_SALIDA)
```

Utiliza la tabla `movimiento_inventario`.

------------------------------------------------------------------------

# 13. Productos y variantes (CU-03)

Producto y variante pertenecen al mismo módulo de catálogo y se manejan
desde `ProductoController`.

``` java
Page<ProductoResponse> listar(ProductoFiltro filtro, Pageable pageable);
ProductoResponse obtener(Long id);
ProductoResponse crear(ProductoCreateRequest request);
ProductoResponse actualizar(Long id, ProductoUpdateRequest request);
ProductoResponse cambiarEstado(Long id, EstadoRequest request);

List<VarianteResponse> listarVariantes(Long idProducto);
VarianteResponse obtenerVariante(Long idVariante);
VarianteResponse crearVariante(Long idProducto, VarianteCreateRequest request);
VarianteResponse actualizarVariante(Long idVariante, VarianteUpdateRequest request);
VarianteResponse cambiarEstadoVariante(Long idVariante, EstadoRequest request);
```

### Crear producto preparado

``` json
{
  "idCategoria": 1,
  "nombre": "Cappuccino",
  "descripcion": "Café espresso con leche",
  "tipoProducto": "PREPARADO"
}
```

### Crear variante preparada

``` json
{
  "nombre": "Grande",
  "precio": 12.00
}
```

### Crear producto de reventa

``` json
{
  "idCategoria": 5,
  "nombre": "Agua",
  "descripcion": "Agua embotellada",
  "tipoProducto": "REVENTA"
}
```

Variante de reventa:

``` json
{
  "nombre": "600 ml",
  "precio": 3.00,
  "idInsumoReventa": 15
}
```

### Reglas

-   precio no negativo;
-   producto y variante pueden desactivarse;
-   variante de reventa debe tener un insumo asociado antes de poder
    venderse;
-   una variante preparada deberá contar con receta antes de poder
    venderse.

------------------------------------------------------------------------

# 14. Recetas (CU-05)

Las recetas se administran sobre variantes preparadas. La receta se
trata como una unidad; no se expone un CRUD de `detalle_receta`.

``` java
RecetaResponse obtenerPorVariante(Long idVariante);
RecetaResponse guardar(Long idVariante, RecetaRequest request);   // crea o reemplaza
```

### RecetaRequest

``` json
{
  "insumos": [
    { "idInsumo": 1, "cantidad": 20 },
    { "idInsumo": 2, "cantidad": 300 }
  ]
}
```

### RecetaResponse

``` json
{
  "idReceta": 4,
  "idVariante": 10,
  "estado": "ACTIVO",
  "insumos": [
    { "idInsumo": 1, "nombre": "Café en grano", "cantidad": 20, "unidad": "g" },
    { "idInsumo": 2, "nombre": "Leche", "cantidad": 300, "unidad": "ml" }
  ]
}
```

### Reglas

-   variante debe existir;
-   debe corresponder a un producto `PREPARADO`;
-   al menos un insumo;
-   insumos activos;
-   cantidades mayores que cero;
-   un insumo no puede repetirse.

Operación transaccional (reemplazo completo del detalle).

------------------------------------------------------------------------

# 15. Proveedores (CU-11)

``` java
Page<ProveedorResponse> listar(ProveedorFiltro filtro, Pageable pageable);
ProveedorResponse obtener(Long id);
ProveedorResponse crear(ProveedorRequest request);
ProveedorResponse actualizar(Long id, ProveedorRequest request);
ProveedorResponse cambiarEstado(Long id, EstadoRequest request);
```

### ProveedorRequest

``` json
{
  "tipoDocumento": "RUC",
  "numeroDocumento": "20123456789",
  "nombreRazonSocial": "Proveedor Café S.A.C.",
  "telefono": "999999999",
  "correo": "ventas@proveedor.com"
}
```

No existe una relación fija proveedor-insumo. Esa relación se obtiene de
las compras.

------------------------------------------------------------------------

# 16. Compras (CU-12)

Las compras no son un CRUD simple. Tienen estado:

``` text
EN_PROCESO
CONFIRMADA
```

``` java
Page<CompraResponse> listar(CompraFiltro filtro, Pageable pageable);
CompraResponse obtener(Long id);
CompraResponse crear(CompraCreateRequest request);
CompraResponse actualizar(Long id, CompraUpdateRequest request);   // solo EN_PROCESO
CompraResponse confirmar(Long id);
```

No existen en V1:

``` text
eliminar compra
anular compra
```

### Crear compra

``` json
{
  "idProveedor": 3,
  "tipoDocumento": "FACTURA",
  "numeroDocumento": "F001-000123",
  "detalles": [
    { "idInsumo": 1, "idUnidadCompra": 2, "cantidad": 2, "costoUnitario": 40.00 },
    { "idInsumo": 2, "idUnidadCompra": 4, "cantidad": 10, "costoUnitario": 5.50 }
  ]
}
```

El Service calcula:

-   factor de conversión;
-   cantidad base;
-   subtotal por línea;
-   total de compra.

Nunca se confía en totales enviados por la UI. El usuario responsable es
el de la sesión actual.

------------------------------------------------------------------------

## Confirmar compra

`CompraController.confirmar(Long id)` -- sin cuerpo.

### Acción transaccional

``` text
validar compra EN_PROCESO
        ↓
validar proveedor
        ↓
validar insumos
        ↓
validar unidades compatibles
        ↓
calcular conversiones
        ↓
marcar compra CONFIRMADA
        ↓
generar ENTRADA_COMPRA
        ↓
actualizar stock
        ↓
COMMIT
```

Una compra confirmada ya no puede editarse.

------------------------------------------------------------------------

# 17. Caja (CU-09, CU-10)

En V1 existe una sola caja, pero se conserva el concepto de sesión.

``` java
EstadoCajaResponse consultarEstado();
SesionCajaResponse consultarSesionActual();

SesionCajaResponse abrir(AperturaCajaRequest request);
SesionCajaResponse cerrar(CierreCajaRequest request);

List<MovimientoCajaResponse> listarMovimientos();                // de la sesión actual
MovimientoCajaResponse registrarMovimiento(MovimientoCajaRequest request);
```

------------------------------------------------------------------------

## Abrir caja

``` json
{
  "montoInicial": 100.00
}
```

### Reglas

-   caja activa;
-   no debe existir otra sesión abierta (`CAJA_YA_ABIERTA`);
-   el usuario de la sesión es el responsable de apertura.

------------------------------------------------------------------------

## Consultar sesión actual

``` json
{
  "idSesion": 15,
  "estado": "ABIERTA",
  "fechaApertura": "2026-09-29T08:00:00",
  "montoInicial": 100.00,
  "usuarioApertura": { "id": 4, "nombre": "Juan Pérez" }
}
```

Si no hay sesión abierta, `consultarEstado()` devuelve estado `CERRADA`
y `consultarSesionActual()` devuelve `null` (la UI deshabilita las
ventas).

------------------------------------------------------------------------

## Movimiento manual

``` json
{
  "tipo": "EGRESO",
  "monto": 20.00,
  "motivo": "Compra menor de limpieza"
}
```

Tipos:

``` text
INGRESO
EGRESO
```

Requiere sesión abierta. Los pagos de ventas no se registran nuevamente
como movimientos manuales.

------------------------------------------------------------------------

## Cerrar caja

``` json
{
  "montoContado": 580.50
}
```

El Service calcula el monto esperado y la diferencia.

``` json
{
  "idSesion": 15,
  "estado": "CERRADA",
  "montoInicial": 100.00,
  "montoEsperado": 575.50,
  "montoContado": 580.50,
  "diferencia": 5.00,
  "fechaCierre": "2026-09-29T21:00:00"
}
```

------------------------------------------------------------------------

# 18. Medios de pago

``` java
List<MedioPagoResponse> listar();
MedioPagoResponse obtener(Long id);
MedioPagoResponse crear(MedioPagoRequest request);
MedioPagoResponse actualizar(Long id, MedioPagoRequest request);
MedioPagoResponse cambiarEstado(Long id, EstadoRequest request);
```

Tipos:

``` text
EFECTIVO
DIGITAL
TARJETA
OTRO
```

Datos iniciales:

``` text
Efectivo
Yape
Plin
Tarjeta
```

------------------------------------------------------------------------

# 19. Ventas (CU-06, CU-07, CU-08)

Ventas es el flujo más importante del sistema.

Estados:

``` text
EN_PROCESO
CONFIRMADA
```

No existe anulación en V1.

``` java
Page<VentaResumenResponse> listar(VentaFiltro filtro, Pageable pageable);
VentaResponse obtener(Long id);
VentaResponse crear(VentaCreateRequest request);
VentaResponse actualizar(Long id, VentaUpdateRequest request);   // solo EN_PROCESO

VentaResponse confirmar(Long id, ConfirmarVentaRequest request);
TicketResponse obtenerTicket(Long id);                           // solo CONFIRMADA
```

No existe eliminación.

### VentaFiltro

``` text
desde, hasta
idCliente
estado
```

------------------------------------------------------------------------

## Crear venta

``` json
{
  "idCliente": 10,
  "detalles": [
    { "idVariante": 4, "cantidad": 2 },
    { "idVariante": 15, "cantidad": 1 }
  ]
}
```

`idCliente` es opcional (cliente ocasional).

El Service toma el **precio vigente** de cada variante y calcula
subtotales y total. La UI nunca envía precios ni totales.

### VentaResponse

``` json
{
  "id": 100,
  "estado": "EN_PROCESO",
  "cliente": { "id": 10, "nombre": "Josue Cusquisiban" },
  "detalles": [
    {
      "idVariante": 4,
      "producto": "Cappuccino",
      "variante": "Grande",
      "cantidad": 2,
      "precioUnitario": 12.00,
      "subtotal": 24.00
    },
    {
      "idVariante": 15,
      "producto": "Agua",
      "variante": "600 ml",
      "cantidad": 1,
      "precioUnitario": 3.00,
      "subtotal": 3.00
    }
  ],
  "subtotal": 27.00,
  "total": 27.00
}
```

------------------------------------------------------------------------

## Editar venta en proceso

Permitido únicamente cuando `estado = EN_PROCESO`. Una venta confirmada
es inmutable en V1 (`VENTA_NO_EDITABLE`).

------------------------------------------------------------------------

# 20. Confirmar venta

`VentaController.confirmar(Long id, ConfirmarVentaRequest request)`

Aquí se envían los pagos.

### Request con pago mixto

``` json
{
  "pagos": [
    { "idMedioPago": 2, "monto": 20.00, "referencia": "YAPE-12345" },
    { "idMedioPago": 1, "monto": 7.00, "montoRecibido": 10.00 }
  ]
}
```

El Service calcula el vuelto:

``` text
S/ 10 recibido
S/ 7 aplicado
S/ 3 vuelto
```

`monto` es cuánto del total de la venta cubre ese pago.

------------------------------------------------------------------------

## Proceso transaccional

``` text
Venta EN_PROCESO
       ↓
Validar sesión de caja ABIERTA
       ↓
Validar variantes activas
       ↓
Obtener recetas
       ↓
Calcular consumo total por insumo
       ↓
Incluir productos de reventa
       ↓
Bloquear existencias necesarias
       ↓
Validar stock
       ↓
Validar medios de pago
       ↓
Validar suma de pagos = total
       ↓
Calcular vuelto
       ↓
Registrar pagos
       ↓
Descontar stock
       ↓
Registrar SALIDA_VENTA
       ↓
Marcar venta CONFIRMADA
       ↓
COMMIT
```

Si falla cualquier operación:

``` text
ROLLBACK
```

La excepción se propaga a la UI y no queda ningún cambio parcial.

El bloqueo de existencias se hace con `@Lock(LockModeType.PESSIMISTIC_WRITE)`
en el Repository de insumos, compatible con H2 y PostgreSQL.

------------------------------------------------------------------------

## Errores de negocio

### Stock insuficiente

``` text
ReglaNegocioException
codigo:  STOCK_INSUFICIENTE
mensaje: No existe stock suficiente para confirmar la venta
```

Detalles:

``` json
[
  { "insumo": "Leche", "requerido": 600, "disponible": 450, "unidad": "ml" }
]
```

### Caja cerrada

``` text
ConflictoException
codigo:  CAJA_CERRADA
mensaje: Debe existir una sesión de caja abierta para confirmar la venta
```

### Pago incorrecto

``` text
ReglaNegocioException
codigo:  PAGO_INCORRECTO
mensaje: La suma de los pagos no coincide con el total de la venta
```

------------------------------------------------------------------------

# 21. Ticket

`VentaController.obtenerTicket(Long id)` -- solo para venta confirmada.

``` json
{
  "numeroVenta": 100,
  "fecha": "2026-09-29T12:30:00",
  "cliente": { "nombre": "Josue Cusquisiban" },
  "cajero": "Juan Pérez",
  "detalles": [
    { "descripcion": "Cappuccino - Grande", "cantidad": 2, "precioUnitario": 12.00, "subtotal": 24.00 },
    { "descripcion": "Agua - 600 ml", "cantidad": 1, "precioUnitario": 3.00, "subtotal": 3.00 }
  ],
  "total": 27.00,
  "pagos": [
    { "medio": "Yape", "monto": 20.00 },
    { "medio": "Efectivo", "monto": 7.00, "montoRecibido": 10.00, "vuelto": 3.00 }
  ]
}
```

No existe una tabla `ticket`; este DTO se construye desde la información
de la venta. La UI Swing lo muestra en un diálogo y puede imprimirlo
(`java.awt.print`) o exportarlo.

------------------------------------------------------------------------

# 22. Reportes V1 (CU-17, CU-18)

Los reportes son consultas, no entidades.

``` java
List<VentaReporteResponse> ventasPorPeriodo(LocalDate desde, LocalDate hasta);
List<ProductoVendidoResponse> productosVendidos(LocalDate desde, LocalDate hasta);
List<CompraReporteResponse> compras(LocalDate desde, LocalDate hasta);
List<InventarioReporteResponse> inventario(boolean soloBajoStock);
List<CajaReporteResponse> sesionesCaja(LocalDate desde, LocalDate hasta);
```

Los reportes se mantienen básicos en V1. La UI los muestra en tablas y,
opcionalmente, permite exportarlos.

------------------------------------------------------------------------

# 23. Resumen de Controllers y métodos

  Controller               Métodos
  ------------------------ ------------------------------------------------------------------
  `AuthController`         `iniciarSesion`, `cerrarSesion`, `usuarioActual`
  `RolController`          `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`
  `UsuarioController`      `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`, `cambiarPassword`
  `ClienteController`      `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`
  `CategoriaController`    `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`
  `UnidadMedidaController` `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`
  `InsumoController`       `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`, `registrarMerma`, `registrarAjuste`, `listarMovimientos`
  `ProductoController`     `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`, `listarVariantes`, `obtenerVariante`, `crearVariante`, `actualizarVariante`, `cambiarEstadoVariante`
  `RecetaController`       `obtenerPorVariante`, `guardar`
  `ProveedorController`    `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`
  `CompraController`       `listar`, `obtener`, `crear`, `actualizar`, `confirmar`
  `CajaController`         `consultarEstado`, `consultarSesionActual`, `abrir`, `cerrar`, `listarMovimientos`, `registrarMovimiento`
  `MedioPagoController`    `listar`, `obtener`, `crear`, `actualizar`, `cambiarEstado`
  `VentaController`        `listar`, `obtener`, `crear`, `actualizar`, `confirmar`, `obtenerTicket`
  `ReporteController`      `ventasPorPeriodo`, `productosVendidos`, `compras`, `inventario`, `sesionesCaja`

------------------------------------------------------------------------

# 24. Operaciones CRUD vs. operaciones de negocio

## CRUD

Catálogos y mantenimientos simples:

``` text
roles, usuarios, clientes, categorías, unidades de medida,
proveedores, medios de pago, productos, variantes, insumos
```

Flujo: UI → Controller → Service → Repository.

Se desactivan con `cambiarEstado`, no se eliminan.

## Acciones de negocio

Operaciones que afectan varias tablas y requieren transacción:

``` text
registrarMerma          registrarAjuste
guardar receta          confirmar compra
abrir caja              cerrar caja
confirmar venta
```

Estas operaciones viven en el Service y no se resuelven con un simple
`save()`.

------------------------------------------------------------------------

# 25. DTOs principales

Organización por módulo (estructura de paquetes propuesta):

``` text
seguridad/
└── dto/
    ├── request/   LoginRequest, UsuarioCreateRequest, UsuarioUpdateRequest, CambioPasswordRequest
    └── response/  UsuarioSesionResponse, UsuarioResponse

clientes/
└── dto/
    ├── request/   ClienteCreateRequest, ClienteUpdateRequest, ClienteFiltro
    └── response/  ClienteResponse

catalogo/
└── dto/
    ├── request/   CategoriaRequest, ProductoCreateRequest, ProductoUpdateRequest,
    │              VarianteCreateRequest, VarianteUpdateRequest, RecetaRequest
    └── response/  CategoriaResponse, ProductoResponse, VarianteResponse, RecetaResponse

inventario/
└── dto/
    ├── request/   InsumoCreateRequest, InsumoUpdateRequest, MermaRequest,
    │              AjusteInventarioRequest, InsumoFiltro, MovimientoFiltro
    └── response/  InsumoResponse, MovimientoInventarioResponse

compras/
└── dto/
    ├── request/   CompraCreateRequest, CompraUpdateRequest, DetalleCompraRequest, CompraFiltro
    └── response/  CompraResponse

caja/
└── dto/
    ├── request/   AperturaCajaRequest, CierreCajaRequest, MovimientoCajaRequest
    └── response/  SesionCajaResponse, EstadoCajaResponse, MovimientoCajaResponse

ventas/
└── dto/
    ├── request/   VentaCreateRequest, VentaUpdateRequest, DetalleVentaRequest,
    │              ConfirmarVentaRequest, PagoRequest, VentaFiltro
    └── response/  VentaResponse, VentaResumenResponse, TicketResponse

shared/
└── dto/           EstadoRequest, DetalleError
```

No necesariamente cada tabla necesita un DTO propio. Se puede usar
`record` de Java para los DTO inmutables.

------------------------------------------------------------------------

# 26. Validaciones

## 26.1 Dos niveles

-   **Validaciones de formato** (campos obligatorios, longitudes,
    correo, números positivos): se declaran en el Request DTO con Jakarta
    Validation y se ejecutan en el Service con un `Validator` al inicio
    del método. Si hay errores se lanza `ValidacionException` con los
    `DetalleError` por campo.
-   **Reglas de negocio** (variante activa, stock suficiente, caja
    abierta): se validan en el Service.

Ejemplos de anotaciones:

``` java
@NotBlank
@Size(max = 100)
private String nombres;

@Email
@Size(max = 150)
private String correo;

@NotNull
@Positive
private BigDecimal cantidad;

@NotNull
@PositiveOrZero
private BigDecimal precio;
```

Ejemplo de diferencia:

``` text
@NotNull idVariante
```

es validación de entrada. Pero:

``` text
la variante debe estar ACTIVA
```

es regla de negocio y se valida en el Service.

## 26.2 Validación visual en Swing

La UI puede hacer validaciones rápidas (campo vacío, número inválido)
para dar respuesta inmediata, pero **no sustituye** las del Service. El
Service siempre valida.

------------------------------------------------------------------------

# 27. Seguridad y permisos

Roles V1 (catálogo `rol`):

``` text
ADMINISTRADOR
CAJERO
COMPRAS
ALMACEN
```

## 27.1 Dónde se aplica

-   **UI:** oculta o deshabilita menús y botones según el rol de la
    sesión (comodidad).
-   **Service:** valida el rol con `sesionUsuario.requerirRol(...)` al
    inicio de cada operación (seguridad real).

`ADMINISTRADOR` es superusuario: `requerirRol`/`tieneRol` siempre lo
autorizan, así que accede a todo módulo y ejecuta toda operación.

## 27.2 Matriz de permisos

`E` = consulta y escritura · `L` = solo consulta · `—` = sin acceso

  Módulo                         ADMINISTRADOR   CAJERO   COMPRAS   ALMACEN
  ------------------------------ --------------- -------- --------- ---------
  Roles y usuarios               E               —        —         —
  Clientes                       E               E        —         —
  Categorías / unidades          E               L        L         L
  Productos y variantes          E               L        —         —
  Recetas                        E               —        —         —
  Insumos (catálogo)             E               —        L         L
  Merma, ajuste, movimientos     E               —        —         E
  Proveedores                    E               —        E         —
  Compras                        E               —        E         —
  Caja                           E               E        —         —
  Medios de pago                 E               L        —         —
  Ventas y ticket                E               E        —         —
  Reporte de ventas              E               —        —         —
  Reporte de inventario          E               —        —         —

El detalle final podrá evolucionar. Como una misma persona puede tener
más de un rol de negocio, V1 asigna **un rol por usuario**; si se
necesita más de uno, se crea un rol compuesto o se amplía el modelo en
una versión futura.

------------------------------------------------------------------------

# 28. Operaciones que deben usar `@Transactional`

``` text
registrarMerma
registrarAjuste
guardar receta
crear / actualizar compra
confirmar compra
abrir caja
cerrar caja
registrarMovimiento (caja)
crear / actualizar venta
confirmar venta
```

También pueden utilizar transacciones los CRUD que realicen varias
operaciones de persistencia.

Reglas:

-   `@Transactional` se coloca **en el Service**, nunca en el Controller
    ni en la UI;
-   las consultas usan `@Transactional(readOnly = true)`;
-   la excepción de negocio (runtime) provoca `ROLLBACK` automático.

------------------------------------------------------------------------

# 29. Reglas específicas para Swing

1.  **No bloquear la interfaz.** Las operaciones pesadas (reportes,
    confirmar venta, listados grandes) se ejecutan con `SwingWorker` y
    no en el hilo de eventos (EDT).
2.  **Actualizar la UI solo en el EDT.** El resultado del `SwingWorker`
    se muestra en `done()`.
3.  **No usar entidades en los modelos de tabla.** `TableModel` trabaja
    con Response DTO.
4.  **Capturar `NegocioException`** en cada acción y mostrar el mensaje
    con `JOptionPane` o un componente de aviso.
5.  **Verificar la sesión al abrir cada pantalla.** Sin sesión se vuelve
    al login.
6.  **Verificar la caja al abrir la pantalla de ventas.** Si no hay caja
    abierta, se muestra el aviso y se deshabilita la confirmación.

------------------------------------------------------------------------

# 30. Operaciones que NO se implementarán en V1

``` text
Eliminación física de usuarios, clientes, productos, insumos,
proveedores, compras o ventas
Anulación de ventas
Anulación de compras
Órdenes de compra y recepciones parciales
Múltiples cajas y múltiples almacenes
Multi-rol por usuario
Facturación electrónica real (SUNAT)
Fidelización, promociones, reservas, delivery
Reportes avanzados y dashboards
```

------------------------------------------------------------------------

# 31. Orden recomendado de implementación

El orden detallado, con los documentos a consultar en cada etapa y el
criterio de terminado, está en el documento 9
(*Orden de Implementación*). Resumen:

  Etapa   Contenido
  ------- ----------------------------------------------------------------
  0       Proyecto y arranque (Spring sin web, H2 en archivo, script `domina-erp-h2.sql`)
  1       Base técnica: `NegocioException`, `SesionUsuario`, DTO y enums comunes, ventana principal
  2       Seguridad: roles, usuarios, login con BCrypt y sesión, menús por rol
  3       Catálogos base: categorías, unidades de medida, medios de pago
  4       Insumos (mantenimiento)
  5       Productos, variantes y recetas
  6       Inventario: movimientos, merma, ajuste, consulta
  7       Clientes y proveedores
  8       Compras: crear y confirmar con entrada de inventario
  9       Caja: abrir, movimientos, cerrar
  10      Ventas: crear/editar, confirmar (pagos, stock, caja) y ticket
  11      Reportes
  12      Pruebas integrales con H2
  13      Migración a PostgreSQL

**Inventario va antes de Compras (etapa 6 antes de la 8)** porque
confirmar una compra genera un movimiento `ENTRADA_COMPRA` y actualiza el
stock mediante el servicio de inventario.

Etapa final (PostgreSQL):

-   cambiar la configuración de conexión (perfil `postgresql`);
-   usar `domina-erp-postgresql.sql`;
-   repetir pruebas de compras, ventas y caja.

Como el Controller y el Service no dependen del motor, el cambio no
altera su código.

------------------------------------------------------------------------

# 32. Arquitectura resultante

``` text
┌──────────────────────────┐
│       Swing / UI         │  ui/<modulo>
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│        Controller        │  <modulo>/controller
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│          Service         │  <modulo>/service
│   @Transactional · Rol   │
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│        Repository        │  <modulo>/repository
│     Spring Data JPA      │
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│     JPA / Hibernate      │  <modulo>/entity
└────────────┬─────────────┘
             ↓
       ┌─────┴─────┐
       ↓           ↓
      H2       PostgreSQL
```

Estructura de paquetes:

``` text
com.domina.erp
│
├── seguridad     (controller, dto, entity, repository, service)
├── clientes
├── catalogo
├── inventario
├── compras
├── caja
├── ventas
├── reportes
│
├── ui            (ventanas y paneles Swing por módulo)
│
└── shared
    ├── config        (configuración Spring, arranque de Swing)
    ├── exception     (NegocioException y derivadas)
    ├── session       (SesionUsuario)
    └── dto           (EstadoRequest, DetalleError)
```

Los `RepositoryImpl` personalizados se crean únicamente cuando una
consulta compleja realmente lo justifique. Para operaciones normales se
utiliza:

``` java
JpaRepository<Entidad, Long>
```

------------------------------------------------------------------------

# 33. Resultado

Este contrato define los Controllers y Services V1 necesarios para
construir un ERP básico pero funcional en Java Swing.

El sistema no se limita a exponer las 21 tablas como CRUD. Las entidades
auxiliares se manipulan dentro de operaciones de negocio coherentes.

Ejemplos:

``` text
detalle_compra
→ pertenece a Compra

detalle_venta
→ pertenece a Venta

pago
→ se registra al confirmar Venta

detalle_receta
→ pertenece a Receta

movimiento_inventario
→ se genera como consecuencia de compras, ventas, mermas o ajustes
```

Esto mantiene la capa de negocio limpia y evita que la interfaz pueda
modificar directamente información sensible del dominio.

------------------------------------------------------------------------

# 34. Cambios respecto al contrato REST anterior

  Elemento anterior                  Reemplazo
  ---------------------------------- -----------------------------------------
  `/api/v1` y rutas HTTP             Métodos de Controller
  `GET / POST / PUT / PATCH`         `listar/obtener`, `crear`, `actualizar`, `cambiarEstado`
  JSON en request y response         Request / Response DTO (los JSON se conservan como ejemplo de campos)
  Códigos HTTP y `ProblemDetails`    Jerarquía `NegocioException`
  `@RestControllerAdvice`            `try/catch` en la UI
  JWT / `auth/me`                    `SesionUsuario` en memoria
  Paginación `?page&size&sort`       `Pageable` / `Page`
  Filtros en URL                     Objetos `...Filtro`
  React / frontend moderno           Java Swing
  `Service` + `ServiceImpl`          `@Service` directo
  Solo PostgreSQL                    H2 inicial, PostgreSQL final
  Ticket como endpoint               `TicketResponse` mostrado/impreso por Swing

------------------------------------------------------------------------

# 35. Próximo paso

Con este contrato definido, la arquitectura (doc 8), el modelo físico
(doc 6), los scripts SQL y el orden de implementación (doc 9), el
siguiente paso es crear el proyecto Spring y empezar por la **Etapa 0**
del doc 9.

Antes de empezar se confirman los puntos listados en la sección 7 del
doc 9 (Flyway o inicializador propio, matriz de permisos y tipo de
fecha en entidad y DTO).
