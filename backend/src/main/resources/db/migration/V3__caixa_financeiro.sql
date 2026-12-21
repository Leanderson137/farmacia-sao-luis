-- 003_caixa_financeiro: caixa (sessões, sangria, suprimento), devoluções de venda
-- e financeiro (contas, plano de contas, contas a pagar e a receber, lançamentos).

CREATE TABLE financial_accounts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL UNIQUE,
  kind TEXT NOT NULL CHECK (kind IN ('cash', 'bank', 'acquirer')),
  opening_balance NUMERIC(14, 2) NOT NULL DEFAULT 0,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  system_key TEXT UNIQUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO financial_accounts (name, kind, system_key) VALUES
  ('Caixa da loja', 'cash', 'store_cash'),
  ('Conta bancária', 'bank', 'main_bank'),
  ('Recebíveis de cartão e Pix', 'acquirer', 'acquirer');

-- Plano de contas. dre_group define a linha da DRE.
CREATE TABLE chart_of_accounts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  code TEXT NOT NULL UNIQUE,
  name TEXT NOT NULL,
  kind TEXT NOT NULL CHECK (kind IN ('revenue', 'expense')),
  dre_group TEXT NOT NULL CHECK (dre_group IN (
    'receita_bruta', 'deducoes', 'cmv', 'despesa_pessoal', 'despesa_ocupacao',
    'despesa_administrativa', 'despesa_comercial', 'despesa_financeira',
    'receita_financeira', 'outras_receitas', 'outras_despesas', 'nao_operacional'
  )),
  system_key TEXT UNIQUE,
  active BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO chart_of_accounts (code, name, kind, dre_group, system_key) VALUES
  ('1.01', 'Venda de mercadorias', 'revenue', 'receita_bruta', 'sales_revenue'),
  ('1.02', 'Receitas financeiras', 'revenue', 'receita_financeira', NULL),
  ('1.03', 'Outras receitas', 'revenue', 'outras_receitas', NULL),
  ('2.01', 'Impostos sobre vendas (Simples/ICMS/PIS/COFINS)', 'expense', 'deducoes', 'sales_taxes'),
  ('2.02', 'Compra de mercadorias', 'expense', 'nao_operacional', 'purchases'),
  ('3.01', 'Salários e encargos', 'expense', 'despesa_pessoal', NULL),
  ('3.02', 'Pró-labore', 'expense', 'despesa_pessoal', NULL),
  ('3.03', 'Aluguel', 'expense', 'despesa_ocupacao', NULL),
  ('3.04', 'Energia, água e internet', 'expense', 'despesa_ocupacao', NULL),
  ('3.05', 'Contabilidade', 'expense', 'despesa_administrativa', NULL),
  ('3.06', 'Sistemas e softwares', 'expense', 'despesa_administrativa', NULL),
  ('3.07', 'Material de escritório e limpeza', 'expense', 'despesa_administrativa', NULL),
  ('3.08', 'Marketing e propaganda', 'expense', 'despesa_comercial', NULL),
  ('3.09', 'Taxas de cartão e Pix', 'expense', 'despesa_financeira', 'card_fees'),
  ('3.10', 'Tarifas bancárias e juros', 'expense', 'despesa_financeira', NULL),
  ('3.11', 'Outras despesas', 'expense', 'outras_despesas', NULL),
  ('4.01', 'Transferência entre contas', 'expense', 'nao_operacional', 'transfer'),
  ('4.02', 'Diferença de caixa', 'expense', 'outras_despesas', 'cash_difference'),
  ('4.03', 'Devolução de venda (reembolso)', 'expense', 'nao_operacional', 'sale_refund'),
  ('4.04', 'Crédito de fornecedor', 'revenue', 'nao_operacional', 'supplier_credit');

-- Taxas e prazos de recebimento por forma de pagamento (configurável no painel)
CREATE TABLE payment_method_settings (
  method TEXT PRIMARY KEY CHECK (method IN ('dinheiro', 'pix', 'debito', 'credito')),
  fee_percent NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (fee_percent >= 0 AND fee_percent < 100),
  settlement_days INTEGER NOT NULL DEFAULT 0 CHECK (settlement_days >= 0),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
INSERT INTO payment_method_settings (method, fee_percent, settlement_days) VALUES
  ('dinheiro', 0, 0), ('pix', 0, 0), ('debito', 0, 1), ('credito', 0, 30);

CREATE TABLE cash_registers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL UNIQUE,
  active BOOLEAN NOT NULL DEFAULT TRUE
);
INSERT INTO cash_registers (name) VALUES ('Caixa 1');

CREATE TABLE cash_sessions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  session_number BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
  cash_register_id UUID NOT NULL REFERENCES cash_registers(id) ON DELETE RESTRICT,
  status TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'closed')),
  opened_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  opened_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  opening_amount NUMERIC(12, 2) NOT NULL CHECK (opening_amount >= 0),
  closed_by UUID REFERENCES users(id) ON DELETE RESTRICT,
  closed_at TIMESTAMPTZ,
  expected_cash NUMERIC(12, 2),
  counted_cash NUMERIC(12, 2),
  cash_difference NUMERIC(12, 2),
  totals_by_method JSONB,
  notes TEXT
);
CREATE UNIQUE INDEX cash_sessions_one_open_per_register ON cash_sessions (cash_register_id) WHERE status = 'open';

