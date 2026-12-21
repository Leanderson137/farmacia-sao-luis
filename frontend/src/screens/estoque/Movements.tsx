import { useState } from 'react'
import { Download, Search, X } from 'lucide-react'
import { Empty, ErrorMessage, Loading } from '@/components/ui'
import { useApi } from '@/hooks/useApi'
import { downloadCsv, movementsApi, type Row } from '@/services/adminApi'
import { addDays, lossReasonLabels, money, movementLabels, number, today } from '@/utils/format'

const periods = [
  { value: 0, label: 'Hoje' }, { value: 7, label: '7 dias' }, { value: 30, label: '30 dias' }, { value: 90, label: '90 dias' }, { value: -1, label: 'Outro período' }
] as const

const dayKey = (value: string): string => {
  const d = new Date(value)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
const dayTitle = (key: string): string => {
  const label = new Date(`${key}T12:00:00`).toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' })
  if (key === today()) return `Hoje, ${label.split(', ')[1] ?? label}`
  if (key === addDays(today(), -1)) return `Ontem, ${label.split(', ')[1] ?? label}`
  return label.charAt(0).toUpperCase() + label.slice(1)
}
const time = (value: string): string => new Date(value).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })

/** Histórico de entradas, saídas, ajustes e perdas, agrupado por dia. */
const Movements = () => {
  const [period, setPeriod] = useState<number>(30)
  const [customStart, setCustomStart] = useState(addDays(today(), -30))
  const [customEnd, setCustomEnd] = useState(today())
  const [type, setType] = useState('')
  const [search, setSearch] = useState('')
  const start = period === -1 ? customStart : addDays(today(), -period)
  const end = period === -1 ? customEnd : today()
  const { data, loading, error } = useApi(() => movementsApi.list({ start, end, type, limit: 2000 }), [start, end, type])

  const term = search.trim().toLowerCase()
  const rows = (data ?? []).filter((row) => !term || `${row.productName} ${row.lotNumber} ${row.barcode ?? ''}`.toLowerCase().includes(term))
  const totals = rows.reduce((acc, row) => ({
    in: acc.in + (row.quantityDelta > 0 ? row.quantityDelta : 0),
    out: acc.out + (row.quantityDelta < 0 ? -row.quantityDelta : 0),
    loss: acc.loss + (row.type === 'loss' ? row.totalCost : 0)
  }), { in: 0, out: 0, loss: 0 })

  const days: Array<{ key: string; rows: Row[] }> = []
  for (const row of rows) {
    const key = dayKey(row.movedAt)
    const last = days[days.length - 1]
    if (last?.key === key) last.rows.push(row)
    else days.push({ key, rows: [row] })
  }

  const exportCsv = () => downloadCsv(`movimentacoes_${start}_${end}.csv`, [
    { key: 'movedAt', label: 'Data' }, { key: 'type', label: 'Tipo' }, { key: 'productName', label: 'Produto' },
    { key: 'lotNumber', label: 'Lote' }, { key: 'quantityDelta', label: 'Quantidade' }, { key: 'balanceAfter', label: 'Saldo do lote' },
    { key: 'unitCost', label: 'Custo unitário' }, { key: 'reason', label: 'Motivo' }
  ], rows.map((row) => ({ ...row, type: movementLabels[row.type] })))

  return (
    <div className="stk">
      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Período">
          {periods.map((p) => (
            <button key={p.value} type="button" role="radio" aria-checked={period === p.value} className={period === p.value ? 'active' : ''} onClick={() => setPeriod(p.value)}>{p.label}</button>
          ))}
        </div>
        {period === -1 && (
          <div className="stk-dates">
            <input type="date" value={customStart} onChange={(e) => setCustomStart(e.target.value)} aria-label="De" />
            <span>até</span>
            <input type="date" value={customEnd} onChange={(e) => setCustomEnd(e.target.value)} aria-label="Até" />
          </div>
        )}
        <div className="stk-actions">
          <button type="button" className="stk-btn ghost" onClick={exportCsv} disabled={!rows.length}><Download size={16} />Exportar</button>
        </div>
      </div>

      <div className="stk-toolbar">
        <label className="stk-search">
          <Search size={17} strokeWidth={1.7} />
          <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Filtrar por produto, lote ou código" aria-label="Filtrar movimentações" />
          {search && <button type="button" onClick={() => setSearch('')} aria-label="Limpar"><X size={15} /></button>}
        </label>
        <select className="stk-select" value={type} onChange={(e) => setType(e.target.value)} aria-label="Tipo de movimentação">
          <option value="">Todos os tipos</option>
          {Object.entries(movementLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </div>

      <div className="stk-totals">
        <div><span>Entradas</span><strong className="in">+{number(totals.in)}</strong><small>unidades</small></div>
        <div><span>Saídas</span><strong className="out">−{number(totals.out)}</strong><small>unidades</small></div>
        <div><span>Perdas</span><strong>{money(totals.loss)}</strong><small>a custo</small></div>
        <div><span>Movimentações</span><strong>{number(rows.length)}</strong><small>{rows.length >= 2000 ? 'mostrando as 2.000 mais recentes' : 'no período'}</small></div>
      </div>

      <ErrorMessage message={error} />
      {loading && !data ? <Loading /> : rows.length === 0 ? <div className="stk-table"><Empty>Nenhuma movimentação no período.</Empty></div> : (
        <div className="stk-days">
          {days.map((day) => (
            <section key={day.key} className="stk-day">
              <h3>{dayTitle(day.key)}<span>{day.rows.length} {day.rows.length === 1 ? 'movimentação' : 'movimentações'}</span></h3>
              <div className="stk-table">
                {day.rows.map((row) => (
                  <div key={row.id} className="stk-move-row">
                    <span className="stk-move-time">{time(row.movedAt)}</span>
                    <span className={`stk-type t-${row.type}`}>{movementLabels[row.type]}</span>
                    <span className="stk-product">
                      <span className="stk-name" title={row.productName}>{row.productName}</span>
                      <span className="stk-sub"><span>
                        Lote {row.lotNumber}
                        {row.lossReason ? ` · ${lossReasonLabels[row.lossReason]}` : ''}
                        {row.reason ? ` · ${row.reason}` : ''}
                      </span></span>
                    </span>
                    <span className={`stk-delta ${row.quantityDelta < 0 ? 'out' : 'in'}`}>{row.quantityDelta > 0 ? '+' : '−'}{number(Math.abs(row.quantityDelta))}</span>
                    <span className="stk-balance">{row.balanceBefore} → <strong>{row.balanceAfter}</strong></span>
                    <span className="stk-money num">{money(row.totalCost)}</span>
                  </div>
                ))}
              </div>
            </section>
          ))}
        </div>
      )}
    </div>
  )
}

export default Movements
