-- Configuração do backup do banco (uma única linha, id = 1).
-- folder: pasta onde os arquivos são salvos (vazia = pasta padrão escolhida pelo sistema).
-- password: senha que protege os arquivos (vazia = arquivos sem senha).
CREATE TABLE backup_settings (
    id                smallint PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    folder            text,
    automatic         boolean NOT NULL DEFAULT true,
    daily_time        text NOT NULL DEFAULT '12:00' CHECK (daily_time ~ '^([01][0-9]|2[0-3]):[0-5][0-9]$'),
    keep_count        integer NOT NULL DEFAULT 30 CHECK (keep_count BETWEEN 1 AND 365),
    password          text,
    last_automatic_at timestamptz,
    last_status       text CHECK (last_status IN ('ok', 'error')),
    last_message      text,
    updated_at        timestamptz NOT NULL DEFAULT now()
);

INSERT INTO backup_settings (id) VALUES (1);
