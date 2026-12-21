-- 006_tabelas_anvisa: tabelas públicas de referência, importadas pela tela Configurações → Tabelas ANVISA.
--
-- medicine_catalog: uma linha por apresentação da lista de preços da CMED (código GGREM), com EAN,
--   registro, laboratório, tarja e o Preço Fábrica (PF) na alíquota de ICMS da farmácia. O PF é o
--   preço máximo que distribuidores e laboratórios podem cobrar da farmácia. O PMC (preço máximo ao
--   consumidor) só é preenchido quando a lista importada o contém (a lista PMVG não contém).
-- anvisa_registrations: dados abertos de registro de medicamentos da ANVISA, um por número de registro
--   (9 dígitos), usado para mostrar a situação do registro (ativo/inativo) e a lista da Portaria 344/98
--   quando o arquivo a informa.
-- As tabelas são substituídas inteiras a cada importação; os produtos da farmácia não são alterados.

CREATE TABLE medicine_catalog (
  ggrem TEXT PRIMARY KEY,
  ean1 TEXT,
  ean2 TEXT,
  ean3 TEXT,
  registration TEXT,
  product_registration TEXT,
  product_name TEXT NOT NULL,
  presentation TEXT,
  substance TEXT,
  laboratory TEXT,
  laboratory_cnpj TEXT,
  therapeutic_class TEXT,
  product_type TEXT,
  price_regime TEXT,
  pf_without_tax NUMERIC(12, 2),
  pf NUMERIC(12, 2),
  pmc NUMERIC(12, 2),
  icms_rate NUMERIC(5, 2) NOT NULL,
  icms_exempt BOOLEAN NOT NULL DEFAULT FALSE,
  hospital_only BOOLEAN NOT NULL DEFAULT FALSE,
  tarja TEXT,
  marketed_last_year BOOLEAN
);
CREATE INDEX medicine_catalog_ean1_idx ON medicine_catalog (ean1);
CREATE INDEX medicine_catalog_ean2_idx ON medicine_catalog (ean2) WHERE ean2 IS NOT NULL;
CREATE INDEX medicine_catalog_ean3_idx ON medicine_catalog (ean3) WHERE ean3 IS NOT NULL;
CREATE INDEX medicine_catalog_product_registration_idx ON medicine_catalog (product_registration);
CREATE INDEX medicine_catalog_name_idx ON medicine_catalog (LOWER(product_name));
CREATE INDEX medicine_catalog_substance_idx ON medicine_catalog (LOWER(substance));

CREATE TABLE anvisa_registrations (
  registration TEXT PRIMARY KEY,
  product_name TEXT NOT NULL,
  regulatory_category TEXT,
  therapeutic_class TEXT,
  holder TEXT,
  active_ingredient TEXT,
  status TEXT,
  expires_on TEXT,
  control_list TEXT
);
CREATE INDEX anvisa_registrations_name_idx ON anvisa_registrations (LOWER(product_name));

CREATE TABLE reference_imports (
  kind TEXT PRIMARY KEY CHECK (kind IN ('cmed_prices', 'anvisa_registrations')),
  file_name TEXT,
  row_count INTEGER NOT NULL,
  published_at TEXT,
  icms_rate NUMERIC(5, 2),
  imported_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  imported_by UUID REFERENCES users(id) ON DELETE SET NULL
);
