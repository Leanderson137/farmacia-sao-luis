-- Remove o que sobrou do sistema antigo e não é mais usado:
-- login (senhas, PIN de gerente, bloqueios), caixa (abertura/fechamento), devolução ao fornecedor,
-- aprovação de desconto pelo gerente e a tabela de controle de migrações da versão em Node.js.
-- Os registros históricos de estoque são mantidos: devoluções ao fornecedor antigas viram ajuste (o saldo não muda).

-- Controle de migrações da versão anterior (substituído pelo Flyway).
DROP TABLE IF EXISTS schema_migrations;

-- Caixa
ALTER TABLE sales DROP COLUMN IF EXISTS cash_session_id;
ALTER TABLE sale_returns DROP COLUMN IF EXISTS cash_session_id;
ALTER TABLE financial_transactions DROP COLUMN IF EXISTS cash_session_id;
DROP TABLE IF EXISTS cash_movements;
DROP TABLE IF EXISTS cash_sessions;
DROP TABLE IF EXISTS cash_registers;

-- Aprovação de desconto pelo gerente (o desconto continua registrado na venda e na auditoria)
ALTER TABLE sales DROP COLUMN IF EXISTS discount_approved_by;
ALTER TABLE sales DROP COLUMN IF EXISTS discount_approved_at;

-- Devolução ao fornecedor
UPDATE movements
   SET type = 'adjustment',
       reason = TRIM(BOTH FROM 'Devolução ao fornecedor (registro anterior). ' || COALESCE(reason, '')),
       ref_type = NULL,
       ref_id = NULL
 WHERE type = 'supplier_return';
ALTER TABLE movements DROP CONSTRAINT movements_type_check;
ALTER TABLE movements ADD CONSTRAINT movements_type_check
  CHECK (type IN ('entry', 'purchase', 'sale', 'sale_return', 'adjustment', 'inventory', 'loss'));
DROP TABLE IF EXISTS supplier_return_items;
DROP TABLE IF EXISTS supplier_returns;

-- Login: a tabela users fica só com o operador da farmácia (em nome de quem as operações são registradas).
ALTER TABLE users
  DROP COLUMN IF EXISTS email,
  DROP COLUMN IF EXISTS password_hash,
  DROP COLUMN IF EXISTS role,
  DROP COLUMN IF EXISTS login_attempts,
  DROP COLUMN IF EXISTS blocked_until,
  DROP COLUMN IF EXISTS manager_pin_hash,
  DROP COLUMN IF EXISTS manager_pin_failed_attempts,
  DROP COLUMN IF EXISTS manager_pin_blocked_until;

-- Categorias do plano de contas que só existiam para o caixa (diferença de caixa) e para a devolução ao fornecedor
-- (crédito de fornecedor). Sem lançamentos, são apagadas; com lançamentos antigos, ficam inativas para manter o histórico.
DELETE FROM chart_of_accounts c
 WHERE c.system_key IN ('cash_difference', 'supplier_credit')
   AND NOT EXISTS (SELECT 1 FROM financial_transactions t WHERE t.chart_account_id = c.id)
   AND NOT EXISTS (SELECT 1 FROM payables p WHERE p.chart_account_id = c.id)
   AND NOT EXISTS (SELECT 1 FROM receivables r WHERE r.chart_account_id = c.id)
   AND NOT EXISTS (SELECT 1 FROM recurring_expenses e WHERE e.chart_account_id = c.id);
UPDATE chart_of_accounts SET system_key = NULL, active = false WHERE system_key IN ('cash_difference', 'supplier_credit');
