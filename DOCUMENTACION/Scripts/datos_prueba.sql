-- ============================================================
-- OBSOLETO: NO USAR.
-- Reemplazado por el cargador de la aplicacion:
--   ./mvnw spring-boot:run -Dspring-boot.run.arguments=--datos-demo
-- (ver DOCUMENTACION/Scripts/README.md). Este script no crea compras,
-- ventas ni caja y sus usuarios (cajero1/compras1/almacen1) ya no
-- son los de la demo. Se conserva solo como referencia historica.
-- ============================================================
-- ============================================================
-- ERP DOMINA CAFE DE ESPECIALIDAD
-- Datos de prueba / demostracion  --  EJECUCION MANUAL
-- Base de datos: H2 (perfil h2, MODE=PostgreSQL)
-- ============================================================
--
-- IMPORTANTE:
--   * NO es una migracion de Flyway. NO copiar a
--     src/main/resources/db/migration (se ejecutaria en cada arranque).
--   * La aplicacion debe estar DETENIDA para liberar el archivo H2.
--   * Requiere un administrador ya creado (pantalla "Configuracion
--     inicial" del primer arranque; el ERP no trae usuario por defecto).
--   * Es idempotente: puede ejecutarse varias veces sin duplicar datos.
--
-- Ejecutar (desde la raiz del proyecto):
--   java -cp ~/.m2/repository/com/h2database/h2/2.4.240/h2-2.4.240.jar \
--     org.h2.tools.RunScript \
--     -url "jdbc:h2:file:./data/domina_erp;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH" \
--     -user sa -script DOCUMENTACION/Scripts/datos_prueba.sql
--
-- Contenido:
--   1. Usuarios demo (contrasena: demo123)
--   2. Categorias de producto
--   3. Insumos
--   4. Productos PREPARADO + variantes + recetas + detalle
--   5. Productos REVENTA + variantes
--   6. Movimientos de inventario (con stock cuadrado)
-- ============================================================

-- ------------------------------------------------------------
-- 1. USUARIOS DEMO (contrasena: demo123)
--    El administrador se crea en la configuracion inicial de la app.
-- ------------------------------------------------------------
INSERT INTO usuario (id_rol, nombres, apellidos, username, password_hash, estado)
SELECT r.id_rol, 'Josue', 'Cusquisiban Alcantara', 'cajero1',
       '$2a$10$Qm9C6Q4q2CJwPd96UrjVy.qoZsV85rxVvKFDXNWGWADz.w.vUjZhS', 'ACTIVO'
FROM rol r
WHERE r.nombre = 'CAJERO'
  AND NOT EXISTS (SELECT 1 FROM usuario u WHERE u.username = 'cajero1');

INSERT INTO usuario (id_rol, nombres, apellidos, username, password_hash, estado)
SELECT r.id_rol, 'Luis', 'Ibanez Araujo', 'compras1',
       '$2a$10$i32A/Mq4.8yNkkBANTaKUeyVlRsuK9fgeGM/NGCET/fL7OKjLftIK', 'ACTIVO'
FROM rol r
WHERE r.nombre = 'COMPRAS'
  AND NOT EXISTS (SELECT 1 FROM usuario u WHERE u.username = 'compras1');

INSERT INTO usuario (id_rol, nombres, apellidos, username, password_hash, estado)
SELECT r.id_rol, 'Alison', 'Cipriano Gomez', 'almacen1',
       '$2a$10$rr8wnyNa7NNI1amwa14z2e9fWx58DF0cjjsIk7aBVKuBcv0ERcbru', 'ACTIVO'
FROM rol r
WHERE r.nombre = 'ALMACEN'
  AND NOT EXISTS (SELECT 1 FROM usuario u WHERE u.username = 'almacen1');

-- ------------------------------------------------------------
-- 2. CATEGORIAS DE PRODUCTO
-- ------------------------------------------------------------
INSERT INTO categoria_producto (nombre, descripcion, estado)
SELECT 'Bebidas Calientes', 'Cafes espresso, cappuccinos, lattes, tes e infusiones calientes.', 'ACTIVO'
WHERE NOT EXISTS (SELECT 1 FROM categoria_producto c WHERE c.nombre = 'Bebidas Calientes');

INSERT INTO categoria_producto (nombre, descripcion, estado)
SELECT 'Bebidas Frias', 'Cafe frio, frappes, cold brew, limonadas, smoothies y jugos.', 'ACTIVO'
WHERE NOT EXISTS (SELECT 1 FROM categoria_producto c WHERE c.nombre = 'Bebidas Frias');

INSERT INTO categoria_producto (nombre, descripcion, estado)
SELECT 'Panaderia y Reposteria', 'Productos dulces horneados: croissants, muffins, galletas y tortas.', 'ACTIVO'
WHERE NOT EXISTS (SELECT 1 FROM categoria_producto c WHERE c.nombre = 'Panaderia y Reposteria');

INSERT INTO categoria_producto (nombre, descripcion, estado)
SELECT 'Sandwiches y Salados', 'Paninis, croissants rellenos, emparedados y tostadas.', 'ACTIVO'
WHERE NOT EXISTS (SELECT 1 FROM categoria_producto c WHERE c.nombre = 'Sandwiches y Salados');

INSERT INTO categoria_producto (nombre, descripcion, estado)
SELECT 'Cafe en Grano y Metodos', 'Bolsas de cafe en grano o molido y metodos de extraccion manual.', 'ACTIVO'
WHERE NOT EXISTS (SELECT 1 FROM categoria_producto c WHERE c.nombre = 'Cafe en Grano y Metodos');

-- ------------------------------------------------------------
-- 3. INSUMOS
--    stock_actual ya incluye los movimientos de la seccion 6.
-- ------------------------------------------------------------
INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'g'),
       'Cafe Molido Espresso', 'Cafe molido para espresso', 5000.0000, 1000.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Cafe Molido Espresso');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'g'),
       'Cafe en Grano Espresso', 'Cafe en grano tostado para espresso', 8000.0000, 2000.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Cafe en Grano Espresso');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'ml'),
       'Leche Entera', 'Leche entera fresca', 20500.0000, 4000.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Leche Entera');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'ml'),
       'Leche Descremada', 'Leche descremada fresca', 10000.0000, 2000.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Leche Descremada');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'ml'),
       'Agua', 'Agua filtrada para preparacion', 48000.0000, 10000.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Agua');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'g'),
       'Azucar', 'Azucar refinada blanca', 4850.0000, 1000.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Azucar');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'g'),
       'Azucar Rubia', 'Azucar rubia para bebidas especiales', 3000.0000, 800.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Azucar Rubia');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'g'),
       'Chocolate en Polvo', 'Chocolate en polvo para bebidas', 2000.0000, 500.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Chocolate en Polvo');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'g'),
       'Matcha en Polvo', 'Matcha en polvo grado ceremonial', 1000.0000, 300.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Matcha en Polvo');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'g'),
       'Harina', 'Harina de trigo para panaderia', 8000.0000, 2000.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Harina');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'g'),
       'Mantequilla', 'Mantequilla para panaderia', 2250.0000, 500.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Mantequilla');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'un'),
       'Vaso 12oz', 'Vaso descartable de 12 onzas', 490.0000, 100.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Vaso 12oz');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'un'),
       'Tapa 12oz', 'Tapa para vaso de 12 onzas', 500.0000, 100.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Tapa 12oz');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'un'),
       'Cafe en Grano Bolsa 250g', 'Bolsa de cafe en grano para reventa', 60.0000, 15.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Cafe en Grano Bolsa 250g');

