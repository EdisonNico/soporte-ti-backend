-- Apellidos, y contraseña vacía hasta terminar el registro
ALTER TABLE usuarios ADD COLUMN apellidos VARCHAR(100) NOT NULL DEFAULT '';
ALTER TABLE usuarios ALTER COLUMN password_hash DROP NOT NULL;

-- CONTRASENA: permiso temporal para crear la contraseña tras validar el código
ALTER TABLE codigos_otp DROP CONSTRAINT codigos_otp_proposito_check;
ALTER TABLE codigos_otp ADD CONSTRAINT codigos_otp_proposito_check
    CHECK (proposito IN ('VERIFICACION','RECUPERACION','CONTRASENA'));
