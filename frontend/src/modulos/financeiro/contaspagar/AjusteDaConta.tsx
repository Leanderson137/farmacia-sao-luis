import { useState } from 'react'
import { Check } from 'lucide-react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { formatarDinheiro, lerDecimal } from '@/comum/utils/formato'
import { contasPagarApi } from '../api'
import type { ContaPagarResponse } from '../tipos'

/** Confirma o valor real de uma conta (a fatura de luz chegou) ou muda o vencimento antes de pagar. */
export const AjusteDaConta = ({ row, onClose, onDone }: { row: ContaPagarResponse; onClose: () => void; onDone: () => void }) => {
  const [form, setForm] = useState({ amount: String(row.amount).replace('.', ','), dueDate: row.dueDate })
  const action = useAcao()
  const submit = async () => {
    const result = await action.run(() => contasPagarApi.ajustar(row.id, { amount: lerDecimal(form.amount), dueDate: form.dueDate }))
    if (result) onDone()
  }
  return (
    <Modal open title={row.estimated ? 'Confirmar o valor da conta' : 'Ajustar a conta'} onClose={onClose} size="sm" footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}><Check size={16} />Confirmar</button>
    </>}>
      <div className="fin-settle-head">
        <strong>{row.description}</strong>
        <span>{row.estimated ? `Valor estimado ${formatarDinheiro(row.amount)}. Digite o valor que veio na fatura.` : `Valor atual ${formatarDinheiro(row.amount)}.`}</span>
      </div>
      <MensagemDeErro message={action.error} />
      <Campo label="Valor da conta (R$)"><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" autoFocus /></Campo>
      <Campo label="Vencimento"><input type="date" className="form-control" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></Campo>
    </Modal>
  )
}
