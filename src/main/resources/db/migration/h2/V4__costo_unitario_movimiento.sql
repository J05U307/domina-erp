-- ============================================================
-- V4: costo unitario en los movimientos de inventario (etapa 11, reportes)
-- SQL estándar (mismo contenido en h2/ y postgresql/).
-- ============================================================

-- Costo por unidad base del insumo al registrar el movimiento:
--   SALIDA_VENTA, MERMA y AJUSTE_*: costo promedio vigente en ese momento;
--   ENTRADA_COMPRA: costo de esa compra por unidad base.
-- Null en los movimientos anteriores a V4 (los reportes estiman con el costo promedio actual).
ALTER TABLE movimiento_inventario ADD COLUMN costo_unitario NUMERIC(14,6);
