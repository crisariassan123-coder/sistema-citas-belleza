-- =============================================================================
-- V3: Fotos del salón y de los trabajos (HU-18)
-- Se guardan en la base de datos porque el disco del servidor gratuito de Render
-- se borra en cada reinicio o despliegue. Cada foto llega ya reducida y comprimida
-- (máx. 1600 px, más una miniatura de 480 px), así que pesa pocos cientos de KB.
-- =============================================================================

CREATE TABLE fotos (
    id           BIGSERIAL    PRIMARY KEY,
    -- NULL = foto de portada del salón; con valor = foto de un trabajo de ese servicio
    servicio_id  BIGINT       REFERENCES servicios (id) ON DELETE CASCADE,
    datos        BYTEA        NOT NULL,
    miniatura    BYTEA        NOT NULL,
    ancho        SMALLINT     NOT NULL CHECK (ancho > 0),
    alto         SMALLINT     NOT NULL CHECK (alto > 0),
    -- Posición dentro de la galería del servicio; la de menor orden es la principal
    orden        INTEGER      NOT NULL DEFAULT 0,
    creado_en    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_fotos_servicio ON fotos (servicio_id, orden);

-- Se permite una sola foto de portada (índice único parcial sobre una expresión constante)
CREATE UNIQUE INDEX fotos_una_portada ON fotos ((true)) WHERE servicio_id IS NULL;