INSERT INTO insumo (id_unidad_base, nombre, descripcion, stock_actual, stock_minimo)
SELECT (SELECT id_unidad FROM unidad_medida WHERE simbolo = 'un'),
       'Agua Embotellada 600ml', 'Botella de agua para reventa', 120.0000, 24.0000
WHERE NOT EXISTS (SELECT 1 FROM insumo i WHERE i.nombre = 'Agua Embotellada 600ml');

-- ------------------------------------------------------------
-- 4. PRODUCTOS PREPARADO + VARIANTES + RECETAS
-- ------------------------------------------------------------

-- 4.1 Productos
INSERT INTO producto (id_categoria, nombre, descripcion, tipo_producto)
SELECT (SELECT id_categoria FROM categoria_producto WHERE nombre = 'Bebidas Calientes'),
       'Cappuccino', 'Cafe espresso con leche espumada', 'PREPARADO'
WHERE NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Cappuccino');

INSERT INTO producto (id_categoria, nombre, descripcion, tipo_producto)
SELECT (SELECT id_categoria FROM categoria_producto WHERE nombre = 'Bebidas Calientes'),
       'Espresso', 'Cafe espresso intenso', 'PREPARADO'
WHERE NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Espresso');

INSERT INTO producto (id_categoria, nombre, descripcion, tipo_producto)
SELECT (SELECT id_categoria FROM categoria_producto WHERE nombre = 'Bebidas Calientes'),
       'Latte', 'Cafe espresso con leche vaporizada', 'PREPARADO'
