-- ============================================================
-- V3: datos del cierre de caja (etapa 9, CU-10)
-- SQL estándar (mismo contenido en h2/ y postgresql/).
-- ============================================================

-- Usuario que cerró la sesión (puede ser distinto del que la abrió).
ALTER TABLE sesion_caja ADD COLUMN id_usuario_cierre BIGINT;

ALTER TABLE sesion_caja ADD CONSTRAINT fk_sesion_caja_usuario_cierre
    FOREIGN KEY (id_usuario_cierre) REFERENCES usuario(id_usuario);

-- Explicación del cajero cuando lo contado no coincide con lo esperado.
ALTER TABLE sesion_caja ADD COLUMN observacion_cierre VARCHAR(500);
