import { formatarDinheiro, formatarNumero, formatarPorcentagem } from '@/comum/utils/formato'
import type { ProdutoDetalheResponse } from '@/modulos/produtos'
import { margemDeLucro } from './filtros'
import { NivelDoEstoque } from './NivelDoEstoque'

/** Os quatro números do produto: estoque, preço, custo e valor parado. */
export const NumerosDoProduto = ({ product: p }: { product: ProdutoDetalheResponse }) => {
  const margin = margemDeLucro(p.salePrice, p.averageCost)
  return (
    <dl className="stk-facts">
      <div>
        <dt>Estoque válido</dt>
        <dd><strong className={p.availableQuantity <= p.minimumStock ? 'low' : ''}>{formatarNumero(p.availableQuantity)}</strong> un.</dd>
        <NivelDoEstoque quantity={p.availableQuantity} minimum={p.minimumStock} />
        <small>mínimo {p.minimumStock}{p.expiredQuantity > 0 ? ` · ${p.expiredQuantity} vencido(s)` : ''}</small>
      </div>
      <div>
        <dt>Preço de venda</dt>
        <dd><strong>{formatarDinheiro(p.salePrice)}</strong></dd>
        <small className={margin !== null && margin < 15 ? 'bad' : ''}>{margin === null ? 'sem custo' : `margem ${formatarPorcentagem(margin)}`}{p.pmc ? ` · PMC ${formatarDinheiro(p.pmc)}` : ''}</small>
      </div>
      <div>
        <dt>Custo médio</dt>
        <dd><strong>{formatarDinheiro(p.averageCost)}</strong></dd>
        <small>último {formatarDinheiro(p.lastCost)}</small>
      </div>
      <div>
        <dt>Valor em estoque</dt>
        <dd><strong>{formatarDinheiro(p.stockValue)}</strong></dd>
        <small>{p.lotCount} lote{p.lotCount === 1 ? '' : 's'} com saldo</small>
      </div>
    </dl>
  )
}
