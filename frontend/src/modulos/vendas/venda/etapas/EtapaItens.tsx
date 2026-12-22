import { Minus, Plus, ScanBarcode } from 'lucide-react'
import { formatarDinheiro } from '@/comum/utils/formato'
import { ValorEmDestaque } from '../componentes/ValorEmDestaque'
import type { Venda } from '../useVenda'

/** Etapa dos itens: o item atual em destaque, como no visor de um caixa. */
export const EtapaItens = ({ venda: { items, carrinho } }: { venda: Venda }) => {
  const item = items.find((l) => l.product.id === carrinho.selected?.product.id)
  if (!item) {
    return (
      <div className="pdv-idle">
        <ScanBarcode size={44} strokeWidth={1.1} />
        <h3>Bipe o primeiro produto</h3>
        <p>Ou digite o nome na busca, escolha com <kbd>↑</kbd> <kbd>↓</kbd> e lance com <kbd>Enter</kbd>.</p>
      </div>
    )
  }
  return (
    <div className="pdv-current">
      <p className="pdv-current-label">Item atual</p>
      <h3 className="pdv-current-name">{item.product.name}</h3>
      <p className="pdv-current-meta">
        {formatarDinheiro(item.price / 100)} a unidade
        {item.campaign && <span className="pdv-current-promo">{item.campaign.name} −{item.campaign.discountPercent}%</span>}
        {item.product.requiresPrescription && <span className="pdv-current-rx">Exige receita</span>}
      </p>
      <div className="pdv-current-row">
        <div className="pdv-stepper" aria-label="Quantidade">
          <button type="button" tabIndex={-1} onClick={() => carrinho.changeSelected(-1)} disabled={item.quantity <= 1} aria-label="Diminuir"><Minus size={18} /></button>
          <span>{item.quantity}</span>
          <button type="button" tabIndex={-1} onClick={() => carrinho.changeSelected(1)} disabled={item.quantity >= item.product.availableQuantity} aria-label="Aumentar"><Plus size={18} /></button>
        </div>
        <ValorEmDestaque cents={item.net} className="pdv-current-total" />
      </div>
      <p className="pdv-current-next">Terminou? Aperte <kbd>Enter</kbd> com a busca vazia para seguir.</p>
    </div>
  )
}
