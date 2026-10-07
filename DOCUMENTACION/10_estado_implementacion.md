# Estado de Implementación

## ERP -- Domina Café de Especialidad

**Documento de seguimiento.** Registra el avance real del código
respecto al orden del doc 9 y las decisiones tomadas durante la
implementación.

Última actualización: Etapa 2 terminada.

------------------------------------------------------------------------

# 1. Estado por etapa

  Etapa   Contenido                                Estado
  ------- ---------------------------------------- -----------------------
  0       Proyecto y arranque                      Terminada
  1       Base técnica compartida                  Terminada
  2       Seguridad (CU-01, CU-02)                 Terminada
  3       Catálogos base                           Pendiente
  4       Insumos                                  Pendiente
  5       Productos, variantes y recetas           Pendiente
  6       Inventario                               Pendiente
  7       Clientes y proveedores                   Pendiente
  8       Compras                                  Pendiente
  9       Caja                                     Pendiente
  10      Ventas                                   Pendiente
  11      Reportes                                 Pendiente
  12      Pruebas integrales (H2)                  Pendiente
  13      Migración a PostgreSQL                   Pendiente

------------------------------------------------------------------------

# 2. Decisiones tomadas

-   **Ejecución del script:** Flyway, con migración por perfil
    (`db/migration/h2/V1__esquema_inicial.sql`). Doc 8, sección 7.3.
-   **Roles por usuario:** un rol por usuario en V1 (`usuario.id_rol`,
    FK `NOT NULL`). Si se requieren varias funciones, se usa un rol
    compuesto o se amplía el modelo en una versión futura.
-   **Administrador:** no es superusuario. Se respeta la matriz de
    permisos (doc 7, sección 27.2); `SesionUsuario.requerirRol` es
    estricto, sin bypass.
-   **Constantes de rol:** `com.domina.erp.seguridad.Roles`
    (`ADMINISTRADOR`, `CAJERO`, `COMPRAS`, `ALMACEN`).
-   **Fechas:** `OffsetDateTime` en entidades; `LocalDateTime` en DTO.
-   **Ventanas Swing:** beans de Spring anotados con `@Lazy` (un `JFrame`
    se instancia solo al pedirlo, para no romper los tests en modo
    headless).

------------------------------------------------------------------------

# 3. Convenciones de código

-   Paquetes por módulo y, dentro, por capa (`entity`, `repository`,
    `dto`, `service`, `controller`); lo transversal en `shared`.
-   Excepciones de negocio: `NegocioException` y derivadas en
    `shared.exception`.
-   Validación de Request DTO: `shared.validation.Validador` (Jakarta
    Validation) que lanza `ValidacionException` con `DetalleError` por
    campo.
-   Errores en la UI: `ui.comun.Dialogos.mostrarError`.
-   Diseño: tokens en `ui.comun.theme` (`Colores`, `Fuentes`,
    `Metricas`) con paleta de cafetería.
-   Entidades con Lombok `@Getter`, `@Setter`, `@NoArgsConstructor`
    (no `@Data`).
-   `@Transactional` en el Service, nunca en Controller ni UI.

------------------------------------------------------------------------

# 4. Avance de la Etapa 2

-   **2.1 Terminada.** Entidades `Rol` y `Usuario` + `RolRepository` y
    `UsuarioRepository` (mapeo validado por Hibernate con
    `ddl-auto=validate`).
-   **2.2 Terminada.** DTOs de seguridad (`LoginRequest`, `RolRequest`,
    `RolResponse`, `RolResumenResponse`, `UsuarioCreateRequest`,
    `UsuarioUpdateRequest`, `UsuarioResponse`, `UsuarioFiltro`,
    `CambioPasswordRequest`).
-   **2.3 Terminada.** `RolService/Controller` y
    `UsuarioService/Controller` con reglas y `@Transactional`, y
    `CryptoConfig` (bean `BCryptPasswordEncoder`).
-   **2.4 Terminada.** `AuthService/Controller` (`iniciarSesion`,
    `cerrarSesion`, `usuarioActual`) y seed del administrador inicial.
    Credenciales por defecto: **`admin` / `admin123`**. Las pruebas usan
    H2 en memoria (`src/test/resources/application-h2.properties`).
-   **2.5 Terminada.** UI de login, usuarios y roles.
    -   **2.5a Terminada.** `VentanaPrincipal` con sidebar de módulos y
        `PaginaMenu` (menú por rol); estructura documentada en el doc 11.
    -   **2.5b Terminada.** Login real conectado a `AuthController`; abre
        `VentanaPrincipal` y permite cerrar sesión.
    -   **2.5c Terminada.** Pantalla de roles (`VentanaRoles` +
        `FormularioRol` + `RolTableModel`).
    -   **2.5d Terminada.** Pantalla de usuarios (`VentanaUsuarios` +
        `FormularioUsuario` + `UsuarioTableModel`), con filtros y
        paginación.
    -   Interfaz `ui.comun.PantallaModulo` para registrar pantallas en la
        ventana principal.

-   **2.6 Terminada.** Pruebas de `AuthService`, `UsuarioService` y
    `RolService` (24 pruebas en total en el proyecto).
-   Criterio de terminado cumplido: login con el administrador, creación
    de usuario y validación de contraseña con hash BCrypt (nunca en texto
    plano), usuario inactivo rechazado y reglas de rol/usuario cubiertas.
