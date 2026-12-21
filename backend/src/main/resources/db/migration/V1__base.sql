-- 001_base: estrutura base (usuários, catálogo, lotes, movimentações, vendas, alertas, auditoria)
-- Substitui o antigo database/schema.sql. O custo passa a existir no lote.

CREATE TABLE users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL,
  email TEXT NOT NULL,
  password_hash TEXT NOT NULL,
  manager_pin_hash TEXT,
  manager_pin_failed_attempts INTEGER NOT NULL DEFAULT 0 CHECK (manager_pin_failed_attempts >= 0),
  manager_pin_blocked_until TIMESTAMPTZ,
  -- O sistema tem um único perfil: administrador.
  role TEXT NOT NULL DEFAULT 'admin' CHECK (role = 'admin'),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  login_attempts INTEGER NOT NULL DEFAULT 0 CHECK (login_attempts >= 0),
  blocked_until TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX users_email_lower_unique ON users (LOWER(email));

CREATE TABLE audit_log (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  user_id UUID REFERENCES users(id) ON DELETE SET NULL,
  action TEXT NOT NULL,
  entity TEXT NOT NULL,
  entity_id TEXT,
  before_data JSONB,
  after_data JSONB,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX audit_log_entity_idx ON audit_log (entity, entity_id);
CREATE INDEX audit_log_created_at_idx ON audit_log (created_at DESC);

CREATE TABLE categories (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL UNIQUE,
  description TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO categories (name, description) VALUES
  ('Analgésicos e antitérmicos', 'Medicamentos para controle de dor e febre.'),
  ('Anti-inflamatórios', 'Medicamentos classificados como anti-inflamatórios.'),
  ('Antialérgicos', 'Medicamentos para alergias.'),
  ('Antibióticos', 'Medicamentos antibióticos; seguir as regras de dispensação aplicáveis.'),
  ('Antigripais e descongestionantes', 'Medicamentos para sintomas de gripe e congestão.'),
  ('Cardiovasculares', 'Medicamentos para organização do estoque cardiovascular.'),
  ('Controlados', 'Medicamentos sujeitos a controle especial (Portaria 344/98).'),
  ('Dermatológicos', 'Medicamentos de uso dermatológico.'),
  ('Diabetes', 'Medicamentos e itens para controle do diabetes.'),
  ('Gastrointestinais', 'Medicamentos de uso gastrointestinal.'),
  ('Primeiros socorros', 'Itens de primeiros socorros e curativos.'),
  ('Respiratórios', 'Medicamentos de uso respiratório.'),
  ('Saúde e higiene', 'Produtos de saúde e higiene pessoal.'),
  ('Vitaminas e suplementos', 'Vitaminas e suplementos para organização de estoque.');

CREATE TABLE products (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL,
  active_ingredient TEXT,
  concentration TEXT,
  presentation TEXT,
  manufacturer TEXT,
  sku TEXT NOT NULL UNIQUE,
  barcode TEXT,
  category_id UUID NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
  unit_of_measure TEXT NOT NULL DEFAULT 'UN',
  -- Último custo de compra: só referência para preço. O lucro usa o custo do lote.
  last_cost NUMERIC(12, 4) NOT NULL DEFAULT 0 CHECK (last_cost >= 0),
  sale_price NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (sale_price >= 0),
  pmc NUMERIC(12, 2) CHECK (pmc IS NULL OR pmc >= 0),
  minimum_stock INTEGER NOT NULL DEFAULT 0 CHECK (minimum_stock >= 0),
  alert_days_before_expiry INTEGER NOT NULL DEFAULT 15 CHECK (alert_days_before_expiry >= 1),
  -- Regulatório
  anvisa_registration TEXT,
  drug_type TEXT CHECK (drug_type IS NULL OR drug_type IN ('referencia', 'generico', 'similar', 'nao_medicamento')),
  tarja TEXT CHECK (tarja IS NULL OR tarja IN ('sem_tarja', 'vermelha', 'preta')),
  control_list TEXT CHECK (control_list IS NULL OR control_list IN
    ('A1', 'A2', 'A3', 'B1', 'B2', 'C1', 'C2', 'C3', 'C4', 'C5', 'ANTIMICROBIANO')),
  requires_prescription BOOLEAN NOT NULL DEFAULT FALSE,
  retains_prescription BOOLEAN NOT NULL DEFAULT FALSE,
  -- Fiscal (o perfil tributário completo depende do regime)
  ncm TEXT CHECK (ncm IS NULL OR ncm ~ '^[0-9]{8}$'),
  cest TEXT CHECK (cest IS NULL OR cest ~ '^[0-9]{7}$'),
  tax_origin SMALLINT CHECK (tax_origin IS NULL OR tax_origin BETWEEN 0 AND 8),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX products_category_id_idx ON products (category_id);
CREATE INDEX products_name_idx ON products (LOWER(name));
CREATE INDEX products_active_ingredient_idx ON products (LOWER(active_ingredient));
CREATE UNIQUE INDEX products_barcode_unique ON products (barcode) WHERE barcode IS NOT NULL AND barcode <> '';

CREATE TABLE sales_campaigns (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL,
  discount_percent NUMERIC(5, 2) NOT NULL CHECK (discount_percent > 0 AND discount_percent <= 100),
  product_id UUID REFERENCES products(id) ON DELETE RESTRICT,
  category_id UUID REFERENCES categories(id) ON DELETE RESTRICT,
  starts_at TIMESTAMPTZ NOT NULL,
  ends_at TIMESTAMPTZ NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT sales_campaigns_single_target CHECK ((product_id IS NOT NULL) <> (category_id IS NOT NULL)),
  CONSTRAINT sales_campaigns_valid_period CHECK (starts_at < ends_at)
);
CREATE INDEX sales_campaigns_active_period_idx ON sales_campaigns (active, starts_at, ends_at);

CREATE TABLE lots (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
  lot_number TEXT NOT NULL,
  manufacture_date DATE,
  expiration_date DATE NOT NULL,
  quantity INTEGER NOT NULL DEFAULT 0 CHECK (quantity >= 0),
  unit_cost NUMERIC(12, 4) NOT NULL CHECK (unit_cost >= 0),
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'expiring_soon', 'expired', 'discarded')),
  received_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT lots_product_number_unique UNIQUE (product_id, lot_number),
  CONSTRAINT lots_valid_dates CHECK (manufacture_date IS NULL OR manufacture_date <= expiration_date)
);
CREATE INDEX lots_product_id_idx ON lots (product_id);
CREATE INDEX lots_status_expiration_idx ON lots (status, expiration_date);

-- Toda alteração de saldo de lote passa por aqui. quantity_delta tem sinal.
CREATE TABLE movements (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  lot_id UUID NOT NULL REFERENCES lots(id) ON DELETE RESTRICT,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  type TEXT NOT NULL CHECK (type IN (
    'entry', 'purchase', 'sale', 'sale_return', 'supplier_return', 'adjustment', 'inventory', 'loss'
  )),
  quantity_delta INTEGER NOT NULL CHECK (quantity_delta <> 0),
  balance_after INTEGER NOT NULL CHECK (balance_after >= 0),
  unit_cost NUMERIC(12, 4) NOT NULL CHECK (unit_cost >= 0),
  loss_reason TEXT CHECK (loss_reason IS NULL OR loss_reason IN ('vencimento', 'avaria', 'furto', 'recolhimento', 'outro')),
  reason TEXT,
  ref_type TEXT,
  ref_id UUID,
  moved_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT movements_loss_reason CHECK ((type = 'loss') = (loss_reason IS NOT NULL))
);
CREATE INDEX movements_lot_id_idx ON movements (lot_id);
CREATE INDEX movements_moved_at_idx ON movements (moved_at DESC);
CREATE INDEX movements_ref_idx ON movements (ref_type, ref_id);

CREATE TABLE customers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL,
  cpf TEXT NOT NULL,
  phone TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT customers_cpf_digits CHECK (cpf ~ '^[0-9]{11}$')
);
CREATE UNIQUE INDEX customers_cpf_unique ON customers (cpf);

