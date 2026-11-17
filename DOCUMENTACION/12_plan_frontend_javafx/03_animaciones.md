# 03 · Animaciones

Objetivo: que la app se sienta **viva y moderna**, sin ser lenta ni
distraer. Las animaciones **explican lo que pasa** (algo apareció, algo
se guardó, algo falló), no son decoración.

------------------------------------------------------------------------

# 1. Herramientas disponibles

  Herramienta                                         Para qué
  --------------------------------------------------- -----------------------------------------------------
  `FadeTransition`, `TranslateTransition`, `ScaleTransition`   Aparecer/desaparecer, deslizar, crecer
  `Timeline` + `KeyFrame` + `KeyValue`                Animar cualquier propiedad (anchos, números, colores)
  `ParallelTransition`, `SequentialTransition`        Combinar animaciones
  `Interpolator.EASE_OUT`, `Interpolator.SPLINE(...)` Curvas suaves (equivalente a `cubic-bezier`)
  `GaussianBlur`, `DropShadow`                        Desenfoque detrás de modales, sombras
  `atlantafx.base.util.Animations`                    Listas para usar: `fadeIn`, `fadeOut`, `slideInUp`, `zoomIn`, `pulse`, `shakeX`
  **Transiciones CSS** (JavaFX 23)                    Hover, foco y cambios de color directamente en el CSS

JavaFX dibuja con la tarjeta gráfica (Direct3D en Windows, OpenGL en
Linux), así que las animaciones son fluidas en ambos. Si una PC no tiene
aceleración, JavaFX usa render por software; por eso las animaciones se
mantienen **cortas y ligeras**.

------------------------------------------------------------------------

# 2. Reglas

1.  **Duraciones centralizadas** en la clase `Duraciones`:
    -   `RAPIDA` = 120 ms (hover, foco, presionar)
    -   `NORMAL` = 200 ms (aparecer elementos, cambiar página, toasts)
    -   `LENTA` = 300 ms (modales, drawers, cambio de tema)
    -   `CONTEO` = 600 ms (números que cuentan hasta su valor)
2.  **Curva:** entrada con `EASE_OUT` (rápido al inicio, suave al final);
    salida con `EASE_IN` y un poco más corta.
3.  **Nunca bloquear al usuario:** se puede hacer clic o escribir
    mientras algo se anima. Una animación nueva cancela la anterior del
    mismo elemento.
4.  **Movimientos pequeños:** desplazamientos de 8–16 px, escalas de
    0.95 → 1. Nada de rebotes exagerados.
5.  **Preferencia "Reducir animaciones"** en el menú de usuario: si está
    activa, `Duraciones` devuelve 0 ms y todo cambia al instante.
6.  Las animaciones se programan **solo** en la clase de utilidades
    `Movimiento` y dentro de los componentes. Las pantallas no crean
    `Transition` a mano; llaman a `Movimiento.entrar(nodo)`, etc.

## 2.1 Clase `Movimiento` (API propuesta)

``` java
Movimiento.entrar(nodo);              // fade + sube 8px
Movimiento.salir(nodo, alTerminar);   // fade out
Movimiento.sacudir(nodo);             // shakeX, para errores
Movimiento.resaltar(nodo);            // destello suave con -dm-primario-suave (fila nueva/editada)
Movimiento.pulso(nodo);               // pulse, para "agregado al carrito"
Movimiento.contar(label, desde, hasta, formato);  // número que cuenta
Movimiento.anchura(region, nuevoAncho);           // sidebar colapsable
```

------------------------------------------------------------------------

# 3. Transiciones CSS (hover y foco)

Desde JavaFX 23 se pueden declarar en el CSS, como en la web:

``` css
.boton {
  transition: -fx-background-color 120ms ease-out, -fx-scale-x 120ms ease-out, -fx-scale-y 120ms ease-out;
}
.boton:hover   { -fx-background-color: -dm-primario-hover; }
.boton:pressed { -fx-scale-x: 0.98; -fx-scale-y: 0.98; }

.tabla-datos .table-row-cell {
  transition: -fx-background-color 120ms ease-out;
}
.campo:focused { -fx-border-color: -dm-primario; }
```

Se definen **una vez en `componentes.css`** y aplican en toda la app.
Verificar en la Fase 1 qué propiedades exactas admite `transition` en
JavaFX 23; lo que no se pueda en CSS se hace con `Movimiento`.

------------------------------------------------------------------------

# 4. Catálogo de animaciones de la app

  Lugar                 Animación                                                            Duración
  --------------------- -------------------------------------------------------------------- ----------
  Splash → Login        El splash se desvanece; la tarjeta del login entra con fade + sube   LENTA
  Login con error       El formulario hace `sacudir`; el mensaje de error aparece con fade   NORMAL
  Login → Shell         Fade cruzado entre login y shell                                     LENTA
  Cambio de página      La página nueva entra con fade + sube 8 px                           NORMAL
  Sidebar               Colapsar/expandir anima el ancho; los grupos se abren como acordeón  NORMAL
  Ítem activo del menú  El indicador lateral se desliza hasta el ítem nuevo                  NORMAL
  Botones, filas, campos Cambio de color en hover/foco; botón se encoge levemente al presionar RAPIDA (CSS)
  Modal                 Velo con fade + desenfoque del fondo; el diálogo escala 0.95 → 1     LENTA
  Drawer                Entra deslizando desde la derecha                                    LENTA
  Toast                 Entra deslizando desde la derecha; barra de tiempo que se consume; sale con fade NORMAL
  Tabla cargando        Filas de esqueleto con brillo que recorre (shimmer)                  bucle
  Tabla con datos       Las filas aparecen con fade                                          NORMAL
  Fila creada/editada   `resaltar`: destello suave y vuelve a normal                         ~800 ms
  Fila desactivada      El badge cambia de color con transición                              RAPIDA
  Error de validación   El mensaje aparece con fade bajo el campo; el campo hace `sacudir` al intentar guardar NORMAL
  Botón procesando      El texto cambia a spinner sin cambiar el ancho                       RAPIDA
  Tarjetas KPI          El número cuenta desde 0; la tarjeta sube un poco en hover           CONTEO
  Gráficos              Animación propia de los charts de JavaFX al cargar                   —
  POS: agregar ítem     La tarjeta del producto hace `pulso`; la línea entra en el carrito; el total cuenta NORMAL
  POS: vuelto           El monto del vuelto cuenta y se resalta en verde                     CONTEO
  Caja: diferencia      Al cerrar, la diferencia cuenta y se pinta verde/rojo                CONTEO
  Cambio de tema        Fade cruzado usando una captura (`snapshot`) de la pantalla anterior LENTA
  Paleta de comandos    Aparece con fade + escala; resultados con fade                       NORMAL

------------------------------------------------------------------------

# 5. Criterio de terminado

-   Todas las animaciones de la tabla anterior se ven en la Galería de
    componentes o en el prototipo.
-   Con "Reducir animaciones" activo, nada se anima y todo funciona.
-   Navegar rápido entre páginas o hacer doble clic no deja elementos a
    medio animar ni bloquea la UI.
-   Se ve fluido en una PC de laboratorio común (probar en la
    universidad con el jar).
