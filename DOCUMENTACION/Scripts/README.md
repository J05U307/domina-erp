# Datos de prueba (demostración)

Los datos de prueba **ya no se cargan con SQL**: los carga la propia
aplicación con la opción `--datos-demo`, a través de los Services del ERP
(igual que si se usaran las pantallas). Así el stock, el costo promedio, la
caja y los reportes cuadran, y funciona igual en H2 y en PostgreSQL.

El código está en `src/main/java/com/domina/erp/demo/` (un escenario por
área) y solo se activa con `--datos-demo`: el arranque normal no lo carga.

## Requisitos

1.  Haber abierto la aplicación al menos una vez y creado el
    **administrador** en la pantalla "Configuración inicial". Si no existe,
    el cargador termina con el mensaje *"Primero abre la aplicación y crea
    el administrador…"* (código de salida 2).
2.  La aplicación debe estar **cerrada** (H2 no admite dos procesos sobre
    el mismo archivo).
3.  Base de datos **sin datos de negocio** (sin productos, insumos, compras
    ni ventas). Si ya los hay, no carga nada (código 3), salvo con
    `--forzar`.

## Comandos

Desde la raíz del proyecto (Maven) o desde la carpeta de la entrega (jar).
No se abre ninguna ventana: carga, imprime un resumen con la tabla de
usuarios y se cierra. En Windows, el argumento de Maven va **entre
comillas** (PowerShell lo partiría en el `=` y `.`).

| Sistema / forma | Comando |
|---|---|
| Linux, Maven | `./mvnw spring-boot:run -Dspring-boot.run.arguments=--datos-demo` |
| Windows PowerShell, Maven | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo"` |
| Windows CMD, Maven | `mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo"` |
| Linux, jar de la entrega | `./ejecutar.sh --datos-demo` o `java -jar domina-erp-linux.jar --datos-demo` |
| Windows PowerShell, jar | `.\ejecutar.bat --datos-demo` o `java -jar domina-erp-windows.jar --datos-demo` |
| Windows CMD, jar | `ejecutar.bat --datos-demo` o `java -jar domina-erp-windows.jar --datos-demo` |

Con `--forzar` (varias opciones van juntas entre comillas en Maven):

| Sistema | Comando |
|---|---|
| Linux, Maven | `./mvnw spring-boot:run "-Dspring-boot.run.arguments=--datos-demo --forzar"` |
| Windows PowerShell / CMD, Maven | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--datos-demo --forzar"` (en CMD sin `.\`) |
| Jar (cualquiera) | `java -jar domina-erp-<so>.jar --datos-demo --forzar` |

Otra carpeta de datos: agregar `--domina.datos=/ruta/carpeta` (en Maven,
dentro de las mismas comillas: `"-Dspring-boot.run.arguments=--datos-demo --domina.datos=/ruta"`).

En Windows, `ejecutar.bat --datos-demo` usa `java` con consola (no
`javaw`) para que se vea el resumen y espera una tecla al terminar.

**Códigos de salida:** 0 = cargado; 1 = error (p. ej. BD en uso);
2 = falta el administrador; 3 = ya había datos (no se cargó nada).

### `--forzar`

Agrega solo lo que falta y **nunca borra ni modifica** lo existente:
usuarios, categorías, insumos, proveedores, clientes, cajas y productos se
buscan por usuario/nombre/documento y se reutilizan; a una variante
preparada sin receta se le crea la receta. Las operaciones (compras,
ventas, caja, mermas) solo se generan si todavía **no hay ninguna compra
ni venta** y ninguna caja tiene una sesión abierta; si no, se avisa en el
resumen. A un usuario que ya existía no se le cambia la contraseña.

## Usuarios creados

Regla: usuario = nombre en minúsculas; contraseña = usuario + `123`.

| Usuario | Contraseña | Rol | Persona | En la demo |
|---|---|---|---|---|
| (el de la configuración inicial) | (la elegida) | ADMINISTRADOR | — | crea los maestros |
| `josue` | `josue123` | CAJERO | Josue Cusquisiban Alcantara | vende y abre/cierra "Caja principal" |
| `luis` | `luis123` | COMPRAS | Luis Ibanez Araujo | registra y confirma las compras |
| `alison` | `alison123` | ADMINISTRADOR | Alison Cipriano Gomez | vende y abre/cierra "Barra" |
| `camila` | `camila123` | ALMACEN | Camila Rojas Paredes | mermas y ajustes de inventario |

## Qué carga (cafetería de especialidad en Perú, precios en S/)

-   **7 categorías**: Bebidas calientes, Bebidas frías, Bebidas
    embotelladas, Postres, Panadería, Sándwiches, Café en grano y métodos.
-   **Unidades y medios de pago** de la V1 (g, kg, ml, L, unidad; Efectivo,
    Yape, Plin, Tarjeta). **Cajas**: "Caja principal" (V1) y "Barra".
-   **31 insumos** con stock mínimo (café en grano, leche, jarabes, matcha,
    vasos y tapas, harina, panes, embutidos, agua, hielo…).
-   **6 proveedores** con RUC válido (dígito verificador correcto) y
    **16 clientes** (11 personas con DNI y 5 empresas con RUC).
-   **25 productos / 38 variantes** (Chico/Mediano/Grande, Simple/Doble…):
    los PREPARADO con **receta completa** (34 recetas) y los de REVENTA
    (agua, croissant, alfajor, café 250 g) con su insumo.
-   **Compras** de los últimos ~45 días (≈45 CONFIRMADAS: suben stock y
    costo promedio real, con precios que varían) y **2 en borrador**.
-   **30 días de ventas** (≈750, entre 15 y 40 por día, más los viernes y
    fines de semana), con más ventas de 8–10 h y 13–15 h; efectivo con
    vuelto, Yape/Plin/tarjeta con n.º de operación, pago mixto, algunas
    con cliente; vendidas por Josue y el administrador en las dos cajas.
-   **Sesiones de caja** por día y caja: monto inicial, algunos ingresos
    y egresos, cierre con diferencias pequeñas y observación cuando no
    cuadra. **Hoy** queda ABIERTA "Caja principal" (solo con las ventas
    hasta la hora real).
-   **Mermas y ajustes** repartidos en el periodo y, al final, alertas:
    *Jarabe de avellana* sin stock y *Leche de almendras*, *Matcha en
    polvo* y *Alfajor de manjar* bajo el mínimo.

Los datos son reproducibles (semilla fija `Random(42)`); los conteos
exactos dependen de la hora en que se ejecute (las ventas de hoy) y se
muestran en el resumen.

## Cómo se manejan fechas y caja

-   Los Services registran todo "ahora". El cargador recorre los días en
    orden: crea cada operación con su Service y luego le pone la fecha
    simulada con UPDATE JPQL portables (venta, sus pagos y sus salidas de
    inventario con la misma fecha; compra y sus entradas; apertura/cierre y
    movimientos de caja; mermas). El costo unitario (V4) de cada salida lo
    guarda el flujo normal de venta.
-   La caja de cada venta se fija **solo en memoria** durante la carga
    (`CajaLocal.usarTemporalmente`): la caja elegida en esta PC
    (`domina.caja.id` o preferencias) no cambia.

## Script viejo

`datos_prueba.sql` es **obsoleto** (usuarios `cajero1/compras1/almacen1`,
sin compras ni ventas, stock fijado a mano). Se conserva solo como
referencia histórica; no usarlo.