WHERE NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Latte');

INSERT INTO producto (id_categoria, nombre, descripcion, tipo_producto)
SELECT (SELECT id_categoria FROM categoria_producto WHERE nombre = 'Bebidas Frias'),
       'Cold Brew', 'Cafe frio infusionado en frio', 'PREPARADO'
WHERE NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Cold Brew');

INSERT INTO producto (id_categoria, nombre, descripcion, tipo_producto)
SELECT (SELECT id_categoria FROM categoria_producto WHERE nombre = 'Bebidas Calientes'),
       'Chocolate Caliente', 'Bebida caliente de chocolate con leche', 'PREPARADO'
WHERE NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Chocolate Caliente');

INSERT INTO producto (id_categoria, nombre, descripcion, tipo_producto)
SELECT (SELECT id_categoria FROM categoria_producto WHERE nombre = 'Bebidas Calientes'),
       'Matcha Latte', 'Te matcha con leche vaporizada', 'PREPARADO'
WHERE NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Matcha Latte');

-- 4.2 Variantes
INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Cappuccino'), 'Regular', 8.50, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Regular');

INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Cappuccino'), 'Grande', 10.50, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Grande');

INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Espresso'), 'Simple', 5.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Espresso' AND v.nombre = 'Simple');

INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Espresso'), 'Doble', 7.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Espresso' AND v.nombre = 'Doble');

INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Latte'), 'Regular', 9.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Latte' AND v.nombre = 'Regular');

INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Latte'), 'Grande', 11.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Latte' AND v.nombre = 'Grande');

INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Cold Brew'), 'Regular', 9.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cold Brew' AND v.nombre = 'Regular');

INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Chocolate Caliente'), 'Regular', 8.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular');

INSERT INTO variante_producto (id_producto, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Matcha Latte'), 'Regular', 11.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular');

-- 4.3 Recetas (una por variante)
INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Regular'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Regular');

INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Grande'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Grande');

INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Espresso' AND v.nombre = 'Simple'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Espresso' AND v.nombre = 'Simple');

INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Espresso' AND v.nombre = 'Doble'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Espresso' AND v.nombre = 'Doble');

INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Latte' AND v.nombre = 'Regular'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Latte' AND v.nombre = 'Regular');

INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Latte' AND v.nombre = 'Grande'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Latte' AND v.nombre = 'Grande');

INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cold Brew' AND v.nombre = 'Regular'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cold Brew' AND v.nombre = 'Regular');

INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular');

INSERT INTO receta (id_variante, estado)
SELECT (SELECT v.id_variante FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular'), 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular');

-- 4.4 Detalle de recetas
-- Cappuccino Regular: 18 g cafe + 200 ml leche
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'), 18.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'), 200.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'));

-- Cappuccino Grande: 27 g cafe + 300 ml leche
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Grande'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'), 27.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Grande'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Grande'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'), 300.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cappuccino' AND v.nombre = 'Grande'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'));

