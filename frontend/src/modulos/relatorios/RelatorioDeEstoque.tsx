import { Carregando, Cartao, Indicador, MensagemDeErro, Tabela } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarDinheiro, formatarNumero } from '@/comum/utils/formato'
import { relatoriosApi } from './api'

export const RelatorioDeEstoque = () => {
  const { data, loading, error } = useConsulta(() => relatoriosApi.valorDoEstoque())
  if (loading && !data) return <Carregando />
  if (!data) return <MensagemDeErro message={error} />
  return (
    <>
      <div className="stat-grid">
        <Indicador label="Estoque a custo" value={formatarDinheiro(data.total.costValue)} hint={`${formatarNumero(data.total.units)} unidades`} />
        <Indicador label="Estoque a preço de venda" value={formatarDinheiro(data.total.saleValue)} tone="green" />
        <Indicador label="Margem potencial" value={formatarDinheiro(data.total.saleValue - data.total.costValue)} tone="purple" />
        <Indicador label="Vencido (a custo)" value={formatarDinheiro(data.total.expiredValue)} tone="red" />
      </div>
      <Cartao flush>
        <Tabela>
          <thead><tr><th>Categoria</th><th className="num">Produtos</th><th className="num">Unidades</th><th className="num">Custo</th><th className="num">Preço de venda</th><th className="num">Vencido</th></tr></thead>
          <tbody>
            {data.categories.map((c) => (
              <tr key={c.categoryName}><td>{c.categoryName}</td><td className="num">{c.products}</td><td className="num">{formatarNumero(c.units)}</td><td className="num">{formatarDinheiro(c.costValue)}</td><td className="num">{formatarDinheiro(c.saleValue)}</td><td className="num">{formatarDinheiro(c.expiredValue)}</td></tr>
            ))}
          </tbody>
        </Tabela>
      </Cartao>
    </>
  )
}
