import { useState } from 'react'
import { CheckCheck, ChevronRight } from 'lucide-react'
import { Carregando, MensagemDeErro, Vazio } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { prazoDeValidade } from '@/comum/utils/datas'
import { formatarData, formatarDinheiro, formatarDinheiroCurto, formatarNumero } from '@/comum/utils/formato'
import { relatoriosApi } from '@/modulos/relatorios'
import { alertasApi } from '../api'
import { JanelaDoLote, type LoteParaAlterar } from '../lotes/JanelaDoLote'
import { PainelDoProduto } from '../produtos/PainelDoProduto'
import './AbaValidade.css'

/** Faixas de validade, da mais urgente para a mais tranquila. */
const faixasDeValidade = [
  { value: 'expired', label: 'Vencidos', test: (d: number) => d < 0, tone: 'b-expired' },
  { value: 'week', label: 'Em até 7 dias', test: (d: number) => d >= 0 && d <= 7, tone: 'b-week' },
  { value: 'half', label: 'De 8 a 15 dias', test: (d: number) => d >= 8 && d <= 15, tone: 'b-half' },
  { value: 'month', label: 'De 16 a 30 dias', test: (d: number) => d >= 16 && d <= 30, tone: 'b-month' },
  { value: 'later', label: 'Depois de 30 dias', test: (d: number) => d > 30, tone: 'b-later' }
] as const

type FaixaDeValidade = typeof faixasDeValidade[number]['value'] | 'all'

