import { useState } from 'react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje } from '@/comum/utils/datas'
import { lerDecimal } from '@/comum/utils/formato'
import { fornecedoresApi } from '@/modulos/compras'
import { gastosFixosApi } from '../api'
import { categoriasDeDespesa } from '../categorias'
import type { GastoFixoResponse, PlanoDeContasResponse } from '../tipos'
import { mesDoCampo, mesQueVem, type modelosDeGasto } from './modelos'

export const FormularioDeGastoFixo = ({ item, preset, chart, onClose, onSaved }: { item: GastoFixoResponse | null; preset: typeof modelosDeGasto[number] | null; chart: PlanoDeContasResponse[]; onClose: () => void; onSaved: () => void }) => {
  const suppliers = useConsulta(() => fornecedoresApi.listar())
  const expenseAccounts = categoriasDeDespesa(chart)
  const presetCategory = preset ? expenseAccounts.find((c) => c.name.toLowerCase().includes(preset.category.toLowerCase()))?.id : undefined
  const dayToday = Number(hoje().slice(8, 10))
  const defaultDay = item?.dueDay ?? preset?.dueDay ?? 10
  const [form, setForm] = useState({
    description: item?.description ?? preset?.label ?? '',
    chartAccountId: item?.chartAccountId ?? presetCategory ?? '',
    supplierId: item?.supplierId ?? '',
    amount: item ? String(item.amount).replace('.', ',') : '',
    dueDay: String(defaultDay),
    variableAmount: item?.variableAmount ?? preset?.variable ?? false,
    // Se o dia do vencimento deste mês já passou, começa no mês que vem.
    startsOn: item ? mesDoCampo(item.startsOn) : defaultDay < dayToday ? mesQueVem() : hoje().slice(0, 7),
    endsOn: item?.endsOn ? mesDoCampo(item.endsOn) : '',
    notes: item?.notes ?? ''
  })
  const [startsTouched, setStartsTouched] = useState(Boolean(item))
  const changeDay = (value: string) => setForm({
    ...form, dueDay: value,
    startsOn: startsTouched ? form.startsOn : Number(value) < dayToday ? mesQueVem() : hoje().slice(0, 7)
  })
  const action = useAcao()
  const submit = async () => {
    if (!form.chartAccountId) { action.setError('Escolha a categoria.'); return }
    const payload = {
      ...form, supplierId: form.supplierId || undefined,
      amount: lerDecimal(form.amount), dueDay: Number(form.dueDay),
      startsOn: `${form.startsOn}-01`, endsOn: form.endsOn ? `${form.endsOn}-01` : undefined
    }
    const result = await action.run(() => item ? gastosFixosApi.atualizar(item.id, payload) : gastosFixosApi.cadastrar(payload))
    if (result) onSaved()
  }
  return (
    <Modal open title={item ? 'Editar gasto fixo' : 'Novo gasto fixo'} onClose={onClose} footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}>{item ? 'Salvar alterações' : 'Criar gasto fixo'}</button>
    </>}>
      <MensagemDeErro message={action.error || suppliers.error} />
      <div className="form-grid">
        <Campo label="Descrição *" className="span-all"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Aluguel da loja, salário da Maria..." autoFocus /></Campo>
        <Campo label="Categoria *">
          <select className="form-select" value={form.chartAccountId} onChange={(e) => setForm({ ...form, chartAccountId: e.target.value })}>
            <option value="" disabled>Escolha</option>
            {expenseAccounts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </Campo>
        <Campo label="Fornecedor ou recebedor">
          <select className="form-select" value={form.supplierId} onChange={(e) => setForm({ ...form, supplierId: e.target.value })}>
            <option value="">Nenhum</option>
            {(suppliers.data ?? []).map((sp) => <option key={sp.id} value={sp.id}>{sp.tradeName || sp.legalName}</option>)}
          </select>
        </Campo>
        <Campo label={form.variableAmount ? 'Valor médio por mês (R$) *' : 'Valor por mês (R$) *'}><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" /></Campo>
        <Campo label="Vence todo dia *" hint={Number(form.dueDay) > 28 ? 'Nos meses mais curtos, vence no último dia do mês.' : undefined}>
          <select className="form-select" value={form.dueDay} onChange={(e) => changeDay(e.target.value)}>
            {Array.from({ length: 31 }, (_, i) => <option key={i + 1} value={i + 1}>{i + 1}</option>)}
          </select>
        </Campo>
        <label className="fin-check-line span-all">
          <input type="checkbox" className="form-check-input" checked={form.variableAmount} onChange={(e) => setForm({ ...form, variableAmount: e.target.checked })} />
          <span><strong>O valor muda todo mês</strong> (luz, água). A conta nasce com o valor médio e você confirma o valor real quando a fatura chegar.</span>
        </label>
        <Campo label="Começa em"><input type="month" className="form-control" value={form.startsOn} onChange={(e) => { setStartsTouched(true); setForm({ ...form, startsOn: e.target.value }) }} /></Campo>
        <Campo label="Termina em" hint="Deixe vazio se não tem data para acabar."><input type="month" className="form-control" value={form.endsOn} onChange={(e) => setForm({ ...form, endsOn: e.target.value })} /></Campo>
        <Campo label="Observação" className="span-all"><input className="form-control" value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} placeholder="Contrato, nº do cliente na companhia de energia..." /></Campo>
      </div>
    </Modal>
  )
}
