# Arquitectura del Proyecto

## ERP -- Domina Café de Especialidad

**Proyecto:** ERP básico para Domina -- Café de Especialidad\
**Tipo de aplicación:** Escritorio (Java Swing)\
**Framework:** Spring Boot sin servidor web\
**Persistencia:** Spring Data JPA + Hibernate\
**Base de datos:** H2 (etapa inicial) → PostgreSQL (etapa final)\
**Versión:** V1

> Este documento reemplaza al borrador anterior de arquitectura. Está
> alineado con el alcance (doc 1), los casos de uso (docs 2 y 3), los
> modelos (docs 4, 5 y 6), el contrato de controladores y servicios
> (doc 7) y los scripts SQL.

------------------------------------------------------------------------

# 1. Visión general

Aplicación de escritorio de un solo proceso, organizada por capas, con
separación clara entre interfaz, lógica de negocio y acceso a datos.

``` text
┌──────────────────────────┐
│       Swing / UI         │
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│        Controller        │
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│          Service         │
│  reglas · @Transactional │
│     permisos por rol     │
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│        Repository        │
│     Spring Data JPA      │
└────────────┬─────────────┘
             ↓
┌──────────────────────────┐
│     JPA / Hibernate      │
│         Entity           │
└────────────┬─────────────┘
             ↓
       ┌─────┴─────┐
       ↓           ↓
      H2       PostgreSQL
   Inicial       Final
```

Decisiones principales:

-   Spring Boot se utiliza solo como **contenedor de inyección de
    dependencias, configuración y transacciones**. No hay servidor web.
-   No existen `@RestController`, endpoints, JSON, JWT ni API HTTP.
-   La UI no accede nunca a Repository ni a entidades JPA.
-   Un único conjunto de Controller, Service y Repository funciona con
    H2 y con PostgreSQL.

------------------------------------------------------------------------

# 2. Tecnologías

  Tecnología                  Uso
  --------------------------- ------------------------------------------
  Java                        Lenguaje (versión LTS reciente, 21)
  Spring Boot                 Contenedor, configuración, transacciones
  Spring Data JPA             Repositories
  Hibernate                   Implementación JPA / ORM
  Jakarta Validation          Validación de Request DTO
  `spring-security-crypto`    Hash de contraseñas con BCrypt
  Lombok                      Reducción de código repetitivo
  Java Swing                  Interfaz gráfica
  H2                          Base de datos local inicial
  PostgreSQL                  Base de datos final
  Maven o Gradle              Gestión de dependencias

Dependencias principales:

``` text
spring-boot-starter-data-jpa
spring-boot-starter-validation
spring-security-crypto
com.h2database:h2
org.postgresql:postgresql
org.projectlombok:lombok
```

**No se incluyen:**

``` text
spring-boot-starter-web
spring-boot-starter-security
```

------------------------------------------------------------------------

# 3. Arranque de la aplicación

Spring Boot debe iniciarse **sin modo web** y **sin modo headless**,
para poder abrir ventanas Swing.

``` java
@SpringBootApplication
public class DominaErpApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext ctx =
            new SpringApplicationBuilder(DominaErpApplication.class)
                .web(WebApplicationType.NONE)
                .headless(false)
                .run(args);

        SwingUtilities.invokeLater(() ->
            ctx.getBean(VentanaLogin.class).setVisible(true));
    }
}
```

Reglas:

-   Spring se inicia en el hilo `main`.
-   Toda ventana Swing se crea y se muestra dentro del **hilo de
    eventos (EDT)** con `SwingUtilities.invokeLater`.
-   Al cerrar la ventana principal se cierra el contexto de Spring
    (`ctx.close()`), lo que cierra la conexión a la base de datos.

------------------------------------------------------------------------

# 4. Capas

## 4.1 UI -- Swing

Responsabilidades:

-   ventanas, formularios, tablas, botones;
-   validación visual rápida (campo vacío, número inválido);
-   mostrar mensajes y errores;
-   control de menús y botones según el rol de la sesión.

Reglas:

-   **No accede a Repository ni a entidades.** Trabaja solo con Request
    y Response DTO.
-   **No contiene reglas de negocio.**
-   Cada ventana recibe por constructor los Controller que necesita; las
    ventanas principales se declaran como beans de Spring para que la
    inyección funcione.
