# 02 · Sistema de diseño y tokens

Objetivo: que **toda la app se vea como una sola cosa** y que cambiar
el color base, la fuente o el modo claro/oscuro se haga **tocando un
solo archivo**.

------------------------------------------------------------------------

# 1. Cómo funciona el CSS en JavaFX (lo necesario)

-   JavaFX usa su propio CSS: propiedades con prefijo `-fx-`
    (`-fx-background-color`, `-fx-padding`, `-fx-background-radius`,
    `-fx-font-size`, `-fx-spacing`).
-   **Variables ("looked-up colors"):** se declaran en `.root` y se usan
    por nombre. Solo sirven para **colores y pinturas** (incluidos
    degradados).

    ``` css
    .root { -dm-primario: #8B5E34; }
    .boton-primario { -fx-background-color: -dm-primario; }
    ```

-   **Tamaños:** no se pueden poner en variables. Se resuelve así:
    -   El tamaño base de letra se define una vez en `.root`
        (`-fx-font-size: 14px`).
    -   Todo lo demás se escribe en **`em`** (relativo a esa letra):
        `-fx-padding: 0.75em 1em;`. Cambiar la letra base escala toda la
        app.
    -   Los radios y espacios fijos se definen **una sola vez por
        componente** en `componentes.css`, no en cada pantalla.
    -   Para código Java existe la clase `Tokens` con la misma escala de
        espacios (para `setSpacing`, `Insets`).
-   No hay flexbox ni grid CSS: el layout se hace con `HBox`, `VBox`,
    `GridPane`, `BorderPane`, `FlowPane`, `StackPane`.
-   JavaFX 23 soporta **transiciones CSS** (doc 03).

------------------------------------------------------------------------

# 2. Archivos CSS y orden de carga

``` text
1. Tema base AtlantaFX (PrimerLight o PrimerDark)   ← lo carga Application.setUserAgentStylesheet
2. tokens-claro.css  ó  tokens-oscuro.css          ← ÚNICO lugar con colores
3. base.css                                         ← .root, tipografía, scrollbars, foco
4. componentes.css                                  ← un bloque por componente de la librería
5. utilidades.css                                   ← clases cortas tipo Tailwind
```

-   **Cambiar el color de la marca = editar `tokens-claro.css` y
    `tokens-oscuro.css`.** Nada más.
-   Cambiar de tema claro a oscuro = cambiar el tema base de AtlantaFX y
    el archivo de tokens (lo hace la clase `Tema`, con animación, doc
    03).
-   **Prohibido** `setStyle("-fx-background-color: ...")` con colores en
    las pantallas. `setStyle` solo se acepta dentro de componentes para
    valores dinámicos (por ejemplo, el ancho de la `BarraStock`).

------------------------------------------------------------------------

# 3. Tokens de color

Se parte de la paleta café que ya existe en `ui/comun/theme/Colores.java`
y se organiza en **tokens semánticos** (por función, no por color).

