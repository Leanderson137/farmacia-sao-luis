import { Download } from 'lucide-react'
import { Carregando, Cartao, Indicador, MensagemDeErro, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { baixarCsv } from '@/comum/utils/csv'
import { formatarDinheiro, formatarPorcentagem } from '@/comum/utils/formato'
import { relatoriosApi } from './api'
import type { CurvaAbcResponse, Periodo } from './tipos'

export const RelatorioCurvaAbc = ({ range }: { range: Periodo }) => {
  const { data, loading, error } = useConsulta(() => relatoriosApi.curvaAbc(range), [range.start, range.end])
  if (loading && !data) return <Carregando />
  if (!data) return <MensagemDeErro message={error} />
  const byClass = (cls: string) => data.items.filter((i) => i.class === cls)
  const sum = (rows: CurvaAbcResponse['items']) => rows.reduce((s, r) => s + r.revenue, 0)
  return (
    <>
      <div className="stat-grid">
        {['A', 'B', 'C'].map((cls) => <Indicador key={cls} label={`Classe ${cls}`} value={`${byClass(cls).length} produto(s)`} hint={formatarDinheiro(sum(byClass(cls)))} tone={cls === 'A' ? 'green' : cls === 'B' ? 'yellow' : 'gray'} />)}
      </div>
      <div className="callout info">Classe A: produtos que somam 80% do faturamento (nunca podem faltar). B: os próximos 15%. C: os 5% restantes.</div>
      <Cartao flush actions={<button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => baixarCsv('curva_abc.csv', [
        { key: 'class', label: 'Classe' }, { key: 'productName', label: 'Produto' }, { key: 'quantity', label: 'Qtd' }, { key: 'revenue', label: 'Faturamento' },
        { key: 'grossProfit', label: 'Lucro bruto' }, { key: 'marginPercent', label: 'Margem %' }, { key: 'cumulativePercent', label: 'Acumulado %' }
      ], data.items)}><Download size={14} /></button>} title="Produtos">
        {data.items.length === 0 ? <Vazio>Sem vendas no período.</Vazio> : (
          <Tabela>
            <thead><tr><th>Classe</th><th>Produto</th><th className="num">Qtd.</th><th className="num">Faturamento</th><th className="num">Participação</th><th className="num">Acumulado</th><th className="num">Lucro bruto</th><th className="num">Margem</th></tr></thead>
            <tbody>
              {data.items.map((i) => (
                <tr key={i.productId}>
                  <td><Selo tone={i.class === 'A' ? 'green' : i.class === 'B' ? 'yellow' : 'gray'}>{i.class}</Selo></td>
                  <td>{i.productName}<div className="muted">{i.categoryName}</div></td>
                  <td className="num">{i.quantity}</td><td className="num">{formatarDinheiro(i.revenue)}</td><td className="num">{formatarPorcentagem(i.sharePercent)}</td>
                  <td className="num">{formatarPorcentagem(i.cumulativePercent)}</td><td className="num">{formatarDinheiro(i.grossProfit)}</td><td className="num">{formatarPorcentagem(i.marginPercent)}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
    </>
  )
}