-   Las operaciones lentas se ejecutan con `SwingWorker` (ver sección
    9).

## 4.2 Controller

Conecta la interfaz con la lógica de negocio.

Responsabilidades:

-   recibir la acción desde Swing;
-   invocar al Service;
-   devolver el resultado (Response DTO, `Page`, `List`) a la interfaz.

Es una clase Spring normal:

``` java
@Component
public class VentaController {

    private final VentaService ventaService;

    public VentaResponse confirmar(Long id, ConfirmarVentaRequest request) {
        return ventaService.confirmar(id, request);
    }
}
```

Reglas:

-   Sin `@RestController`, `@RequestMapping` ni `ResponseEntity`.
-   Sin reglas de negocio.
-   Sin acceso a Repository.

## 4.3 Service

Aquí está la lógica del sistema.

Responsabilidades:

-   reglas de negocio y validaciones;
-   control de permisos por rol (`SesionUsuario.requerirRol`);
-   operaciones entre varias entidades;
-   control de transacciones (`@Transactional`);
-   construcción de los Response DTO.

Reglas:

-   Se utilizan clases `@Service` directas, **sin `ServiceImpl`**.
-   `@Transactional` va en el Service, nunca en el Controller ni en la
    UI. Las consultas usan `readOnly = true`.
-   Los Service pueden invocarse entre sí cuando una operación cruza
    módulos (por ejemplo, la venta usa el servicio de inventario).
-   El Response DTO se arma **dentro** de la transacción para evitar
    `LazyInitializationException`.
-   Los errores se comunican con `NegocioException` y sus derivadas (ver
    doc 7, sección 3).

## 4.4 Repository

Acceso a datos con **Spring Data JPA**.

``` java
public interface ProductoRepository
        extends JpaRepository<Producto, Long> {
}
```

Reglas:

-   Un solo Repository por entidad.
-   **No existen repositories distintos para H2 y PostgreSQL.**
-   Las consultas se escriben en JPQL o con métodos derivados; se evita
    SQL nativo para no atarse a un motor.
-   El bloqueo de existencias al confirmar una venta usa
    `@Lock(LockModeType.PESSIMISTIC_WRITE)` sobre el Repository de
    insumos (Hibernate lo traduce a `FOR UPDATE` en ambos motores).

## 4.5 Entity

Representa las tablas mediante JPA.

Anotaciones habituales:

``` text
@Entity  @Table  @Id  @GeneratedValue(strategy = GenerationType.IDENTITY)
@Column  @ManyToOne  @OneToMany  @Enumerated(EnumType.STRING)
```

Reglas de mapeo (alineadas con el modelo físico):

  Columna / concepto            Tipo Java
  ----------------------------- ------------------------------------------
  `BIGINT ... IDENTITY`         `Long` con `GenerationType.IDENTITY`
  `NUMERIC(p,s)`                `BigDecimal`
  `VARCHAR` de estado o tipo    `enum` con `@Enumerated(EnumType.STRING)`
  `TIMESTAMP WITH TIME ZONE`    `OffsetDateTime`
  `FK`                          `@ManyToOne(fetch = LAZY)`

Reglas de Lombok en entidades:

-   usar `@Getter`, `@Setter`, `@NoArgsConstructor`;
-   **no usar `@Data`** (su `equals/hashCode/toString` genera problemas
    con relaciones lazy y bucles);
-   si se necesita `equals/hashCode`, basarlos en el `id`.

## 4.6 DTO

Se utilizan para separar la interfaz de las entidades.

-   Request: datos que envía la UI (`...Request`, `...Filtro`).
-   Response: datos que recibe la UI (`...Response`).
-   Se recomienda usar `record` de Java por ser inmutables.
-   No se crean DTO innecesarios para catálogos simples.
-   El detalle por módulo está en el doc 7.

------------------------------------------------------------------------

# 5. Estructura de paquetes

Organización **por módulo** y, dentro de cada uno, por capa.