CREATE TABLE cash_movements (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  cash_session_id UUID NOT NULL REFERENCES cash_sessions(id) ON DELETE RESTRICT,
  type TEXT NOT NULL CHECK (type IN ('withdrawal', 'supply')),
  amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
  reason TEXT NOT NULL,
  destination_account_id UUID REFERENCES financial_accounts(id) ON DELETE RESTRICT,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE sales ADD COLUMN cash_session_id UUID REFERENCES cash_sessions(id) ON DELETE RESTRICT;
CREATE INDEX sales_cash_session_idx ON sales (cash_session_id);

CREATE TABLE sale_returns (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  return_number BIGINT GENERATED ALWAYS AS IDENTITY UNIQUE,
  sale_id UUID NOT NULL REFERENCES sales(id) ON DELETE RESTRICT,
  kind TEXT NOT NULL CHECK (kind IN ('cancellation', 'return')),
  reason TEXT NOT NULL,
  refund_method TEXT NOT NULL CHECK (refund_method IN ('dinheiro', 'pix', 'estorno_cartao')),
  refund_amount NUMERIC(12, 2) NOT NULL CHECK (refund_amount >= 0),
  cost_amount NUMERIC(14, 4) NOT NULL DEFAULT 0,
  cash_session_id UUID REFERENCES cash_sessions(id) ON DELETE RESTRICT,
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX sale_returns_sale_idx ON sale_returns (sale_id);

CREATE TABLE sale_return_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  sale_return_id UUID NOT NULL REFERENCES sale_returns(id) ON DELETE RESTRICT,
  sale_item_id UUID NOT NULL REFERENCES sale_items(id) ON DELETE RESTRICT,
  quantity INTEGER NOT NULL CHECK (quantity > 0),
  amount NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
  -- TRUE: volta para o lote de origem; FALSE: vai para perda (avaria/violado)
  restock BOOLEAN NOT NULL
);

CREATE TABLE payables (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  description TEXT NOT NULL,
  supplier_id UUID REFERENCES suppliers(id) ON DELETE RESTRICT,
  chart_account_id UUID NOT NULL REFERENCES chart_of_accounts(id) ON DELETE RESTRICT,
  document_number TEXT,
  competence_date DATE NOT NULL,
  due_date DATE NOT NULL,
  amount NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
  paid_amount NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (paid_amount >= 0),
  status TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'partial', 'paid', 'cancelled')),
  installment_number SMALLINT NOT NULL DEFAULT 1,
  installment_total SMALLINT NOT NULL DEFAULT 1,
  goods_receipt_id UUID REFERENCES goods_receipts(id) ON DELETE RESTRICT,
  notes TEXT,
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT payables_paid_le_amount CHECK (paid_amount <= amount)
);
CREATE INDEX payables_due_idx ON payables (status, due_date);

CREATE TABLE receivables (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  description TEXT NOT NULL,
  customer_id UUID REFERENCES customers(id) ON DELETE RESTRICT,
  chart_account_id UUID NOT NULL REFERENCES chart_of_accounts(id) ON DELETE RESTRICT,
  method TEXT CHECK (method IS NULL OR method IN ('pix', 'debito', 'credito', 'boleto', 'outro')),
  competence_date DATE NOT NULL,
  due_date DATE NOT NULL,
  gross_amount NUMERIC(14, 2) NOT NULL CHECK (gross_amount > 0),
  fee_amount NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (fee_amount >= 0),
  amount NUMERIC(14, 2) NOT NULL CHECK (amount >= 0),
  received_amount NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (received_amount >= 0),
  status TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'partial', 'received', 'cancelled')),
  sale_id UUID REFERENCES sales(id) ON DELETE RESTRICT,
  sale_payment_id UUID REFERENCES sale_payments(id) ON DELETE RESTRICT,
  notes TEXT,
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CONSTRAINT receivables_received_le_amount CHECK (received_amount <= amount)
);
CREATE INDEX receivables_due_idx ON receivables (status, due_date);

-- Lançamentos realizados (dinheiro que entrou ou saiu de uma conta). Base do fluxo de caixa.
CREATE TABLE financial_transactions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  account_id UUID NOT NULL REFERENCES financial_accounts(id) ON DELETE RESTRICT,
  direction TEXT NOT NULL CHECK (direction IN ('in', 'out')),
  amount NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
  occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  chart_account_id UUID NOT NULL REFERENCES chart_of_accounts(id) ON DELETE RESTRICT,
  description TEXT NOT NULL,
  payable_id UUID REFERENCES payables(id) ON DELETE RESTRICT,
  receivable_id UUID REFERENCES receivables(id) ON DELETE RESTRICT,
  sale_id UUID REFERENCES sales(id) ON DELETE RESTRICT,
  sale_return_id UUID REFERENCES sale_returns(id) ON DELETE RESTRICT,
  cash_session_id UUID REFERENCES cash_sessions(id) ON DELETE RESTRICT,
  transfer_group UUID,
  created_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX financial_transactions_account_idx ON financial_transactions (account_id, occurred_at);
CREATE INDEX financial_transactions_occurred_idx ON financial_transactions (occurred_at);
