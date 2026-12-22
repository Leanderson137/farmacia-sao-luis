import { useState } from 'react'
import { Pause, Pencil, Play, Plus, Trash2 } from 'lucide-react'
import { Carregando, MensagemDeErro } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { diasAte, mesCurto } from '@/comum/utils/datas'
import { formatarData, formatarDinheiro } from '@/comum/utils/formato'
import { gastosFixosApi } from '../api'
import { ValorGrande } from '../componentes/ValorGrande'
import type { GastoFixoResponse, PlanoDeContasResponse } from '../tipos'
import { FormularioDeGastoFixo } from './FormularioDeGastoFixo'
import { modelosDeGasto } from './modelos'

export const AbaGastosFixos = ({ chart }: { chart: PlanoDeContasResponse[] }) => {
  const { data, loading, error, reload } = useConsulta(() => gastosFixosApi.listar())
  const [editing, setEditing] = useState<{ item: GastoFixoResponse | null; preset: typeof modelosDeGasto[number] | null } | null>(null)
  const action = useAcao()
  const items = data?.items ?? []
  const summary = data?.summary

  const toggle = async (item: GastoFixoResponse) => {
    if (item.active && !window.confirm(`Pausar "${item.description}"? As contas futuras que ainda não foram pagas serão canceladas.`)) return
    const result = await action.run(() => gastosFixosApi.ativar(item.id, !item.active))
    if (result) void reload()
  }
  const remove = async (item: GastoFixoResponse) => {
    if (!window.confirm(`Excluir o gasto fixo "${item.description}"? As contas já pagas continuam no histórico; as futuras em aberto são apagadas.`)) return
    const result = await action.run(() => gastosFixosApi.excluir(item.id))
    if (result) void reload()
  }

  const statusOf = (item: GastoFixoResponse): { label: string; tone: string } => {
    if (!item.active) return { label: 'Pausado', tone: 'muted' }
    if (!item.currentStatus || !item.currentDueDate) return { label: `Começa em ${mesCurto(item.startsOn)}/${item.startsOn.slice(0, 4)}`, tone: 'muted' }
    if (item.currentStatus === 'paid') return { label: 'Pago neste mês', tone: 'ok' }
    if (item.currentStatus === 'cancelled') return { label: 'Cancelado neste mês', tone: 'muted' }
    const days = diasAte(item.currentDueDate)
    if (days < 0) return { label: `Venceu dia ${item.currentDueDate.slice(8, 10)}`, tone: 'late' }
    if (days === 0) return { label: 'Vence hoje', tone: 'today' }
    return { label: `Vence dia ${item.currentDueDate.slice(8, 10)}`, tone: '' }
  }

  return (
    <>
      <section className="fin-summary fin-summary-3">
        <div>
          <span className="fin-label">Gastos fixos por mês</span>
          <ValorGrande value={summary?.monthlyTotal ?? 0} tone="out" />
          <small>{summary?.activeCount ?? 0} {summary?.activeCount === 1 ? 'gasto ativo' : 'gastos ativos'}</small>
        </div>
        <div>
          <span className="fin-label">Pagos neste mês</span>
          <span className="fin-big">{summary?.paidThisMonth ?? 0}<span className="fin-big-dec"> de {summary?.activeCount ?? 0}</span></span>
          <small>conforme as contas a pagar</small>
        </div>
        <div>
          <span className="fin-label">Falta pagar neste mês</span>
          <ValorGrande value={summary?.openThisMonth ?? 0} />
          <small>dos gastos fixos</small>
        </div>
      </section>

      <div className="stk-toolbar">
        <p className="stk-lead">Cada gasto fixo vira sozinho uma conta em "A pagar" todo mês, com o mês seguinte já previsto no fluxo de caixa.</p>
        <div className="stk-actions">
          <button type="button" className="stk-btn primary" onClick={() => setEditing({ item: null, preset: null })}><Plus size={16} />Novo gasto fixo</button>
        </div>
      </div>
      <MensagemDeErro message={error || action.error} />

      {loading && !data ? <Carregando /> : (
        <>
          {items.length > 0 && (
            <div className="stk-table">
              {items.map((item) => {
                const status = statusOf(item)
                return (
                  <div key={item.id} className={`fin-row fin-fixed${item.active ? '' : ' paused'}`}>
                    <span className="fin-due fin-day"><small>todo dia</small><strong>{item.dueDay}</strong></span>
                    <span className="fin-row-main">
                      <strong title={item.description}>{item.description}{item.variableAmount && <em className="fin-tag">valor varia</em>}</strong>
                      <small>{[item.chartAccountName, item.supplierName, item.endsOn && `até ${formatarData(item.endsOn).slice(3)}`].filter(Boolean).join(' · ')}</small>
                    </span>
                    <span className="fin-row-amount">
                      {formatarDinheiro(item.amount)}<small>{item.variableAmount ? 'média por mês' : 'por mês'}</small>
                    </span>
                    <span className="fin-row-actions">
                      <span className={`fin-status ${status.tone}`}>{status.label}</span>
                      <button type="button" className="fin-icon" onClick={() => setEditing({ item, preset: null })} title="Editar" aria-label={`Editar ${item.description}`}><Pencil size={15} /></button>
                      <button type="button" className="fin-icon" onClick={() => void toggle(item)} title={item.active ? 'Pausar' : 'Retomar'} aria-label={`${item.active ? 'Pausar' : 'Retomar'} ${item.description}`}>{item.active ? <Pause size={15} /> : <Play size={15} />}</button>
                      <button type="button" className="fin-icon danger" onClick={() => void remove(item)} title="Excluir" aria-label={`Excluir ${item.description}`}><Trash2 size={15} /></button>
                    </span>
                  </div>
                )
              })}
            </div>
          )}
          <section className={`fin-card fin-templates${items.length ? ' compact' : ''}`}>
            <header className="fin-card-head">
              <div>
                <h3>{items.length ? 'Adicionar outro' : 'Cadastre os gastos que se repetem todo mês'}</h3>
                <p>Escolha um modelo para começar; você só completa o valor e o dia do vencimento.</p>
              </div>
            </header>
            <div className="fin-template-list">
              {modelosDeGasto.map((t) => (
                <button key={t.label} type="button" className="stk-situation" onClick={() => setEditing({ item: null, preset: t })}><Plus size={14} />{t.label}</button>
              ))}
            </div>
          </section>
        </>
      )}
      {editing && <FormularioDeGastoFixo item={editing.item} preset={editing.preset} chart={chart} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); void reload() }} />}
    </>
  )
}