CREATE TABLE sales (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_number BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
  customer_id UUID REFERENCES customers(id) ON DELETE RESTRICT,
  customer_name TEXT,
  customer_cpf TEXT,
  subtotal NUMERIC(12, 2) NOT NULL CHECK (subtotal >= 0),
  campaign_discount_total NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (campaign_discount_total >= 0),
  item_discount_total NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (item_discount_total >= 0),
  sale_discount_total NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (sale_discount_total >= 0),
  discount_total NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (discount_total >= 0),
  total NUMERIC(12, 2) NOT NULL CHECK (total >= 0),
  cost_total NUMERIC(14, 4) NOT NULL DEFAULT 0 CHECK (cost_total >= 0),
  status TEXT NOT NULL DEFAULT 'completed' CHECK (status IN ('completed', 'cancelled', 'partially_returned', 'returned')),
  sold_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  discount_approved_by UUID REFERENCES users(id) ON DELETE RESTRICT,
  discount_approved_at TIMESTAMPTZ,
  cancelled_by UUID REFERENCES users(id) ON DELETE RESTRICT,
  cancelled_at TIMESTAMPTZ,
  cancel_reason TEXT,
  sold_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX sales_sold_at_idx ON sales (sold_at DESC);

CREATE TABLE sale_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id UUID NOT NULL REFERENCES sales(id) ON DELETE RESTRICT,
  product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
  lot_id UUID NOT NULL REFERENCES lots(id) ON DELETE RESTRICT,
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  returned_quantity INTEGER NOT NULL DEFAULT 0 CHECK (returned_quantity >= 0),
  unit_price NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),
  -- Custo do lote baixado, copiado no momento da venda.
  unit_cost NUMERIC(12, 4) NOT NULL CHECK (unit_cost >= 0),
  campaign_id UUID REFERENCES sales_campaigns(id) ON DELETE SET NULL,
  campaign_name TEXT,
  campaign_discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (campaign_discount_amount >= 0),
  discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
  sale_discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (sale_discount_amount >= 0),
  line_total NUMERIC(12, 2) NOT NULL CHECK (line_total >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT sale_items_returned_le_quantity CHECK (returned_quantity <= quantity)
);
CREATE INDEX sale_items_sale_id_idx ON sale_items (sale_id);
CREATE INDEX sale_items_product_id_idx ON sale_items (product_id);

CREATE TABLE sale_payments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_id UUID NOT NULL REFERENCES sales(id) ON DELETE RESTRICT,
  method TEXT NOT NULL CHECK (method IN ('dinheiro', 'pix', 'debito', 'credito')),
  amount NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
  amount_received NUMERIC(12, 2) NOT NULL CHECK (amount_received >= 0),
  change_given NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (change_given >= 0),
  installments SMALLINT NOT NULL DEFAULT 1 CHECK (installments BETWEEN 1 AND 12),
  card_brand TEXT,
  authorization_code TEXT,
  nsu TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX sale_payments_sale_id_idx ON sale_payments (sale_id);

CREATE TABLE alerts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  lot_id UUID NOT NULL REFERENCES lots(id) ON DELETE RESTRICT,
  level TEXT NOT NULL CHECK (level IN ('normal', 'attention', 'critical')),
  seen BOOLEAN NOT NULL DEFAULT FALSE,
  triggered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  -- Um alerta por lote e nível: a rotina diária não duplica mais.
  CONSTRAINT alerts_lot_level_unique UNIQUE (lot_id, level)
);
CREATE INDEX alerts_seen_triggered_at_idx ON alerts (seen, triggered_at DESC);
