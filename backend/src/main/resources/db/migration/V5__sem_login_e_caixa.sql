-- 005_sem_login_e_caixa: o sistema passa a funcionar sem login e sem abertura de caixa.
--
-- Todas as operações ficam registradas em nome de um único operador. Se já existir um usuário
-- (criado quando havia login), ele é reaproveitado e o histórico continua no nome dele.
-- As tabelas de caixa (cash_registers, cash_sessions, cash_movements) são mantidas apenas
-- para preservar o histórico; nada novo é gravado nelas.

INSERT INTO users (name, email, password_hash)
SELECT 'Farmácia São Luís', 'sistema@farmaciasaoluis.local', '!'
WHERE NOT EXISTS (SELECT 1 FROM users);

-- Sessões de caixa que ficaram abertas são encerradas sem conferência.
UPDATE cash_sessions SET status = 'closed', closed_at = NOW(),
  notes = TRIM(BOTH FROM COALESCE(notes, '') || ' Encerrada automaticamente: o sistema deixou de usar caixa.')
WHERE status = 'open';
