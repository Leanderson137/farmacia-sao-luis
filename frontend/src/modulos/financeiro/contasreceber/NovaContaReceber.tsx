import { useState } from 'react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { hoje } from '@/comum/utils/datas'
import { lerDecimal } from '@/comum/utils/formato'
import { contasReceberApi } from '../api'
import type { PlanoDeContasResponse } from '../tipos'

/** Um valor a receber que não veio de uma venda. */
export const NovaContaReceber = ({ chart, onClose, onSaved }: { chart: PlanoDeContasResponse[]; onClose: () => void; onSaved: () => void }) => {
  const revenueAccounts = chart.filter((c) => c.kind === 'revenue')
  const [form, setForm] = useState({ description: '', chartAccountId: revenueAccounts[0]?.id ?? '', amount: '', dueDate: hoje(), method: 'outro' })
  const action = useAcao()
  const create = async () => {
    const result = await action.run(() => contasReceberApi.cadastrar({ ...form, amount: lerDecimal(form.amount) }))
    if (result) onSaved()
  }
  return (
    <Modal open title="Nova conta a receber" onClose={onClose} size="sm" footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void create()} disabled={action.busy}>Salvar</button>
    </>}>
      <MensagemDeErro message={action.error} />
      <Campo label="Descrição *"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} autoFocus /></Campo>
      <Campo label="Categoria"><select className="form-select" value={form.chartAccountId} onChange={(e) => setForm({ ...form, chartAccountId: e.target.value })}>{revenueAccounts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Campo>
      <Campo label="Valor (R$) *"><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" /></Campo>
      <Campo label="Vencimento *"><input type="date" className="form-control" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></Campo>
    </Modal>
  )
}
