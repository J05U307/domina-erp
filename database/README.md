# Base de datos — Domina ERP

| Archivo | Motor | Contenido |
|---|---|---|
| `esquema_h2.sql` | H2 2.x (`MODE=PostgreSQL`) | 21 tablas, claves primarias y foráneas, restricciones `CHECK`, índices y datos base |
| `esquema_postgresql.sql` | PostgreSQL 14+ | El mismo modelo; la regla "una sola sesión de caja abierta" usa un índice único parcial |

Los datos base que crean ambos scripts son los 4 roles (`ADMINISTRADOR`,
`CAJERO`, `COMPRAS`, `ALMACEN`), 5 unidades de medida, la *Caja principal* y
4 medios de pago. No crean ningún usuario: el primer administrador se registra
en la pantalla **Configuración inicial** del primer arranque.

## Cómo se aplica

**No hace falta ejecutarlos a mano.** Son copias exactas de la única migración
de Flyway (`src/main/resources/db/migration/{h2,postgresql}/V1__esquema_inicial.sql`),
que la aplicación aplica sola al arrancar sobre una base vacía. Una prueba
automática (`EsquemaDatabaseTest`) comprueba que las copias no se desfasen.

Solo para revisar o crear la base fuera de la aplicación en PostgreSQL:

```bash
createdb domina_erp
psql -d domina_erp -f database/esquema_postgresql.sql
```

Si luego se arranca la aplicación sobre esa base, Flyway necesita su historial:
lo más simple es dejar que la aplicación cree el esquema sobre una base vacía.

## Datos de prueba

Los datos de demostración (usuarios por rol, catálogo con recetas, proveedores,
clientes, compras, 30 días de ventas con caja, mermas y alertas de stock) se
cargan con la propia aplicación, pasando por las mismas reglas de negocio que
usa el sistema:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--datos-demo
```

Detalle de qué se carga: `DOCUMENTACION/Scripts/README.md`.
