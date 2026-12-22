import { memo } from 'react'
import { ChevronRight } from 'lucide-react'
import { formatarDinheiro, formatarNumero, formatarPorcentagem } from '@/comum/utils/formato'
import { nomeDoControle, type ProdutoResponse } from '@/modulos/produtos'
import { margemDeLucro } from './filtros'
import { NivelDoEstoque } from './NivelDoEstoque'
import { ValidadeMaisProxima } from './ValidadeMaisProxima'

/** Uma linha da lista: estoque diante do mínimo, próxima validade, preço, margem e valor parado. */
export const LinhaDoProduto = memo(({ row, onOpen }: { row: ProdutoResponse; onOpen: (id: string) => void }) => {
  const margin = margemDeLucro(row.salePrice, row.averageCost)
  const sub = [row.activeIngredient, row.barcode || row.sku].filter(Boolean).join(' · ')
  return (
    <button type="button" className={`stk-row${!row.active ? ' inactive' : ''}`} onClick={() => onOpen(row.id)}>
      <span className="stk-product">
        <span className="stk-name" title={row.name}>{row.name}</span>
        <span className="stk-sub">
          {row.controlList && <em className="stk-tag control">{nomeDoControle(row.controlList)}</em>}
          {!row.active && <em className="stk-tag">Inativo</em>}
          <span title={sub}>{sub}</span>
        </span>
      </span>
      <span className="stk-stock">
        <span className="stk-stock-line">
          <strong className={row.availableQuantity <= row.minimumStock && row.lotCount > 0 ? 'low' : ''}>{formatarNumero(row.availableQuantity)}</strong>
          <small>mín. {row.minimumStock}</small>
        </span>
        <NivelDoEstoque quantity={row.availableQuantity} minimum={row.minimumStock} />
        {row.expiredQuantity > 0 && <small className="stk-expired">{row.expiredQuantity} vencido{row.expiredQuantity > 1 ? 's' : ''}</small>}
      </span>
      <ValidadeMaisProxima value={row.nextExpiration} alertDays={row.alertDaysBeforeExpiry} />
      <span className="stk-money num">
        {formatarDinheiro(row.salePrice)}
        <small className={margin !== null && margin < 15 ? 'bad' : ''}>{margin === null ? 'sem custo' : `margem ${formatarPorcentagem(margin)}`}</small>
      </span>
      <span className="stk-money num">
        {formatarDinheiro(row.stockValue)}
        <small>{row.averageCost ? `custo ${formatarDinheiro(row.averageCost)}` : '—'}</small>
      </span>
      <ChevronRight className="stk-chevron" size={17} />
    </button>
  )
})
LinhaDoProduto.displayName = 'LinhaDoProduto'
