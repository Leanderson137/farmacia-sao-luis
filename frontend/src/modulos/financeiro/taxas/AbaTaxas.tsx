import { type ReactNode, useState } from 'react'
import { Check, Plus } from 'lucide-react'
import { MensagemDeErro } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { lerDecimal } from '@/comum/utils/formato'
import { formasDePagamento } from '@/comum/utils/rotulos'
import { planoDeContasApi, taxasApi } from '../api'
import { gruposDoResultado } from '../categorias'
import type { PlanoDeContasResponse } from '../tipos'

export const AbaTaxas = ({ chart, reloadChart }: { chart: PlanoDeContasResponse[]; reloadChart: () => void }) => {
  const settings = useConsulta(() => taxasApi.listar())
  const [values, setValues] = useState<Record<string, { feePercent: string; settlementDays: string }>>({})
  const [newChart, setNewChart] = useState({ code: '', name: '', kind: 'expense', dreGroup: 'outras_despesas' })
  const [saved, setSaved] = useState(false)
  const action = useAcao()
  const current = (method: string, key: 'feePercent' | 'settlementDays') =>
    values[method]?.[key] ?? String(settings.data?.find((s) => s.method === method)?.[key] ?? '').replace('.', ',')
  const saveSettings = async () => {
    const result = await action.run(() => taxasApi.atualizar({
      settings: (settings.data ?? []).map((s) => ({ method: s.method, feePercent: lerDecimal(current(s.method, 'feePercent')), settlementDays: Number(current(s.method, 'settlementDays')) }))
    }))
    if (result) { setValues({}); setSaved(true); void settings.reload() }
  }
  const addChart = async () => {
    const result = await action.run(() => planoDeContasApi.cadastrar(newChart))
    if (result) { setNewChart({ code: '', name: '', kind: 'expense', dreGroup: 'outras_despesas' }); reloadChart() }
  }
  const section = (kind: 'revenue' | 'expense'): ReactNode => (
    <ul className="fin-chart-list">
      {chart.filter((c) => c.kind === kind).map((c) => (
        <li key={c.id}><span>{c.name}{c.systemKey && <em> · do sistema</em>}</span><small>{gruposDoResultado[c.dreGroup]}</small></li>
      ))}
    </ul>
  )
  return (
    <>
      <MensagemDeErro message={action.error || settings.error} />
      <section className="fin-card">
        <header className="fin-card-head">
          <div>
            <h3>Taxas e prazos da maquininha e do Pix</h3>
            <p>Use os valores do seu contrato. Valem para as próximas vendas. No crédito parcelado, a 1ª parcela cai no prazo abaixo e as outras a cada 30 dias.</p>
          </div>
          <button type="button" className="stk-btn primary" onClick={() => void saveSettings()} disabled={action.busy}>{saved && !Object.keys(values).length ? <><Check size={16} />Salvo</> : 'Salvar taxas'}</button>
        </header>
        <div className="fin-fees">
          {(settings.data ?? []).filter((s) => s.method !== 'dinheiro').map((s) => (
            <div key={s.method} className="fin-fee">
              <strong>{formasDePagamento[s.method]}</strong>
              <label>Taxa
                <span className="fin-input-suffix"><input value={current(s.method, 'feePercent')} inputMode="decimal" onChange={(e) => { setSaved(false); setValues({ ...values, [s.method]: { feePercent: e.target.value, settlementDays: current(s.method, 'settlementDays') } }) }} />%</span>
              </label>
              <label>Cai em
                <span className="fin-input-suffix"><input value={current(s.method, 'settlementDays')} inputMode="numeric" onChange={(e) => { setSaved(false); setValues({ ...values, [s.method]: { feePercent: current(s.method, 'feePercent'), settlementDays: e.target.value } }) }} />dias</span>
              </label>
            </div>
          ))}
        </div>
      </section>
      <div className="fin-two">
        <section className="fin-card">
          <header className="fin-card-head"><h3>Categorias de despesa</h3></header>
          {section('expense')}
        </section>
        <section className="fin-card">
          <header className="fin-card-head"><h3>Categorias de receita</h3></header>
          {section('revenue')}
          <h4 className="fin-subhead">Nova categoria</h4>
          <div className="fin-new-chart">
            <input className="form-control" value={newChart.code} onChange={(e) => setNewChart({ ...newChart, code: e.target.value })} placeholder="Código, ex. 3.12" aria-label="Código" />
            <input className="form-control" value={newChart.name} onChange={(e) => setNewChart({ ...newChart, name: e.target.value })} placeholder="Nome da categoria" aria-label="Nome" />
            <select className="form-select" value={newChart.kind} onChange={(e) => setNewChart({ ...newChart, kind: e.target.value })} aria-label="Tipo"><option value="expense">Despesa</option><option value="revenue">Receita</option></select>
            <select className="form-select" value={newChart.dreGroup} onChange={(e) => setNewChart({ ...newChart, dreGroup: e.target.value })} aria-label="Linha do resultado">
              {Object.entries(gruposDoResultado).filter(([k]) => !['receita_bruta', 'cmv'].includes(k)).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
            <button type="button" className="stk-btn ghost" onClick={() => void addChart()} disabled={!newChart.code || !newChart.name}><Plus size={16} />Adicionar</button>
          </div>
        </section>
      </div>
      <p className="fin-note">Total de categorias: {chart.length}. As marcadas "do sistema" são usadas automaticamente pelas vendas, compras e taxas.</p>
    </>
  )
}
