import { useState } from 'react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje } from '@/comum/utils/datas'
import { lerDecimal } from '@/comum/utils/formato'
import { fornecedoresApi } from '@/modulos/compras'
import { contasPagarApi } from '../api'
import { categoriasDeDespesa } from '../categorias'
import type { PlanoDeContasResponse } from '../tipos'

export const FormularioDeDespesa = ({ chart, onClose, onSaved }: { chart: PlanoDeContasResponse[]; onClose: () => void; onSaved: () => void }) => {
  const suppliers = useConsulta(() => fornecedoresApi.listar())
  const expenseAccounts = categoriasDeDespesa(chart)
  const [form, setForm] = useState({ description: '', chartAccountId: '', supplierId: '', amount: '', dueDate: hoje(), competenceDate: '', installments: '1', documentNumber: '' })
  const action = useAcao()
  const create = async () => {
    if (!form.chartAccountId) { action.setError('Escolha a categoria.'); return }
    const result = await action.run(() => contasPagarApi.cadastrar({
      ...form, supplierId: form.supplierId || undefined,
      amount: lerDecimal(form.amount), competenceDate: form.competenceDate || undefined, installments: Number(form.installments)
    }))
    if (result) onSaved()
  }
  return (
    <Modal open title="Nova despesa" onClose={onClose} footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void create()} disabled={action.busy}>Salvar despesa</button>
    </>}>
      <MensagemDeErro message={action.error || suppliers.error} />
      <div className="form-grid">
        <Campo label="Descrição *" className="span-all"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Aluguel de dezembro, energia, contador..." autoFocus /></Campo>
        <Campo label="Categoria *">
          <select className="form-select" value={form.chartAccountId} onChange={(e) => setForm({ ...form, chartAccountId: e.target.value })}>
            <option value="" disabled>Escolha</option>
            {expenseAccounts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </Campo>
        <Campo label="Fornecedor">
          <select className="form-select" value={form.supplierId} onChange={(e) => setForm({ ...form, supplierId: e.target.value })}>
            <option value="">Nenhum</option>
            {(suppliers.data ?? []).map((s) => <option key={s.id} value={s.id}>{s.tradeName || s.legalName}</option>)}
          </select>
        </Campo>
        <Campo label="Valor total (R$) *"><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" /></Campo>
        <Campo label="Parcelas"><select className="form-select" value={form.installments} onChange={(e) => setForm({ ...form, installments: e.target.value })}>{Array.from({ length: 12 }, (_, i) => <option key={i + 1} value={i + 1}>{i === 0 ? 'À vista' : `${i + 1}x mensais`}</option>)}</select></Campo>
        <Campo label="Vencimento *"><input type="date" className="form-control" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></Campo>
        <Campo label="Mês de referência" hint="Mês a que a despesa pertence no resultado. Se ficar vazio, usa o vencimento."><input type="date" className="form-control" value={form.competenceDate} onChange={(e) => setForm({ ...form, competenceDate: e.target.value })} /></Campo>
        <Campo label="Nº do documento"><input className="form-control" value={form.documentNumber} onChange={(e) => setForm({ ...form, documentNumber: e.target.value })} /></Campo>
      </div>
      <p className="fin-note mb-0">Se a despesa se repete todo mês (aluguel, luz, salário), cadastre em "Gastos fixos": a conta de cada mês é criada sozinha.</p>
    </Modal>
  )
}
