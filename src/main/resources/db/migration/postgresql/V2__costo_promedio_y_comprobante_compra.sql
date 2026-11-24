-- ============================================================
-- V2: costo promedio ponderado del insumo y comprobante adjunto de compra
-- SQL estándar (mismo contenido en h2/ y postgresql/).
-- ============================================================

-- Costo por unidad BASE del insumo. Lo recalcula la confirmación de compras
-- (promedio ponderado); salidas, mermas y ajustes no lo cambian.
ALTER TABLE insumo ADD COLUMN costo_promedio NUMERIC(14,6) DEFAULT 0 NOT NULL;
ALTER TABLE insumo ADD COLUMN ultimo_costo NUMERIC(14,6);

ALTER TABLE insumo ADD CONSTRAINT ck_insumo_costo_promedio
    CHECK (costo_promedio >= 0);
ALTER TABLE insumo ADD CONSTRAINT ck_insumo_ultimo_costo
    CHECK (ultimo_costo >= 0);

-- Comprobante del proveedor adjunto (opcional): clave en el almacén de
-- archivos y nombre original del archivo.
ALTER TABLE compra ADD COLUMN comprobante_ref VARCHAR(500);
ALTER TABLE compra ADD COLUMN comprobante_nombre VARCHAR(255);
