import { Download } from 'lucide-react'
import { Carregando, Cartao, Indicador, MensagemDeErro, Tabela } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { baixarCsv } from '@/comum/utils/csv'
import { formatarData, formatarDinheiro, formatarPorcentagem } from '@/comum/utils/formato'
import { formasDePagamento } from '@/comum/utils/rotulos'
import { relatoriosApi } from './api'
import type { Periodo } from './tipos'

export const RelatorioDeVendas = ({ range }: { range: Periodo }) => {
  const { data, loading, error } = useConsulta(() => relatoriosApi.vendasPorDia(range), [range.start, range.end])
  if (loading && !data) return <Carregando />
  if (!data) return <MensagemDeErro message={error} />
  const totals = data.days.reduce((acc, d) => ({ total: acc.total + d.total, cost: acc.cost + d.cost, count: acc.count + d.count, discounts: acc.discounts + d.discounts }), { total: 0, cost: 0, count: 0, discounts: 0 })
  const max = Math.max(1, ...data.days.map((d) => d.total))
  return (
    <>
      <div className="stat-grid">
        <Indicador label="Faturamento" value={formatarDinheiro(totals.total)} hint={`${totals.count} venda(s)`} />
        <Indicador label="Lucro bruto" value={formatarDinheiro(totals.total - totals.cost)} hint={`Margem ${formatarPorcentagem(totals.total ? ((totals.total - totals.cost) / totals.total) * 100 : 0)}`} tone="green" />
        <Indicador label="Ticket médio" value={formatarDinheiro(totals.count ? totals.total / totals.count : 0)} />
        <Indicador label="Descontos concedidos" value={formatarDinheiro(totals.discounts)} tone="yellow" />
      </div>
      <div className="row g-3">
        <div className="col-lg-8">
          <Cartao title="Faturamento por dia">
            <div className="bar-chart">
              {data.days.map((d) => (
                <div className="bar-col" key={d.day} title={`${formatarData(d.day)}: ${formatarDinheiro(d.total)}`}>
                  <div className="bar" style={{ height: `${Math.max(2, (d.total / max) * 100)}%` }} />
                  {data.days.length <= 31 && <span className="bar-label">{d.day.slice(8, 10)}</span>}
                </div>
              ))}
            </div>
          </Cartao>
        </div>
        <div className="col-lg-4">
          <Cartao title="Por forma de pagamento" flush>
            <Tabela>
              <tbody>
                {data.byMethod.map((m) => <tr key={m.method}><td>{formasDePagamento[m.method]}</td><td className="num">{m.count}</td><td className="num">{formatarDinheiro(m.amount)}</td></tr>)}
              </tbody>
            </Tabela>
          </Cartao>
        </div>
      </div>
      <Cartao title="Detalhe diário" flush actions={<button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => baixarCsv('vendas_por_dia.csv', [
        { key: 'day', label: 'Dia' }, { key: 'count', label: 'Vendas' }, { key: 'total', label: 'Faturamento' }, { key: 'cost', label: 'Custo' }, { key: 'grossProfit', label: 'Lucro bruto' }
      ], data.days)}><Download size={14} /></button>}>
        <Tabela>
          <thead><tr><th>Dia</th><th className="num">Vendas</th><th className="num">Faturamento</th><th className="num">Custo</th><th className="num">Lucro bruto</th><th className="num">Margem</th></tr></thead>
          <tbody>
            {data.days.filter((d) => d.count > 0).map((d) => (
              <tr key={d.day}><td>{formatarData(d.day)}</td><td className="num">{d.count}</td><td className="num">{formatarDinheiro(d.total)}</td><td className="num">{formatarDinheiro(d.cost)}</td><td className="num">{formatarDinheiro(d.grossProfit)}</td><td className="num">{formatarPorcentagem(d.total ? (d.grossProfit / d.total) * 100 : 0)}</td></tr>
            ))}
          </tbody>
        </Tabela>
      </Cartao>
    </>
  )
}
