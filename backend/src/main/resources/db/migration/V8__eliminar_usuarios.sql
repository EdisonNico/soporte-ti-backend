-- Permite eliminar usuarios sin perder el historial: el ticket queda sin creador
ALTER TABLE tickets ALTER COLUMN creador_id DROP NOT NULL;
ALTER TABLE tickets DROP CONSTRAINT tickets_creador_id_fkey;
ALTER TABLE tickets ADD CONSTRAINT tickets_creador_id_fkey
    FOREIGN KEY (creador_id) REFERENCES usuarios(id) ON DELETE SET NULL;
ALTER TABLE tickets DROP CONSTRAINT tickets_asignado_id_fkey;
ALTER TABLE tickets ADD CONSTRAINT tickets_asignado_id_fkey
    FOREIGN KEY (asignado_id) REFERENCES usuarios(id) ON DELETE SET NULL;
