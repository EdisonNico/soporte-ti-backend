-- Intentos fallidos de inicio de sesión (por correo, exista o no la cuenta)
CREATE TABLE intentos_login (
    email           VARCHAR(254) PRIMARY KEY,
    fallos          INTEGER      NOT NULL DEFAULT 0,
    bloqueado_hasta TIMESTAMPTZ
);

-- Los tickets quedan con 3 estados: CERRADO pasa a RESUELTO
UPDATE tickets SET estado = 'RESUELTO' WHERE estado = 'CERRADO';
ALTER TABLE tickets DROP CONSTRAINT tickets_estado_check;
ALTER TABLE tickets ADD CONSTRAINT tickets_estado_check
    CHECK (estado IN ('ABIERTO','EN_PROCESO','RESUELTO'));