-- Espresso Simple: 9 g cafe
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Espresso' AND v.nombre = 'Simple'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'), 9.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Espresso' AND v.nombre = 'Simple'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'));

-- Espresso Doble: 18 g cafe
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Espresso' AND v.nombre = 'Doble'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'), 18.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Espresso' AND v.nombre = 'Doble'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'));

-- Latte Regular: 18 g cafe + 250 ml leche
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Latte' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'), 18.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Latte' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Latte' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'), 250.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Latte' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'));

-- Latte Grande: 27 g cafe + 350 ml leche
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Latte' AND v.nombre = 'Grande'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'), 27.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Latte' AND v.nombre = 'Grande'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Latte' AND v.nombre = 'Grande'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'), 350.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Latte' AND v.nombre = 'Grande'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'));

-- Cold Brew Regular: 30 g cafe + 300 ml agua
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cold Brew' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'), 30.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cold Brew' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Cold Brew' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Agua'), 300.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cold Brew' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Agua'));

-- Chocolate Caliente Regular: 25 g chocolate + 200 ml leche + 10 g azucar
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Chocolate en Polvo'), 25.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Chocolate en Polvo'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'), 200.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Azucar'), 10.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Chocolate Caliente' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Azucar'));

-- Matcha Latte Regular: 5 g matcha + 220 ml leche + 8 g azucar
INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Matcha en Polvo'), 5.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Matcha en Polvo'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'), 220.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'));

INSERT INTO detalle_receta (id_receta, id_insumo, cantidad)
SELECT (SELECT r.id_receta FROM receta r JOIN variante_producto v ON r.id_variante = v.id_variante
         JOIN producto p ON v.id_producto = p.id_producto
        WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Azucar'), 8.0000
WHERE NOT EXISTS (
    SELECT 1 FROM detalle_receta d JOIN receta r ON d.id_receta = r.id_receta
     JOIN variante_producto v ON r.id_variante = v.id_variante
     JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Matcha Latte' AND v.nombre = 'Regular'
      AND d.id_insumo = (SELECT id_insumo FROM insumo WHERE nombre = 'Azucar'));

-- ------------------------------------------------------------
-- 5. PRODUCTOS REVENTA + VARIANTES (vinculadas a insumo)
-- ------------------------------------------------------------
INSERT INTO producto (id_categoria, nombre, descripcion, tipo_producto)
SELECT (SELECT id_categoria FROM categoria_producto WHERE nombre = 'Cafe en Grano y Metodos'),
       'Cafe en Grano 250g', 'Bolsa de cafe en grano tostado de 250 g', 'REVENTA'
WHERE NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Cafe en Grano 250g');

INSERT INTO producto (id_categoria, nombre, descripcion, tipo_producto)
SELECT (SELECT id_categoria FROM categoria_producto WHERE nombre = 'Bebidas Frias'),
       'Agua Embotellada', 'Botella de agua de 600 ml', 'REVENTA'
WHERE NOT EXISTS (SELECT 1 FROM producto p WHERE p.nombre = 'Agua Embotellada');

INSERT INTO variante_producto (id_producto, id_insumo_reventa, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Cafe en Grano 250g'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe en Grano Bolsa 250g'),
       'Bolsa 250g', 25.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Cafe en Grano 250g' AND v.nombre = 'Bolsa 250g');

INSERT INTO variante_producto (id_producto, id_insumo_reventa, nombre, precio, estado)
SELECT (SELECT id_producto FROM producto WHERE nombre = 'Agua Embotellada'),
       (SELECT id_insumo FROM insumo WHERE nombre = 'Agua Embotellada 600ml'),
       '600ml', 3.00, 'ACTIVO'
WHERE NOT EXISTS (
    SELECT 1 FROM variante_producto v JOIN producto p ON v.id_producto = p.id_producto
    WHERE p.nombre = 'Agua Embotellada' AND v.nombre = '600ml');

-- ------------------------------------------------------------
-- 6. MOVIMIENTOS DE INVENTARIO
--    Carga inicial (ENTRADA_COMPRA) y algunos MERMA/AJUSTE.
--    El stock_actual de la seccion 3 ya refleja el neto.
--    Kardex: carga_inicial + ajustes_entrada - mermas = stock_actual
-- ------------------------------------------------------------
-- 6.1 Carga inicial de cada insumo (primer administrador)
INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe Molido Espresso'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 5000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Cafe Molido Espresso' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe en Grano Espresso'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 8000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Cafe en Grano Espresso' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 20000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Leche Entera' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Descremada'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 10000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Leche Descremada' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Agua'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 50000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Agua' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Azucar'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 5000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Azucar' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Azucar Rubia'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 3000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Azucar Rubia' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Chocolate en Polvo'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 2000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Chocolate en Polvo' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Matcha en Polvo'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 1000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Matcha en Polvo' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Harina'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 8000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Harina' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Mantequilla'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 2000.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Mantequilla' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Vaso 12oz'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 500.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Vaso 12oz' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Tapa 12oz'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 500.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Tapa 12oz' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Cafe en Grano Bolsa 250g'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 60.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Cafe en Grano Bolsa 250g' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Agua Embotellada 600ml'),
       (SELECT MIN(u.id_usuario) FROM usuario u JOIN rol r ON r.id_rol = u.id_rol WHERE r.nombre = 'ADMINISTRADOR'),
       'ENTRADA_COMPRA', 120.0000, 'Carga inicial de inventario', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Agua Embotellada 600ml' AND m.tipo_movimiento = 'ENTRADA_COMPRA'
      AND m.motivo = 'Carga inicial de inventario');

