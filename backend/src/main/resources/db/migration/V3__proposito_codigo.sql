-- Distingue el código de registro del de recuperación
ALTER TABLE codigos_otp
    ADD COLUMN proposito VARCHAR(20) NOT NULL DEFAULT 'VERIFICACION'
    CHECK (proposito IN ('VERIFICACION','RECUPERACION'));
