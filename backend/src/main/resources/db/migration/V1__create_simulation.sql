-- Histórico de simulações. Sem CNPJ nem dados pessoais.
-- As colunas *_json guardam o conteúdo criptografado em repouso (AES-256-GCM, prefixo "v1:") pela aplicação,
-- por isso o tipo é text e não jsonb (ver ADR-0005).
CREATE TABLE simulation (
    id               uuid        PRIMARY KEY,
    created_at       timestamptz NOT NULL,
    engine_version   text        NOT NULL,
    request_json     text        NOT NULL,
    response_json    text        NOT NULL,
    assumptions_json text        NOT NULL,
    simulated        boolean     NOT NULL
);

CREATE INDEX idx_simulation_created_at ON simulation (created_at);
