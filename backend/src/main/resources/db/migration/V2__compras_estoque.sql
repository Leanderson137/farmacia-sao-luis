-- 002_compras_estoque: fornecedores, pedidos de compra, recebimento de mercadoria,
-- devolução ao fornecedor e inventário.

CREATE TABLE suppliers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  cnpj TEXT NOT NULL CHECK (cnpj ~ '^[0-9]{14}$'),
  legal_name TEXT NOT NULL,
  trade_name TEXT,
  state_registration TEXT,
  phone TEXT,
  email TEXT,
  contact_name TEXT,
  lead_time_days INTEGER NOT NULL DEFAULT 3 CHECK (lead_time_days >= 0),
  payment_terms_days INTEGER NOT NULL DEFAULT 30 CHECK (payment_terms_days >= 0),
  notes TEXT,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX suppliers_cnpj_unique ON suppliers (cnpj);

CREATE TABLE purchase_orders (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_number BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
  supplier_id UUID NOT NULL REFERENCES suppliers(id) ON DELETE RESTRICT,
  status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'sent', 'partial', 'received', 'cancelled')),
  expected_date DATE,
  notes TEXT,
  total NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total >= 0),
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE purchase_order_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  purchase_order_id UUID NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
  product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  unit_cost NUMERIC(12, 4) NOT NULL CHECK (unit_cost >= 0),
  received_quantity INTEGER NOT NULL DEFAULT 0 CHECK (received_quantity >= 0),
  CONSTRAINT purchase_order_items_unique_product UNIQUE (purchase_order_id, product_id)
);

-- Recebimento de mercadoria (nota fiscal de entrada). Gera lotes, movimentações e contas a pagar.
CREATE TABLE goods_receipts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  receipt_number BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
  supplier_id UUID NOT NULL REFERENCES suppliers(id) ON DELETE RESTRICT,
  purchase_order_id UUID REFERENCES purchase_orders(id) ON DELETE RESTRICT,
  invoice_number TEXT NOT NULL,
  invoice_series TEXT,
  invoice_key TEXT CHECK (invoice_key IS NULL OR invoice_key ~ '^[0-9]{44}$'),
  issue_date DATE NOT NULL,
  products_total NUMERIC(14, 2) NOT NULL CHECK (products_total >= 0),
  freight NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (freight >= 0),
  other_costs NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (other_costs >= 0),
  discount NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (discount >= 0),
  total NUMERIC(14, 2) NOT NULL CHECK (total >= 0),
  status TEXT NOT NULL DEFAULT 'posted' CHECK (status IN ('posted', 'cancelled')),
  notes TEXT,
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  received_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX goods_receipts_invoice_unique
  ON goods_receipts (supplier_id, invoice_number, COALESCE(invoice_series, '')) WHERE status = 'posted';
CREATE UNIQUE INDEX goods_receipts_key_unique ON goods_receipts (invoice_key) WHERE invoice_key IS NOT NULL AND status = 'posted';

CREATE TABLE goods_receipt_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  goods_receipt_id UUID NOT NULL REFERENCES goods_receipts(id) ON DELETE RESTRICT,
  product_id UUID NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
  lot_id UUID NOT NULL REFERENCES lots(id) ON DELETE RESTRICT,
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  -- Custo da nota (sem rateio) e custo final do lote (com frete/outros/desconto rateados)
  invoice_unit_cost NUMERIC(12, 4) NOT NULL CHECK (invoice_unit_cost >= 0),
  landed_unit_cost NUMERIC(12, 4) NOT NULL CHECK (landed_unit_cost >= 0)
);
CREATE INDEX goods_receipt_items_receipt_idx ON goods_receipt_items (goods_receipt_id);

ALTER TABLE lots ADD COLUMN supplier_id UUID REFERENCES suppliers(id) ON DELETE RESTRICT;
ALTER TABLE lots ADD COLUMN goods_receipt_id UUID REFERENCES goods_receipts(id) ON DELETE RESTRICT;

CREATE TABLE supplier_returns (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  return_number BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
  supplier_id UUID NOT NULL REFERENCES suppliers(id) ON DELETE RESTRICT,
  reason TEXT NOT NULL,
  total NUMERIC(14, 2) NOT NULL CHECK (total >= 0),
  -- Como o fornecedor compensa: abatimento em contas a pagar ou crédito/reembolso
  settlement TEXT NOT NULL DEFAULT 'credit' CHECK (settlement IN ('credit', 'refund', 'replacement')),
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE supplier_return_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  supplier_return_id UUID NOT NULL REFERENCES supplier_returns(id) ON DELETE RESTRICT,
  lot_id UUID NOT NULL REFERENCES lots(id) ON DELETE RESTRICT,
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  unit_cost NUMERIC(12, 4) NOT NULL CHECK (unit_cost >= 0)
);

CREATE TABLE inventory_counts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  count_number BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
  description TEXT NOT NULL,
  category_id UUID REFERENCES categories(id) ON DELETE RESTRICT,
  status TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'closed', 'cancelled')),
  started_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  closed_by UUID REFERENCES users(id) ON DELETE RESTRICT,
  started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  closed_at TIMESTAMPTZ
);

CREATE TABLE inventory_count_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  inventory_count_id UUID NOT NULL REFERENCES inventory_counts(id) ON DELETE CASCADE,
  lot_id UUID NOT NULL REFERENCES lots(id) ON DELETE RESTRICT,
  system_quantity INTEGER NOT NULL CHECK (system_quantity >= 0),
  counted_quantity INTEGER CHECK (counted_quantity IS NULL OR counted_quantity >= 0),
  unit_cost NUMERIC(12, 4) NOT NULL,
  CONSTRAINT inventory_count_items_unique UNIQUE (inventory_count_id, lot_id)
);
