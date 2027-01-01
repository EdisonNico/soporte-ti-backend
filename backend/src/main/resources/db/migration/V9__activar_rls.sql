-- Sin políticas: la API pública no ve filas. El backend, dueño de las tablas, sigue igual
ALTER TABLE usuarios       ENABLE ROW LEVEL SECURITY;
ALTER TABLE codigos_otp    ENABLE ROW LEVEL SECURITY;
ALTER TABLE tickets        ENABLE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE intentos_login ENABLE ROW LEVEL SECURITY;
