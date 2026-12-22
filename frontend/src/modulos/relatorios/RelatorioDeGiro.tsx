import { Carregando, Cartao, Indicador, MensagemDeErro, Selo, Tabela } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarDinheiro, formatarNumero } from '@/comum/utils/formato'
import { relatoriosApi } from './api'
import type { Periodo } from './tipos'

export const RelatorioDeGiro = ({ range }: { range: Periodo }) => {
  const { data, loading, error } = useConsulta(() => relatoriosApi.giro(range), [range.start, range.end])
  if (loading && !data) return <Carregando />
  if (!data) return <MensagemDeErro message={error} />
  return (
    <>
      <div className="stat-grid">
        <Indicador label="Sem venda no período" value={`${formatarNumero(data.staleCount)} produto(s)`} hint={`${formatarDinheiro(data.staleValue)} parados a custo`} tone="red" />
      </div>
      <div className="callout info">Giro = custo vendido no período ÷ valor do estoque atual. Cobertura = quantos dias o estoque atual dura no ritmo de vendas do período.</div>
      <Cartao flush>
        <Tabela>
          <thead><tr><th>Produto</th><th className="num">Vendido</th><th className="num">Estoque</th><th className="num">Valor em estoque</th><th className="num">Giro</th><th className="num">Cobertura</th></tr></thead>
          <tbody>
            {data.items.map((i) => (
              <tr key={i.productId}>
                <td>{i.productName}<div className="muted">{i.categoryName}</div></td>
                <td className="num">{i.soldQuantity}</td><td className="num">{i.stockQuantity}</td><td className="num">{formatarDinheiro(i.stockValue)}</td>
                <td className="num">{i.turnover === null ? '—' : formatarNumero(i.turnover, 2)}</td>
                <td className="num">{i.coverageDays === null ? (i.stockQuantity > 0 ? <Selo tone="red">Parado</Selo> : '—') : `${i.coverageDays} dias`}</td>
              </tr>
            ))}
          </tbody>
        </Tabela>
      </Cartao>
      {data.totalItems > data.items.length && <p className="small text-secondary">Mostrando os {data.items.length} produtos com mais estoque parado, de {formatarNumero(data.totalItems)}.</p>}
    </>
  )
}
