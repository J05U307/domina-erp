# Estructura de Menús y Ventana Principal

## ERP -- Domina Café de Especialidad

**Documento de interfaz.** Define los módulos del sistema, las páginas
de cada módulo y qué roles ven cada página. Es la base del sidebar de la
ventana principal (`ui.comun.VentanaPrincipal`).

Última actualización: Etapa 2.

------------------------------------------------------------------------

# 1. Concepto

La ventana principal es un sidebar moderno con **módulos**. Cada módulo
agrupa **sus propias páginas**; no se combinan módulos entre sí. Al
iniciar sesión, el sidebar se **construye según el rol** del usuario:
solo aparecen los módulos y páginas permitidos.

-   Un módulo se muestra si el rol tiene al menos una de sus páginas.
-   Dentro del módulo, solo se muestran las páginas permitidas.
-   Si un módulo queda sin páginas, no se muestra.
-   La página inicial es la primera página visible.

La fuente de permisos es la matriz del doc 7, sección 27.2. La definición
en código está en `ui.comun.menu.PaginaMenu`.

------------------------------------------------------------------------

# 2. Módulos y páginas

  Módulo       Página                    Card (enum)          Roles que la ven
  ------------ ------------------------- -------------------- ----------------------------
  Ventas       Punto de Venta            `POS_VENTAS`         CAJERO
  Ventas       Historial de Ventas       `HISTORIAL_VENTAS`   ADMINISTRADOR, CAJERO
  Caja         Apertura y Cierre         `CAJA_APERTURA`      CAJERO
  Caja         Movimientos de Caja       `CAJA_MOVIMIENTOS`   CAJERO, ADMINISTRADOR
  Catálogo     Categorías                `CATEGORIAS`         ADMINISTRADOR, CAJERO, COMPRAS, ALMACEN
  Catálogo     Productos y Variantes     `PRODUCTOS`          ADMINISTRADOR, CAJERO
  Catálogo     Recetas                   `RECETAS`            ADMINISTRADOR
  Inventario   Insumos                   `INSUMOS`            ADMINISTRADOR, COMPRAS, ALMACEN
  Inventario   Unidades de Medida        `UNIDADES`           ADMINISTRADOR, CAJERO, COMPRAS, ALMACEN
  Inventario   Movimientos               `MOVIMIENTOS`        ADMINISTRADOR, ALMACEN
  Inventario   Mermas y Ajustes          `MERMAS_AJUSTES`     ADMINISTRADOR, ALMACEN
  Compras      Proveedores               `PROVEEDORES`        ADMINISTRADOR, COMPRAS
  Compras      Registrar Compra          `COMPRAS`            ADMINISTRADOR, COMPRAS
  Clientes     Clientes                  `CLIENTES`           ADMINISTRADOR, CAJERO
  Reportes     Reporte de Ventas         `REPORTE_VENTAS`     ADMINISTRADOR
  Reportes     Reporte de Inventario     `REPORTE_INVENTARIO` ADMINISTRADOR
  Seguridad    Usuarios                  `USUARIOS`           ADMINISTRADOR
  Seguridad    Roles                     `ROLES`              ADMINISTRADOR
  Configuración Medios de Pago           `MEDIOS_PAGO`        ADMINISTRADOR, CAJERO

> Nota: en las filas de "solo consulta" (`L` en la matriz) la pantalla
> debe abrir en modo lectura; la escritura se reserva al rol con `E`.

------------------------------------------------------------------------

# 3. Menú resultante por rol

-   **ADMINISTRADOR:** Historial de Ventas, Movimientos de Caja,
    Categorías, Productos y Variantes, Recetas, Insumos, Unidades de
    Medida, Movimientos, Mermas y Ajustes, Proveedores, Registrar
    Compra, Clientes, Reporte de Ventas, Reporte de Inventario, Usuarios,
    Roles, Medios de Pago.
-   **CAJERO:** Punto de Venta, Historial de Ventas, Apertura y Cierre,
    Movimientos de Caja, Categorías, Productos y Variantes, Unidades de
    Medida, Clientes, Medios de Pago.
-   **COMPRAS:** Categorías, Insumos, Unidades de Medida, Proveedores,
    Registrar Compra.
-   **ALMACEN:** Categorías, Insumos, Unidades de Medida, Movimientos,
    Mermas y Ajustes.

------------------------------------------------------------------------

# 4. Elementos de la ventana

-   **Sidebar (izquierda):** branding, grupos de módulos en acordeón y
    páginas, y pie con estado del sistema.
-   **Topbar (superior):** título de la página activa; a la derecha,
    avatar con iniciales, nombre, rol y menú con *Cerrar sesión*.
-   **Contenido (centro):** `CardLayout`; cada página registra su panel
    con la clave del enum `PaginaMenu`.
-   **Cerrar sesión:** cierra la sesión en memoria y vuelve al login.

------------------------------------------------------------------------

# 5. Implementación

-   Estructura del menú: `com.domina.erp.ui.comun.menu.PaginaMenu`.
-   Ventana principal: `com.domina.erp.ui.comun.VentanaPrincipal`
    (bean `@Lazy`; `abrir()` reconstruye el menú según el rol).
-   Tokens visuales: `com.domina.erp.ui.comun.theme` (`Colores`,
    `Fuentes`, `Metricas`).
-   Las páginas se reemplazan por pantallas reales en cada etapa; hasta
    entonces muestran un placeholder.
-   Pantallas implementadas hasta la Etapa 6: `USUARIOS`, `ROLES`,
    `CATEGORIAS`, `PRODUCTOS`, `RECETAS`, `UNIDADES`, `INSUMOS`,
    `MOVIMIENTOS`, `MERMAS_AJUSTES`, `MEDIOS_PAGO`. El resto son
    placeholders.
-   Las pantallas de catálogos abren en modo lectura si el rol no tiene
    permiso de escritura (botones de alta/edición/estado deshabilitados).
