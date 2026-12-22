import type { KeyboardEvent } from 'react'
import { ScanBarcode, X } from 'lucide-react'
import { emCentavos } from '@/comum/utils/centavos'
import { formatarDinheiro } from '@/comum/utils/formato'
import { campanhaDoProduto, precoNaCampanha } from '../calculos'
import type { Venda } from '../useVenda'

/** Coluna da esquerda: a busca (que também recebe o leitor de código de barras) e os produtos encontrados. */
export const BuscaDeProdutos = ({ venda }: { venda: Venda }) => {
  const { busca, carrinho, campaigns } = venda
  const { search, setSearch, results, highlight, quantity } = busca

  const onKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault()
      busca.move(event.key === 'ArrowDown' ? 1 : -1)
      return
    }
    // Com a busca vazia, + e − mudam a quantidade do item escolhido e Delete o remove.
    if (!search && (event.key === '+' || event.key === '-' || event.key === 'Delete')) {
      event.preventDefault()
      carrinho.changeSelected(event.key === '+' ? 1 : event.key === '-' ? -1 : 'remove')
      return
    }
    if (event.key === 'Escape') {
      if (search) { event.preventDefault(); event.stopPropagation(); setSearch('') }
      return
    }
    if (event.key !== 'Enter') return
    event.preventDefault()
    void venda.confirmSearch()
  }

  return (
    <section className="pdv-catalog" aria-label="Produtos">
      <div className="pdv-search">
        <ScanBarcode size={17} strokeWidth={1.6} />
        <input ref={busca.inputRef} value={search} onChange={(event) => setSearch(event.target.value)} onKeyDown={onKeyDown}
          placeholder="Bipe ou digite o nome" aria-label="Buscar produto" />
        {search ? <button type="button" className="ui-icon-button" onClick={() => setSearch('')} aria-label="Limpar busca"><X size={15} /></button> : <kbd>F4</kbd>}
      </div>

      <ul className="pdv-results" ref={busca.listRef}>
        {results.map((product, index) => {
          const campaign = campanhaDoProduto(product, campaigns)
          const out = product.availableQuantity - carrinho.quantityOf(product.id) <= 0
          return (
            <li key={product.id} className={index === highlight ? 'active' : undefined}>
              <button type="button" tabIndex={-1} onClick={() => venda.add(product, quantity)} disabled={out}>
                <span className="pdv-result-name">
                  <span className="pdv-result-title" title={product.name}>{product.name}</span>
                  <small>
                    <span className={product.availableQuantity <= product.minimumStock ? 'low' : ''}>{product.availableQuantity === 0 ? 'Sem estoque' : `${product.availableQuantity} un.`}</span>
                    {product.controlList && <em className="pdv-tag">Receita retida</em>}
                    {!product.controlList && product.requiresPrescription && <em className="pdv-tag">Sob prescrição</em>}
                  </small>
                </span>
                <span className="pdv-result-price">
                  {campaign && <s>{formatarDinheiro(product.salePrice)}</s>}
                  {formatarDinheiro(precoNaCampanha(emCentavos(product.salePrice), campaign) / 100)}
                </span>
              </button>
            </li>
          )
        })}
        {results.length === 0 && <li className="pdv-empty">Nenhum produto encontrado para “{search}”.</li>}
      </ul>
    </section>
  )
}