-- 6.2 Mermas (usuario almacen1)
INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'),
       (SELECT id_usuario FROM usuario WHERE username = 'almacen1'),
       'MERMA', 500.0000, 'Merma por derrame', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Leche Entera' AND m.tipo_movimiento = 'MERMA'
      AND m.motivo = 'Merma por derrame');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Agua'),
       (SELECT id_usuario FROM usuario WHERE username = 'almacen1'),
       'MERMA', 2000.0000, 'Merma por evaporacion', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Agua' AND m.tipo_movimiento = 'MERMA'
      AND m.motivo = 'Merma por evaporacion');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Azucar'),
       (SELECT id_usuario FROM usuario WHERE username = 'almacen1'),
       'MERMA', 150.0000, 'Merma por humedad', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Azucar' AND m.tipo_movimiento = 'MERMA'
      AND m.motivo = 'Merma por humedad');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Vaso 12oz'),
       (SELECT id_usuario FROM usuario WHERE username = 'almacen1'),
       'MERMA', 10.0000, 'Merma por rotura', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Vaso 12oz' AND m.tipo_movimiento = 'MERMA'
      AND m.motivo = 'Merma por rotura');

-- 6.3 Ajustes de entrada (usuario almacen1)
INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Leche Entera'),
       (SELECT id_usuario FROM usuario WHERE username = 'almacen1'),
       'AJUSTE_ENTRADA', 1000.0000, 'Ajuste por conteo fisico', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Leche Entera' AND m.tipo_movimiento = 'AJUSTE_ENTRADA'
      AND m.motivo = 'Ajuste por conteo fisico');

INSERT INTO movimiento_inventario (id_insumo, id_usuario, tipo_movimiento, cantidad, motivo, fecha)
SELECT (SELECT id_insumo FROM insumo WHERE nombre = 'Mantequilla'),
       (SELECT id_usuario FROM usuario WHERE username = 'almacen1'),
       'AJUSTE_ENTRADA', 250.0000, 'Ajuste por conteo fisico', CURRENT_TIMESTAMP
WHERE NOT EXISTS (
    SELECT 1 FROM movimiento_inventario m JOIN insumo i ON m.id_insumo = i.id_insumo
    WHERE i.nombre = 'Mantequilla' AND m.tipo_movimiento = 'AJUSTE_ENTRADA'
      AND m.motivo = 'Ajuste por conteo fisico');

-- ============================================================
-- Fin del script.
-- ============================================================
