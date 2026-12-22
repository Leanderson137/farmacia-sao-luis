import { useState } from 'react'
import { Download } from 'lucide-react'
import { Carregando, MensagemDeErro } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { baixarCsv } from '@/comum/utils/csv'
import { hoje } from '@/comum/utils/datas'
import { formatarData, formatarDinheiro, formatarNumero } from '@/comum/utils/formato'
import { dreApi } from '../api'
import { ValorGrande } from '../componentes/ValorGrande'

const mesInteiro = (offset: number): { start: string; end: string } => {
  const now = new Date()
  const first = new Date(now.getFullYear(), now.getMonth() + offset, 1)
  const last = offset === 0 ? new Date(`${hoje()}T12:00:00`) : new Date(now.getFullYear(), now.getMonth() + offset + 1, 0)
  const iso = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return { start: iso(first), end: iso(last) }
}

export const AbaDre = () => {
  const presets: Array<{ key: string; label: string; range: () => { start: string; end: string } }> = [
    { key: 'month', label: 'Este mês', range: () => mesInteiro(0) },
    { key: 'last', label: 'Mês passado', range: () => mesInteiro(-1) },
    { key: 'quarter', label: 'Últimos 3 meses', range: () => ({ start: mesInteiro(-2).start, end: hoje() }) },
    { key: 'year', label: 'Este ano', range: () => ({ start: `${hoje().slice(0, 4)}-01-01`, end: hoje() }) }
  ]
  const [preset, setPreset] = useState('month')
  const range = presets.find((p) => p.key === preset)!.range()
  const { data, loading, error } = useConsulta(() => dreApi.buscar(range), [range.start, range.end])
  const result = data?.lines?.find((l) => l.key === 'resultado')?.value ?? 0
  return (
    <>
      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Período">
          {presets.map((p) => <button key={p.key} type="button" role="radio" aria-checked={preset === p.key} className={preset === p.key ? 'active' : ''} onClick={() => setPreset(p.key)}>{p.label}</button>)}
        </div>
        {data && (
          <div className="stk-actions">
            <button type="button" className="stk-btn ghost" onClick={() => baixarCsv(`resultado_${range.start}_${range.end}.csv`, [{ key: 'label', label: 'Linha' }, { key: 'value', label: 'Valor' }], data.lines)}><Download size={16} />Exportar</button>
          </div>
        )}
      </div>
      <MensagemDeErro message={error} />
      {loading && !data ? <Carregando /> : data && (
        <div className="fin-dre-layout">
          <section className="fin-card fin-dre">
            <header className="fin-card-head">
              <div>
                <h3>Quanto a farmácia ganhou</h3>
                <p>{formatarData(data.start)} a {formatarData(data.end)} · {formatarNumero(data.salesCount)} {data.salesCount === 1 ? 'venda' : 'vendas'}</p>
              </div>
            </header>
            <ul>
              {data.lines.filter((line) => line.total || line.value !== 0 || line.level === 0).map((line) => (
                <li key={line.key} className={`${line.total ? 'total' : ''} ${line.key === 'resultado' ? 'result' : ''} level-${line.level}`}>
                  <span>{line.label.replace(/^[(=+\-)\s]+/, '').replace(/^\(-\)\s*/, '')}</span>
                  {line.key === 'resultado'
                    ? <ValorGrande value={line.value} tone="auto" />
                    : <span className={line.value < 0 ? 'fin-out' : ''}>{line.value < 0 ? '−' : ''}{formatarDinheiro(Math.abs(line.value))}</span>}
                </li>
              ))}
            </ul>
          </section>
          <aside className="fin-dre-side">
            <div className={`fin-verdict ${result >= 0 ? 'good' : 'bad'}`}>
              <strong>{result >= 0 ? 'Lucro no período' : 'Prejuízo no período'}</strong>
              <span>{result >= 0 ? 'As vendas cobriram o custo dos remédios e as despesas.' : 'As despesas passaram do que as vendas deixaram de lucro.'}</span>
            </div>
            <dl className="stk-facts fin-facts">
              <div><dt>Margem bruta</dt><dd><strong>{formatarNumero(data.indicators.grossMarginPercent, 1)}%</strong></dd><small>o que sobra da venda depois do custo do remédio</small></div>
              <div><dt>Margem líquida</dt><dd><strong>{formatarNumero(data.indicators.netMarginPercent, 1)}%</strong></dd><small>o que sobra depois de todas as despesas</small></div>
              <div><dt>Ticket médio</dt><dd><strong>{formatarDinheiro(data.indicators.averageTicket)}</strong></dd><small>valor médio por venda</small></div>
            </dl>
            <p className="fin-note">Vendas entram pela data da venda e despesas pelo mês de referência. O custo dos remédios usa o custo real de cada lote vendido. Impostos entram quando lançados como despesa na categoria "Impostos sobre vendas".</p>
          </aside>
        </div>
      )}
    </>
  )
}