## 3.1 Tokens propios (`-dm-*`)

  Token                     Uso                                       Claro       Oscuro
  ------------------------- ----------------------------------------- ----------- -----------
  `-dm-fondo`               Fondo de la app                           `#F6EFE6`   `#17100B`
  `-dm-superficie`          Tarjetas, tablas, modales                 `#FFFFFF`   `#221812`
  `-dm-superficie-alta`     Hover de filas, menús, campos             `#FBF6EF`   `#2C2018`
  `-dm-borde`               Bordes y divisores                        `#E4D6C3`   `#3A2B20`
  `-dm-borde-fuerte`        Borde de campos y foco suave              `#CDB89F`   `#55402F`
  `-dm-texto`               Texto principal                           `#2B1B12`   `#F2E8DC`
  `-dm-texto-secundario`    Subtítulos, etiquetas                     `#4A3428`   `#D4C3B0`
  `-dm-texto-muted`         Ayudas, placeholders, metadatos           `#8A7565`   `#9C8774`
  `-dm-primario`            Acción principal, foco, selección         `#8B5E34`   `#C8935A`
  `-dm-primario-hover`      Hover del primario                        `#A9773F`   `#D9A56C`
  `-dm-primario-presionado` Presionado                                `#6E4726`   `#B07D47`
  `-dm-primario-suave`      Fondo de selección, chips activos         `#F1E4D3`   `#3A2A1C`
  `-dm-texto-sobre-primario` Texto encima del primario                `#FFFFFF`   `#1A120C`
  `-dm-exito` / `-dm-exito-suave`             Activo, entradas, OK      `#4F7F33` / `#E5F0DC`   `#7FB65E` / `#1F2E17`
  `-dm-advertencia` / `-dm-advertencia-suave` Bajo stock, borradores    `#B87A1E` / `#FBEBD0`   `#E0A84A` / `#33260F`
  `-dm-peligro` / `-dm-peligro-suave`         Errores, salidas, borrar  `#A83A2C` / `#F7DEDA`   `#E0705F` / `#3A1A15`
  `-dm-info` / `-dm-info-suave`               Información               `#2F6F8F` / `#DCEBF3`   `#6FB0D2` / `#132A36`
  `-dm-sidebar`             Fondo del sidebar                         `#2B1B12`   `#120C08`
  `-dm-sidebar-hover`       Hover en sidebar                          `#573B29`   `#2A1D14`
  `-dm-sidebar-texto`       Texto del sidebar                         `#E8D9C7`   `#E8D9C7`
  `-dm-sidebar-muted`       Títulos de grupo en sidebar               `#B8A28C`   `#8F7B68`
  `-dm-sombra`              Color de sombras                          `rgba(43,27,18,0.12)` `rgba(0,0,0,0.45)`
  `-dm-velo`                Fondo oscurecido detrás de modales        `rgba(23,16,11,0.45)` `rgba(0,0,0,0.6)`

> Los valores son la propuesta inicial; se ajustan en la Galería de
> componentes (doc 05) revisando contraste. Regla: texto normal con
> contraste ≥ 4.5:1 contra su fondo.

## 3.2 Conexión con AtlantaFX

Los controles de AtlantaFX usan sus propias variables. En
`tokens-*.css` se **redirigen a las nuestras**, para que botones,
campos y tablas del tema tomen la marca automáticamente:

``` css
.root {
  /* tokens propios */
  -dm-primario: #8B5E34;
  /* ... */

  /* puente hacia AtlantaFX */
  -color-accent-emphasis: -dm-primario;
  -color-accent-fg:       -dm-primario;
  -color-accent-muted:    -dm-primario-suave;
  -color-accent-subtle:   -dm-primario-suave;
  -color-bg-default:      -dm-superficie;
  -color-bg-subtle:       -dm-superficie-alta;
  -color-fg-default:      -dm-texto;
  -color-fg-muted:        -dm-texto-muted;
  -color-border-default:  -dm-borde;
  -color-success-fg:      -dm-exito;
  -color-danger-fg:       -dm-peligro;
  -color-warning-fg:      -dm-advertencia;
}
```

Verificar en la Fase 1 la lista exacta de variables de AtlantaFX
(`-color-*`) y completar el puente.

------------------------------------------------------------------------

# 4. Tipografía

-   Familia: **Inter** (empaquetada). Respaldo: `"Segoe UI", "Noto Sans", sans-serif`.
-   Tamaño base (`.root`): **14px**. Todo lo demás en `em`.
-   Números en tablas y totales con cifras tabulares si la fuente lo
    permite (alinear dígitos).

  Clase CSS          Tamaño     Peso       Uso
  ------------------ ---------- ---------- ---------------------------------------
  `.texto-display`   2.25em     Bold       Número grande de KPI, total del POS
  `.texto-titulo`    1.5em      SemiBold   Título de página
  `.texto-subtitulo` 1.15em     SemiBold   Títulos de tarjeta, modal, sección
  `.texto-cuerpo`    1em        Regular    Texto normal
  `.texto-etiqueta`  0.875em    Medium     Etiquetas de campos, encabezados de tabla
  `.texto-pequeno`   0.8em      Regular    Ayudas, metadatos, badges

------------------------------------------------------------------------

