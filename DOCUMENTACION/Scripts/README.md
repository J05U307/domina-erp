# Scripts de datos de prueba

Carpeta de scripts de **ejecución manual**. No forman parte de las
migraciones de Flyway (`src/main/resources/db/migration/h2`) y **no**
deben moverse allí, porque se ejecutarían en cada arranque.

## Contenido

| Archivo | Descripción |
|---|---|
| `datos_prueba.sql` | Datos de demostración para los módulos ya implementados (seguridad, catálogo, inventario). Idempotente. |

## Requisitos antes de ejecutar

1. La aplicación debe estar **detenida** (libera el archivo H2).
2. Haber abierto la aplicación al menos una vez y creado el administrador
   en la pantalla **"Configuración inicial"** (el ERP no trae usuario por
   defecto). Los movimientos de ejemplo se registran a nombre de ese
   administrador.

## Cómo ejecutarlo

Desde la raíz del proyecto:

```bash
java -cp ~/.m2/repository/com/h2database/h2/2.4.240/h2-2.4.240.jar \
  org.h2.tools.RunScript \
  -url "jdbc:h2:file:./data/domina_erp;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH" \
  -user sa -script DOCUMENTACION/Scripts/datos_prueba.sql
```

El script es **idempotente**: se puede ejecutar varias veces sin duplicar
filas (usa `INSERT ... SELECT ... WHERE NOT EXISTS`).

## Credenciales creadas

| Usuario | Contraseña | Rol | Puede |
|---|---|---|---|
| (el de la configuración inicial) | (la elegida) | ADMINISTRADOR | todo (ya existe) |
| `cajero1` | `demo123` | CAJERO | consulta de catálogos |
| `compras1` | `demo123` | COMPRAS | consulta de insumos |
| `almacen1` | `demo123` | ALMACEN | **registrar merma y ajuste** de inventario |

> Para probar **Mermas y Ajustes**, use el administrador o `almacen1`: el
> `ADMINISTRADOR` es superusuario y `almacen1` tiene el rol `ALMACEN`
> (matriz de permisos, doc 7 §27.2).

## Qué crea

- **3 usuarios** (uno por rol de negocio).
- **5 categorías** de producto.
- **15 insumos** con stock actual y mínimo.
- **6 productos PREPARADO** con variantes y recetas: Cappuccino, Espresso,
  Latte, Cold Brew, Chocolate Caliente, Matcha Latte.
- **2 productos REVENTA** con variante vinculada a insumo: Café en Grano
  250g y Agua Embotellada.
- **Movimientos de inventario**: carga inicial (`ENTRADA_COMPRA`) de cada
  insumo, mermas (`MERMA`) y ajustes (`AJUSTE_ENTRADA`) de ejemplo.

## Consistencia del stock

El script fija `insumo.stock_actual` al valor neto de los movimientos
sembrados, de modo que el kardex cuadre:

```
stock_actual = ENTRADA_COMPRA + AJUSTE_ENTRADA - MERMA - AJUSTE_SALIDA
```

`stock_actual` de cada insumo:

| Insumo | Carga inicial | Merma | Ajuste entrada | Stock final |
|---|---:|---:|---:|---:|
| Leche Entera | 20000 ml | 500 | 1000 | 20500 ml |
| Agua | 50000 ml | 2000 | — | 48000 ml |
| Azúcar | 5000 g | 150 | — | 4850 g |
| Vaso 12oz | 500 un | 10 | — | 490 un |
| Mantequilla | 2000 g | — | 250 | 2250 g |
| (resto) | = stock final | — | — | = stock final |

> Si edita cantidades en el script, ajuste también el `stock_actual` del
> insumo correspondiente para mantener la consistencia.
