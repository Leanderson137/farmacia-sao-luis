-- Gastos fixos: despesas que se repetem todo mês (aluguel, luz, água, internet, salários, contador...).
-- Cada gasto fixo gera sozinho a conta a pagar de cada mês, uma única vez por mês.

CREATE TABLE IF NOT EXISTS recurring_expenses (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  description text NOT NULL,
  chart_account_id uuid NOT NULL REFERENCES chart_of_accounts(id) ON DELETE RESTRICT,
  supplier_id uuid REFERENCES suppliers(id) ON DELETE SET NULL,
  amount numeric(14,2) NOT NULL CHECK (amount > 0),
  due_day smallint NOT NULL CHECK (due_day BETWEEN 1 AND 31),
  -- Luz e água mudam todo mês: a conta nasce com o valor estimado e você confirma quando a fatura chegar.
  variable_amount boolean NOT NULL DEFAULT false,
  starts_on date NOT NULL,
  ends_on date,
  active boolean NOT NULL DEFAULT true,
  notes text,
  created_by uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE payables ADD COLUMN IF NOT EXISTS recurring_expense_id uuid REFERENCES recurring_expenses(id) ON DELETE SET NULL;
ALTER TABLE payables ADD COLUMN IF NOT EXISTS estimated boolean NOT NULL DEFAULT false;

-- Garante uma única conta por gasto fixo em cada mês.
CREATE UNIQUE INDEX IF NOT EXISTS payables_recurring_month_uq
  ON payables (recurring_expense_id, (date_trunc('month', competence_date::timestamp)))
  WHERE recurring_expense_id IS NOT NULL;