export const AbaValidade = () => {
  const [days, setDays] = useState(60)
  const [bucket, setBucket] = useState<FaixaDeValidade>('all')
  const lots = useConsulta(() => relatoriosApi.aVencer(days), [days])
  const alerts = useConsulta(() => alertasApi.listar({ seen: 'false' }))
  const { error, run } = useAcao()
  const [discarding, setDiscarding] = useState<LoteParaAlterar | null>(null)
  const [detailId, setDetailId] = useState<string | null>(null)

  const all = lots.data ?? []
  const groups = faixasDeValidade.filter((b) => b.value !== 'later' || days > 30).map((b) => {
    const rows = all.filter((lot) => b.test(lot.daysToExpire))
    return { ...b, rows, cost: rows.reduce((sum, row) => sum + row.costValue, 0) }
  })
  const totalCost = groups.reduce((sum, g) => sum + g.cost, 0)
  const visible = bucket === 'all' ? all : groups.find((g) => g.value === bucket)?.rows ?? []
  const reload = () => { void lots.reload(); void alerts.reload() }

  return (
    <div className="stk">
      <div className="stk-toolbar">
        <p className="stk-lead">Lotes vencidos e a vencer, com o dinheiro parado em cada faixa. Clique numa faixa para ver só ela.</p>
        <div className="stk-actions">
          <div className="stk-segment" role="radiogroup" aria-label="Período">
            {[30, 60, 90, 180].map((value) => (
              <button key={value} type="button" role="radio" aria-checked={days === value} className={days === value ? 'active' : ''}
                onClick={() => { setDays(value); if (value <= 30 && bucket === 'later') setBucket('all') }}>{value} dias</button>
            ))}
          </div>
          {(alerts.data?.length ?? 0) > 0 && (
            <button type="button" className="stk-btn ghost" onClick={() => void run(async () => { await alertasApi.marcarTodos(); await alerts.reload() })}>
              <CheckCheck size={16} />Marcar {formatarNumero(alerts.data?.length ?? 0)} alertas como vistos
            </button>
          )}
        </div>
      </div>
      <MensagemDeErro message={error || lots.error || alerts.error} />

      {!lots.data ? lots.loading && <Carregando /> : (
        <>
          <div className="stk-risk">
            <div className="stk-risk-bar" aria-hidden>
              {groups.filter((g) => g.cost > 0).map((g) => (
                <span key={g.value} className={g.tone} style={{ flexGrow: Math.max(g.cost / (totalCost || 1), 0.015) }} title={`${g.label}: ${formatarDinheiro(g.cost)}`} />
              ))}
            </div>
            <div className="stk-buckets">
              {groups.map((g) => (
                <button key={g.value} type="button" className={`stk-bucket ${g.tone}${bucket === g.value ? ' active' : ''}`}
                  onClick={() => setBucket(bucket === g.value ? 'all' : g.value)} aria-pressed={bucket === g.value}>
                  <span className="stk-bucket-label"><span className="stk-swatch" />{g.label}</span>
                  <strong>{formatarDinheiroCurto(g.cost)}</strong>
                  <small>{formatarNumero(g.rows.length)} {g.rows.length === 1 ? 'lote' : 'lotes'} a custo</small>
                </button>
              ))}
            </div>
          </div>

          <div className="stk-summary">
            <p>
              {bucket === 'all' ? <>Todos os lotes até {days} dias</> : faixasDeValidade.find((b) => b.value === bucket)?.label}
              <span className="stk-sep" /> <strong>{formatarNumero(visible.length)}</strong> {visible.length === 1 ? 'lote' : 'lotes'}
              <span className="stk-sep" /> <strong>{formatarDinheiro(visible.reduce((sum, row) => sum + row.costValue, 0))}</strong> a custo
            </p>
            {bucket !== 'all' && <button type="button" className="stk-link" onClick={() => setBucket('all')}>Ver todas as faixas</button>}
          </div>

          <div className="stk-table">
            <div className="stk-head stk-exp-grid" aria-hidden>
              <span>Produto e lote</span><span>Validade</span><span className="num">Saldo</span><span className="num">A custo</span><span className="num">A preço de venda</span><span />
            </div>
            {visible.length === 0 ? <Vazio>Nenhum lote nesta faixa.</Vazio> : visible.map((lot) => {
              const tone = lot.daysToExpire < 0 ? 'red' : lot.daysToExpire <= 15 ? 'red' : lot.daysToExpire <= 30 ? 'amber' : ''
              return (
                <div key={lot.lotId} className="stk-row stk-exp-grid" role="button" tabIndex={0}
                  onClick={() => setDetailId(lot.productId)} onKeyDown={(e) => { if (e.key === 'Enter') setDetailId(lot.productId) }}>
                  <span className="stk-product">
                    <span className="stk-name" title={lot.productName}>{lot.productName}</span>
                    <span className="stk-sub"><span>Lote {lot.lotNumber}</span></span>
                  </span>
                  <span className={`stk-expiry ${tone}`}><span>{formatarData(lot.expirationDate)}</span><small>{prazoDeValidade(lot.daysToExpire)}</small></span>
                  <span className="stk-qty num">{formatarNumero(lot.quantity)} <small>un.</small></span>
                  <span className="stk-money num">{formatarDinheiro(lot.costValue)}</span>
                  <span className="stk-money num">{formatarDinheiro(lot.saleValue)}</span>
                  <span className="stk-row-action">
                    <button type="button" className={`stk-btn small ${lot.daysToExpire < 0 ? 'danger' : 'ghost'}`} onClick={(e) => {
                      e.stopPropagation()
                      setDiscarding({ id: lot.lotId, lotNumber: lot.lotNumber, expirationDate: lot.expirationDate, quantity: lot.quantity, unitCost: lot.costValue / lot.quantity })
                    }}>Descartar</button>
                    <ChevronRight className="stk-chevron" size={17} />
                  </span>
                </div>
              )
            })}
          </div>
        </>
      )}
      {discarding && <JanelaDoLote lot={discarding} action="discard" onClose={() => setDiscarding(null)} onSaved={() => { setDiscarding(null); reload() }} />}
      {detailId && <PainelDoProduto id={detailId} onClose={() => setDetailId(null)} onChanged={reload} />}
    </div>
  )
}