``` text
com.domina.erp
│
├── DominaErpApplication
│
├── seguridad       (controller, dto, entity, repository, service)
├── clientes
├── catalogo        (categorías, productos, variantes, recetas)
├── inventario      (unidades, insumos, movimientos)
├── compras         (proveedores y compras)
├── caja
├── ventas          (ventas, pagos, medios de pago, ticket)
├── reportes
│
├── ui
│   ├── comun       (ventana principal, componentes reutilizables)
│   ├── seguridad
│   ├── clientes
│   ├── catalogo
│   ├── inventario
│   ├── compras
│   ├── caja
│   ├── ventas
│   └── reportes
│
└── shared
    ├── config      (configuración Spring)
    ├── exception   (NegocioException y derivadas)
    ├── session     (SesionUsuario)
    └── dto         (EstadoRequest, DetalleError)
```

Los módulos corresponden a los del alcance (doc 1) y a los controllers
del doc 7.

------------------------------------------------------------------------

# 6. Sesión de usuario y seguridad

No hay token ni Spring Security.

-   El login valida usuario, estado y contraseña (BCrypt contra
    `password_hash`).
-   El usuario autenticado se guarda en el bean `SesionUsuario`
    (memoria).
-   La UI oculta o deshabilita opciones según el rol.
-   El Service verifica el rol en cada operación
    (`sesionUsuario.requerirRol(...)`), de modo que la seguridad no
    dependa solo de la interfaz.
-   Los roles son `ADMINISTRADOR`, `CAJERO`, `COMPRAS` y `ALMACEN`. La
    matriz de permisos está en el doc 7, sección 27.
-   El usuario administrador inicial se crea desde Java, con hash
    BCrypt, la primera vez que se arranca con la tabla `usuario` vacía.

------------------------------------------------------------------------

# 7. Persistencia

``` text
Service
  ↓
Repository (Spring Data JPA)
  ↓
JPA / Hibernate
  ↓
H2  |  PostgreSQL
```

JPA es la especificación y Hibernate la implementación.

## 7.1 Hibernate no crea ni modifica la estructura

``` properties
spring.jpa.hibernate.ddl-auto=validate
```

La estructura de la base de datos pertenece a los scripts SQL. Hibernate
solo valida que las entidades coincidan con las tablas.

## 7.2 Scripts SQL

Un script por motor, con la misma estructura lógica (21 tablas):

``` text
src/main/resources/db/
├── domina-erp-h2.sql
└── domina-erp-postgresql.sql
```

Diferencias entre ambos:

-   el script de H2 no usa `BEGIN` / `COMMIT`;
-   la regla *una sola sesión de caja abierta* se implementa en
    PostgreSQL con un índice único parcial y en H2 con una columna
    generada (`abierta_unica`) y un índice único normal.

## 7.3 Ejecución del script (decisión: Flyway)

Con `ddl-auto=validate` la estructura debe existir antes de que
Hibernate valide. Como H2 en modo archivo conserva los datos, el script
**no debe ejecutarse en cada arranque**. Opciones evaluadas:

1.  **Flyway** (recomendada): una migración inicial por motor (por
    ejemplo `db/migration/h2` y `db/migration/postgresql`, elegida por
    perfil). Se ejecuta una sola vez y queda versionada. Requiere quitar
    `BEGIN` / `COMMIT` del script de PostgreSQL y agregar la dependencia
    de Flyway.
2.  **Inicializador propio**: una clase que, al arrancar, comprueba si
    existen las tablas y, si no, ejecuta el script correspondiente con
    `ResourceDatabasePopulator`. Sin dependencias nuevas, pero se
    mantiene manualmente.

**Decisión tomada (Etapa 0): Flyway.** Estado actual:

-   dependencia `spring-boot-starter-flyway` en el `pom.xml`;
-   migración `src/main/resources/db/migration/h2/V1__esquema_inicial.sql`
    (21 tablas + datos base);
-   `application-h2.properties` define
    `spring.flyway.locations=classpath:db/migration/h2`;
-   la migración ya se aplicó en `data/domina_erp.mv.db` (existe
    `flyway_schema_history`); Hibernate valida las entidades contra el
    esquema migrado.

------------------------------------------------------------------------

# 8. Bases de datos

## 8.1 Primera etapa -- H2

H2 como base local en **modo archivo**, para que los datos persistan:

``` text
data/
└── domina_erp.mv.db
```

Ventajas:

