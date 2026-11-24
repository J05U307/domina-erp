-- ============================================================
-- V5: el ERP ya no trae un usuario por defecto.
--
-- Hasta la V4 la aplicacion creaba desde Java el usuario de desarrollo
-- 'admin' (nombres 'Administrador', apellidos 'Sistema', clave admin123)
-- cuando la tabla usuario estaba vacia. Desde ahora el primer
-- administrador se crea en la pantalla "Configuracion inicial".
--
-- Esta migracion borra ese usuario semilla SOLO si:
--   * existe (username 'admin' con los nombres/apellidos de la semilla), y
--   * ningun registro lo referencia: compras, ventas, sesiones de caja
--     (apertura o cierre), movimientos de caja ni movimientos de inventario.
--
-- Si ya tiene historial (p. ej. una BD de pruebas donde se vendio con el),
-- se conserva tal cual para no romper la integridad ni perder la auditoria;
-- el administrador puede desactivarlo o cambiarle la clave desde Usuarios.
--
-- Los datos base de la V1 (roles, unidades de medida, 'Caja principal' y
-- medios de pago) NO se tocan.
--
-- SQL estandar: identico en db/migration/h2 y db/migration/postgresql.
-- ============================================================

DELETE FROM usuario
WHERE username = 'admin'
  AND nombres = 'Administrador'
  AND apellidos = 'Sistema'
  AND NOT EXISTS (SELECT 1 FROM compra c WHERE c.id_usuario = usuario.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM venta v WHERE v.id_usuario = usuario.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM sesion_caja s WHERE s.id_usuario_apertura = usuario.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM sesion_caja s WHERE s.id_usuario_cierre = usuario.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM movimiento_caja mc WHERE mc.id_usuario = usuario.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM movimiento_inventario mi WHERE mi.id_usuario = usuario.id_usuario);
