-- Nuevo propósito: código para iniciar sesión
ALTER TABLE codigos_otp DROP CONSTRAINT codigos_otp_proposito_check;
ALTER TABLE codigos_otp ADD CONSTRAINT codigos_otp_proposito_check
    CHECK (proposito IN ('VERIFICACION','RECUPERACION','CONTRASENA','LOGIN'));