-   no requiere instalar un servidor;
-   es portable;
-   se integra directamente con Java y Spring;
-   los datos permanecen después de cerrar la aplicación;
-   permite construir y probar toda la arquitectura desde el inicio.

Limitación: H2 en modo archivo admite **un solo proceso** a la vez. Es
suficiente para un único equipo. Si se necesitan varias cajas o equipos
simultáneos, hay que pasar a PostgreSQL.

## 8.2 Segunda etapa -- PostgreSQL

PostgreSQL como base final. El código Java no cambia; solo cambian la
conexión y el script.

## 8.3 Configuración por perfiles

``` text
src/main/resources/
├── application.properties
├── application-h2.properties
└── application-postgresql.properties
```

`application.properties` (común):

``` properties
spring.main.web-application-type=none
spring.main.headless=false
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.profiles.active=h2
```

`application-h2.properties`:

``` properties
spring.datasource.url=jdbc:h2:file:./data/domina_erp;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH
spring.datasource.username=sa
spring.datasource.password=
```

`application-postgresql.properties`:

``` properties
spring.datasource.url=jdbc:postgresql://localhost:5432/domina_erp
spring.datasource.username=...
spring.datasource.password=...
```

El paso de H2 a PostgreSQL consiste en cambiar el perfil activo y
cargar la estructura con el script correspondiente.

------------------------------------------------------------------------

# 9. Reglas específicas para Swing

1.  **No bloquear la interfaz.** Reportes, listados grandes y
    confirmaciones (venta, compra, cierre de caja) se ejecutan con
    `SwingWorker`, no en el EDT.
2.  **Actualizar componentes solo en el EDT.** El resultado del
    `SwingWorker` se muestra en `done()`.
3.  **Los modelos de tabla usan Response DTO**, nunca entidades.
4.  **Capturar `NegocioException`** en cada acción y mostrar el mensaje
    con un diálogo.
5.  **Verificar la sesión** al abrir cada pantalla; sin sesión se vuelve
    al login.
6.  **Verificar la caja** al abrir la pantalla de ventas; sin sesión de
    caja abierta se deshabilita la confirmación.
7.  Evitar doble clic en botones críticos (confirmar venta, cerrar
    caja): deshabilitar el botón mientras corre el `SwingWorker`.

------------------------------------------------------------------------

# 10. Manejo de errores y registro

-   Errores de negocio: `NegocioException` y derivadas, mostradas al
    usuario (ver doc 7, sección 3).
-   Errores técnicos inesperados: mensaje genérico al usuario y detalle
    en el log.
-   Registro de eventos con el logging estándar de Spring Boot (SLF4J),
    escrito a archivo en la carpeta `logs/`.

------------------------------------------------------------------------

# 11. Pruebas

-   Los Service son la capa principal a probar (reglas de negocio y
    transacciones).
-   Las pruebas usan H2 en memoria con el mismo script de estructura.
-   Casos críticos a cubrir: confirmar venta (stock, pagos, caja),
    confirmar compra, cierre de caja, merma y ajuste.
-   Las pruebas de la UI Swing son manuales en V1.

------------------------------------------------------------------------

# 12. Fuera de alcance de esta arquitectura (V1)

``` text
API HTTP / REST
Servidor de aplicaciones o despliegue web
Microservicios
Múltiples sucursales
Sincronización entre equipos
Spring Security completo
```

------------------------------------------------------------------------

# 13. Resumen

``` text
Swing  →  Controller  →  Service  →  Repository  →  JPA / Hibernate  →  H2 / PostgreSQL
```

  Aspecto               Decisión
  --------------------- ---------------------------------------------
  Tipo de aplicación    Escritorio, Java Swing
  Spring                Boot sin web, `headless=false`
  Comunicación UI       Llamadas directas a Controller
  Lógica de negocio     Service con `@Transactional`
  Datos                 Spring Data JPA + Hibernate, `validate`
  DTO                   Request/Response, `record`, armados en Service
  Errores               `NegocioException` y derivadas
  Sesión                `SesionUsuario` en memoria + BCrypt
  Base inicial          H2 en archivo
  Base final            PostgreSQL
  Scripts               `domina-erp-h2.sql` y `domina-erp-postgresql.sql`
  Hilos                 UI en el EDT, operaciones largas en `SwingWorker`
