-- 004_controlados_fiscal: receitas de medicamentos controlados/antimicrobianos,
-- dados da empresa e fila de documentos fiscais (NFC-e).

CREATE TABLE prescriptions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id UUID NOT NULL REFERENCES sales(id) ON DELETE RESTRICT,
  prescription_type TEXT NOT NULL CHECK (prescription_type IN (
    'notificacao_a', 'notificacao_b1', 'notificacao_b2', 'controle_especial',
    'notificacao_retinoide', 'notificacao_talidomida', 'antimicrobiano'
  )),
  prescription_number TEXT,
  issue_date DATE NOT NULL,
  prescriber_name TEXT NOT NULL,
  prescriber_council TEXT NOT NULL CHECK (prescriber_council IN ('CRM', 'CRO', 'CRMV', 'COREN', 'OUTRO')),
  prescriber_council_number TEXT NOT NULL,
  prescriber_uf CHAR(2) NOT NULL,
  patient_name TEXT NOT NULL,
  patient_document TEXT,
  patient_age INTEGER CHECK (patient_age IS NULL OR patient_age BETWEEN 0 AND 130),
  patient_sex CHAR(1) CHECK (patient_sex IS NULL OR patient_sex IN ('F', 'M')),
  buyer_name TEXT NOT NULL,
  buyer_document_type TEXT NOT NULL CHECK (buyer_document_type IN ('RG', 'CPF', 'CNH', 'PASSAPORTE', 'OUTRO')),
  buyer_document TEXT NOT NULL,
  buyer_document_issuer TEXT,
  buyer_address TEXT,
  buyer_phone TEXT,
  retained BOOLEAN NOT NULL DEFAULT TRUE,
  notes TEXT,
  registered_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX prescriptions_sale_idx ON prescriptions (sale_id);
CREATE INDEX prescriptions_issue_idx ON prescriptions (issue_date);

CREATE TABLE company_settings (
  id SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
  legal_name TEXT,
  trade_name TEXT DEFAULT 'Farmácia São Luís',
  cnpj TEXT CHECK (cnpj IS NULL OR cnpj ~ '^[0-9]{14}$'),
  state_registration TEXT,
  municipal_registration TEXT,
  address_street TEXT,
  address_number TEXT,
  address_district TEXT,
  city TEXT DEFAULT 'Horizonte',
  city_ibge_code TEXT CHECK (city_ibge_code IS NULL OR city_ibge_code ~ '^[0-9]{7}$'),
  uf CHAR(2) DEFAULT 'CE',
  zip_code TEXT,
  phone TEXT,
  tax_regime TEXT CHECK (tax_regime IS NULL OR tax_regime IN ('simples_nacional', 'simples_excesso', 'regime_normal')),
  afe_number TEXT,
  technical_responsible_name TEXT,
  technical_responsible_crf TEXT,
  nfce_environment TEXT NOT NULL DEFAULT 'homologacao' CHECK (nfce_environment IN ('homologacao', 'producao')),
  nfce_series INTEGER NOT NULL DEFAULT 1 CHECK (nfce_series BETWEEN 1 AND 999),
  nfce_next_number INTEGER NOT NULL DEFAULT 1 CHECK (nfce_next_number >= 1),
  nfce_csc_id TEXT,
  fiscal_provider TEXT NOT NULL DEFAULT 'nao_configurado',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
INSERT INTO company_settings (id) VALUES (1);

-- Fila de NFC-e. Cada venda gera um documento 'pending' até existir um emissor integrado.
CREATE TABLE fiscal_documents (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id UUID NOT NULL REFERENCES sales(id) ON DELETE RESTRICT,
  model SMALLINT NOT NULL DEFAULT 65,
  series INTEGER,
  number INTEGER,
  access_key TEXT CHECK (access_key IS NULL OR access_key ~ '^[0-9]{44}$'),
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN
    ('pending', 'processing', 'authorized', 'rejected', 'contingency', 'cancelled', 'not_required')),
  protocol TEXT,
  status_message TEXT,
  xml TEXT,
  attempts INTEGER NOT NULL DEFAULT 0,
  issued_at TIMESTAMPTZ,
  cancelled_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX fiscal_documents_sale_unique ON fiscal_documents (sale_id);
CREATE INDEX fiscal_documents_status_idx ON fiscal_documents (status);
