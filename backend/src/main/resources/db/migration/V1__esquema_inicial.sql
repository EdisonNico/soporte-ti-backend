-- Usuarios del sistema
CREATE TABLE usuarios (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre        VARCHAR(100) NOT NULL,
    email         VARCHAR(254) NOT NULL UNIQUE CHECK (email = lower(email)),
    password_hash VARCHAR(100) NOT NULL,
    rol           VARCHAR(20)  NOT NULL DEFAULT 'USUARIO' CHECK (rol IN ('USUARIO','TECNICO','ADMIN')),
    verificado    BOOLEAN      NOT NULL DEFAULT FALSE,
    creado_en     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Códigos de verificación (se guarda el hash, nunca el código)
CREATE TABLE codigos_otp (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id  BIGINT       NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    codigo_hash VARCHAR(100) NOT NULL,
    intentos    INTEGER      NOT NULL DEFAULT 0,
    usado       BOOLEAN      NOT NULL DEFAULT FALSE,
    expira_en   TIMESTAMPTZ  NOT NULL,
    creado_en   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Incidencias reportadas
CREATE TABLE tickets (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    titulo         VARCHAR(150)  NOT NULL,
    descripcion    VARCHAR(2000) NOT NULL,
    prioridad      VARCHAR(20)   NOT NULL CHECK (prioridad IN ('BAJA','MEDIA','ALTA','CRITICA')),
    estado         VARCHAR(20)   NOT NULL DEFAULT 'ABIERTO' CHECK (estado IN ('ABIERTO','EN_PROCESO','RESUELTO','CERRADO')),
    creador_id     BIGINT        NOT NULL REFERENCES usuarios(id),
    asignado_id    BIGINT        REFERENCES usuarios(id),
    creado_en      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- Índices para las búsquedas frecuentes
CREATE INDEX idx_otp_usuario    ON codigos_otp(usuario_id);
CREATE INDEX idx_ticket_creador ON tickets(creador_id);
CREATE INDEX idx_ticket_estado  ON tickets(estado);
