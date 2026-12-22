import { useState } from 'react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { hoje } from '@/comum/utils/datas'
import { lerDecimal } from '@/comum/utils/formato'
import { lancamentosApi } from '../api'
import type { ContaFinanceiraResponse, PlanoDeContasResponse } from '../tipos'

export type TipoDeLancamento = 'in' | 'out' | 'transfer'

/** Entrada, saída ou transferência lançada à mão. */
export const NovoLancamento = ({ kind, accounts, chart, accountId, onClose, onSaved }: {
  kind: TipoDeLancamento; accounts: ContaFinanceiraResponse[]; chart: PlanoDeContasResponse[]; accountId: string
  onClose: () => void; onSaved: () => void
}) => {
  const [form, setForm] = useState({ accountId, targetAccountId: '', chartAccountId: '', amount: '', description: '', occurredAt: hoje() })
  const action = useAcao()
  // As categorias do sistema (vendas, compras, taxas) são lançadas sozinhas.
  const categories = chart.filter((c) => c.kind === (kind === 'in' ? 'revenue' : 'expense') && !c.systemKey)
  const submit = async () => {
    const result = await action.run(() => lancamentosApi.cadastrar({
      kind, accountId: form.accountId, targetAccountId: form.targetAccountId, amount: lerDecimal(form.amount),
      description: form.description, occurredAt: form.occurredAt, chartAccountId: form.chartAccountId || categories[0]?.id
    }))
    if (result) onSaved()
  }
  return (
    <Modal open title={kind === 'transfer' ? 'Transferência entre contas' : kind === 'in' ? 'Entrada de dinheiro' : 'Saída de dinheiro'} onClose={onClose} size="sm" footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}>Lançar</button>
    </>}>
      <MensagemDeErro message={action.error} />
      <Campo label={kind === 'transfer' ? 'Sai da conta' : 'Conta'}><select className="form-select" value={form.accountId} onChange={(e) => setForm({ ...form, accountId: e.target.value })}>{accounts.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}</select></Campo>
      {kind === 'transfer' ? (
        <Campo label="Entra na conta"><select className="form-select" value={form.targetAccountId} onChange={(e) => setForm({ ...form, targetAccountId: e.target.value })}><option value="">Selecione</option>{accounts.filter((a) => a.id !== form.accountId).map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}</select></Campo>
      ) : (
        <Campo label="Categoria"><select className="form-select" value={form.chartAccountId} onChange={(e) => setForm({ ...form, chartAccountId: e.target.value })}>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select></Campo>
      )}
      <Campo label="Valor (R$) *"><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" autoFocus /></Campo>
      <Campo label="Descrição *"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder={kind === 'transfer' ? 'Depósito do caixa no banco' : ''} /></Campo>
      <Campo label="Data"><input type="date" className="form-control" value={form.occurredAt} onChange={(e) => setForm({ ...form, occurredAt: e.target.value })} /></Campo>
    </Modal>
  )
}
