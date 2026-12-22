import { useState } from 'react'
import { Download, Search, X } from 'lucide-react'
import { Carregando, MensagemDeErro, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { baixarCsv } from '@/comum/utils/csv'
import { hoje, somarDias } from '@/comum/utils/datas'
import { formatarDinheiro, formatarNumero } from '@/comum/utils/formato'
import { motivosDePerda, tiposDeMovimentacao } from '@/comum/utils/rotulos'
import { movimentacoesApi } from '../api'
import type { MovimentacaoResponse } from '../tipos'
import './AbaMovimentacoes.css'

const periodos = [
  { value: 0, label: 'Hoje' }, { value: 7, label: '7 dias' }, { value: 30, label: '30 dias' }, { value: 90, label: '90 dias' }, { value: -1, label: 'Outro período' }
] as const

const chaveDoDia = (value: string): string => {
  const d = new Date(value)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const tituloDoDia = (key: string): string => {
  const label = new Date(`${key}T12:00:00`).toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' })
  if (key === hoje()) return `Hoje, ${label.split(', ')[1] ?? label}`
  if (key === somarDias(hoje(), -1)) return `Ontem, ${label.split(', ')[1] ?? label}`
  return label.charAt(0).toUpperCase() + label.slice(1)
}

const hora = (value: string): string => new Date(value).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })

/** Histórico de entradas, saídas, ajustes e perdas, agrupado por dia. */
export const AbaMovimentacoes = () => {
  const [period, setPeriod] = useState<number>(30)
  const [customStart, setCustomStart] = useState(somarDias(hoje(), -30))
  const [customEnd, setCustomEnd] = useState(hoje())
  const [type, setType] = useState('')
  const [search, setSearch] = useState('')
  const start = period === -1 ? customStart : somarDias(hoje(), -period)
  const end = period === -1 ? customEnd : hoje()
  const { data, loading, error } = useConsulta(() => movimentacoesApi.listar({ start, end, type, limit: 2000 }), [start, end, type])

  const term = search.trim().toLowerCase()
  const rows = (data ?? []).filter((row) => !term || `${row.productName} ${row.lotNumber} ${row.barcode ?? ''}`.toLowerCase().includes(term))
  const totals = rows.reduce((acc, row) => ({
    in: acc.in + (row.quantityDelta > 0 ? row.quantityDelta : 0),
    out: acc.out + (row.quantityDelta < 0 ? -row.quantityDelta : 0),
    loss: acc.loss + (row.type === 'loss' ? row.totalCost : 0)
  }), { in: 0, out: 0, loss: 0 })

  const days: Array<{ key: string; rows: MovimentacaoResponse[] }> = []
  for (const row of rows) {
    const key = chaveDoDia(row.movedAt)
    const last = days[days.length - 1]
    if (last?.key === key) last.rows.push(row)
    else days.push({ key, rows: [row] })
  }

  const exportCsv = () => baixarCsv(`movimentacoes_${start}_${end}.csv`, [
    { key: 'movedAt', label: 'Data' }, { key: 'type', label: 'Tipo' }, { key: 'productName', label: 'Produto' },
    { key: 'lotNumber', label: 'Lote' }, { key: 'quantityDelta', label: 'Quantidade' }, { key: 'balanceAfter', label: 'Saldo do lote' },
    { key: 'unitCost', label: 'Custo unitário' }, { key: 'reason', label: 'Motivo' }
  ], rows.map((row) => ({ ...row, type: tiposDeMovimentacao[row.type] })))

  return (
    <div className="stk">
      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Período">
          {periodos.map((p) => (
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
          {Object.entries(tiposDeMovimentacao).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </div>

      <div className="stk-totals">
        <div><span>Entradas</span><strong className="in">+{formatarNumero(totals.in)}</strong><small>unidades</small></div>
        <div><span>Saídas</span><strong className="out">−{formatarNumero(totals.out)}</strong><small>unidades</small></div>
        <div><span>Perdas</span><strong>{formatarDinheiro(totals.loss)}</strong><small>a custo</small></div>
        <div><span>Movimentações</span><strong>{formatarNumero(rows.length)}</strong><small>{rows.length >= 2000 ? 'mostrando as 2.000 mais recentes' : 'no período'}</small></div>
      </div>

      <MensagemDeErro message={error} />
      {loading && !data ? <Carregando /> : rows.length === 0 ? <div className="stk-table"><Vazio>Nenhuma movimentação no período.</Vazio></div> : (
        <div className="stk-days">
          {days.map((day) => (
            <section key={day.key} className="stk-day">
              <h3>{tituloDoDia(day.key)}<span>{day.rows.length} {day.rows.length === 1 ? 'movimentação' : 'movimentações'}</span></h3>
              <div className="stk-table">
                {day.rows.map((row) => (
                  <div key={row.id} className="stk-move-row">
                    <span className="stk-move-time">{hora(row.movedAt)}</span>
                    <span className={`stk-type t-${row.type}`}>{tiposDeMovimentacao[row.type]}</span>
                    <span className="stk-product">
                      <span className="stk-name" title={row.productName}>{row.productName}</span>
                      <span className="stk-sub"><span>
                        Lote {row.lotNumber}
                        {row.lossReason ? ` · ${motivosDePerda[row.lossReason]}` : ''}
                        {row.reason ? ` · ${row.reason}` : ''}
                      </span></span>
                    </span>
                    <span className={`stk-delta ${row.quantityDelta < 0 ? 'out' : 'in'}`}>{row.quantityDelta > 0 ? '+' : '−'}{formatarNumero(Math.abs(row.quantityDelta))}</span>
                    <span className="stk-balance">{row.balanceBefore} → <strong>{row.balanceAfter}</strong></span>
                    <span className="stk-money num">{formatarDinheiro(row.totalCost)}</span>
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
