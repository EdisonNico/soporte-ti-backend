-- Sesiones renovables (se guarda el hash del token, nunca el token)
CREATE TABLE refresh_tokens (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id BIGINT      NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    revocado   BOOLEAN     NOT NULL DEFAULT FALSE,
    expira_en  TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_refresh_usuario ON refresh_tokens(usuario_id);