# 5. Espacios, radios y sombras

Escala única de espacios (múltiplos de 4 px). En CSS se usa con `em`
equivalentes; en Java, con `Tokens.ESPACIO_*`.

  Token        px    em (base 14)   Uso típico
  ------------ ----- -------------- ------------------------------------
  `XS`         4     0.29em         Ícono con texto
  `SM`         8     0.57em         Entre botones, dentro de chips
  `MD`         12    0.86em         Padding de campos y celdas
  `LG`         16    1.14em         Padding de tarjetas, gap de formularios
  `XL`         24    1.71em         Padding de página, entre secciones
  `XXL`        32    2.29em         Separación grande, login

  Radio              Valor   Uso
  ------------------ ------- -----------------------------
  `radio-sm`         6px     Badges, chips, checkboxes
  `radio-md`         10px    Botones, campos
  `radio-lg`         14px    Tarjetas, tablas, modales
  `radio-completo`   999px   Avatares, switches, pills

  Sombra             Uso
  ------------------ ------------------------------------------
  `sombra-1`         Tarjetas en reposo (muy suave)
  `sombra-2`         Tarjetas en hover, menús desplegables
  `sombra-3`         Modales, drawers, toasts

Las sombras se definen con `dropshadow(gaussian, -dm-sombra, radio, 0, 0, offsetY)`.

------------------------------------------------------------------------

# 6. Clases utilitarias (`utilidades.css`)

Pocas y útiles; no se trata de copiar Tailwind entero.

-   Espaciado: `.p-sm .p-md .p-lg .p-xl`, `.gap-sm .gap-md .gap-lg` (para `HBox`/`VBox` con `-fx-spacing`).
-   Texto: `.texto-muted .texto-secundario .texto-exito .texto-peligro .texto-advertencia .negrita .alinear-derecha`.
-   Superficies: `.superficie .superficie-alta .tarjeta .redondeado-lg .sombra-1 .sombra-2`.
-   Estados: `.oculto` (no visible y no ocupa espacio; en Java con
    `setVisible(false)` + `setManaged(false)`).

------------------------------------------------------------------------

# 7. Íconos

-   Pack **Feather** de Ikonli (trazo fino y moderno). Si falta un ícono
    se usa Material2 Outlined.
-   Tamaños: 16 px (en botones y tablas), 20 px (sidebar), 32–48 px
    (estados vacíos, tarjetas).
-   El color del ícono hereda el del texto (`-fx-icon-color`).
-   La clase `Iconos` centraliza los usados (`Iconos.EDITAR`,
    `Iconos.ELIMINAR`, `Iconos.BUSCAR`, `Iconos.MAS`, ...) para que
    "editar" sea **el mismo ícono en toda la app**.

Íconos sugeridos por página del menú: Inicio `home` · POS
`shopping-cart` · Historial `file-text` · Caja `dollar-sign` ·
Categorías `tag` · Productos `coffee` · Recetas `book-open` · Insumos
`package` · Unidades `sliders` · Movimientos `repeat` · Mermas
`trending-down` · Proveedores `truck` · Compras `shopping-bag` ·
Clientes `users` · Reportes `bar-chart-2` · Usuarios `user` · Roles
`shield` · Medios de pago `credit-card`.

------------------------------------------------------------------------

# 8. Modo claro / oscuro

-   Por defecto: claro. El usuario lo cambia desde el menú de usuario
    (ícono sol/luna en la topbar).
-   La preferencia se guarda con `Preferencias` (`java.util.prefs`,
    funciona en Windows y Linux).
-   Todo componente debe verse bien en ambos modos: **se revisa en la
    Galería** cambiando el modo.

------------------------------------------------------------------------

# 9. Criterio de terminado

-   Existe `tokens-claro.css` y `tokens-oscuro.css`; cambiar
    `-dm-primario` en ellos cambia botones, foco, selección de tablas,
    sidebar activo y links en toda la app.
-   Ninguna clase dentro de `ui/modulos/` contiene colores literales
    (`#`, `rgb(`, `Color.web(`). Se puede verificar con `grep`.
