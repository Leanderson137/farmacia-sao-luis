import type { KeyboardEvent } from 'react'
import { ArrowLeft, Minus, Plus, Trash2 } from 'lucide-react'
import { formatarCpf, normalizarCpf } from '@/comum/utils/cpf'
import { formatarDinheiro } from '@/comum/utils/formato'
import { nomeDaForma } from '../formas'
import type { Venda } from '../useVenda'
import { ValorEmDestaque } from './ValorEmDestaque'

/** Coluna da direita: itens, descontos, total e o botão que segue a venda. */
export const Cupom = ({ venda }: { venda: Venda }) => {
  const { cliente: { customer }, carrinho: { lines }, error } = venda
  const units = lines.reduce((sum, line) => sum + line.quantity, 0)
  return (
    <aside className="pdv-receipt" aria-label="Cupom da venda">
      <header className="pdv-receipt-head">
        <h2>Venda</h2>
        <span>{units ? `${units} ${units === 1 ? 'item' : 'itens'}` : ''}</span>
      </header>
      {customer && <p className="pdv-receipt-customer">{customer.name} · CPF {formatarCpf(customer.cpf)}</p>}
      <ItensDoCupom venda={venda} />
      <TotaisDoCupom venda={venda} />
      {error && <div className="pdv-error" role="alert">{error}</div>}
      <AcoesDoCupom venda={venda} />
    </aside>
  )
}

/** Os itens. Com F3 vira um carrinho editável pelo teclado: ↑ ↓ escolhem o item, + − mudam a quantidade, Delete remove. */
const ItensDoCupom = ({ venda: { items, carrinho, busca, refs } }: { venda: Venda }) => {
  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    const keys: Record<string, () => void> = {
      ArrowDown: () => carrinho.moveSelection(1), ArrowUp: () => carrinho.moveSelection(-1),
      '+': () => carrinho.changeSelected(1), '=': () => carrinho.changeSelected(1), '-': () => carrinho.changeSelected(-1),
      Delete: () => carrinho.changeSelected('remove'), Backspace: () => carrinho.changeSelected('remove'),
      Escape: busca.focus, Enter: busca.focus
    }
    const action = keys[event.key]
    if (!action) return
    event.preventDefault(); event.stopPropagation()
    action()
  }
  return (
    <div className="pdv-receipt-lines" ref={refs.cart} tabIndex={items.length ? 0 : -1} onKeyDown={onKeyDown}
      aria-label="Itens da venda. Setas escolhem, + e − mudam a quantidade, Delete remove">
      {items.map((line) => (
        <div key={line.product.id} className={`pdv-rline${carrinho.selected?.product.id === line.product.id ? ' selected' : ''}`}
          onClick={() => carrinho.select(line.product.id)}>
          <span className="pdv-rline-name" title={line.product.name}>{line.product.name}</span>
          <span className="pdv-rline-total">{formatarDinheiro(line.net / 100)}</span>
          <span className="pdv-rline-meta">
            {line.quantity} × {formatarDinheiro(line.price / 100)}
            {line.campaign && <em> · {line.campaign.name} −{line.campaign.discountPercent}%</em>}
            {line.discountPercent > 0 && <em> · −{line.discountPercent}%</em>}
          </span>
          <span className="pdv-rline-tools">
            <button type="button" tabIndex={-1} onClick={(event) => { event.stopPropagation(); carrinho.setQuantity(line.product.id, line.quantity - 1) }} aria-label="Diminuir">{line.quantity === 1 ? <Trash2 size={13} /> : <Minus size={13} />}</button>
            <button type="button" tabIndex={-1} onClick={(event) => { event.stopPropagation(); carrinho.setQuantity(line.product.id, line.quantity + 1) }} aria-label="Aumentar" disabled={line.quantity >= line.product.availableQuantity}><Plus size={13} /></button>
          </span>
        </div>
      ))}
      {!items.length && <p className="pdv-receipt-empty">Nenhum item ainda.</p>}
    </div>
  )
}

const TotaisDoCupom = ({ venda: { totais, pagamento, step } }: { venda: Venda }) => {
  const { subtotal, campaignDiscount, manualDiscount, total } = totais
  const { method, installments, received, receivedCents, change } = pagamento
  const paidCash = method === 'dinheiro' && received.trim() && receivedCents >= total
  return (
    <div className="pdv-receipt-totals">
      {subtotal !== total && <p><span>Subtotal</span><span>{formatarDinheiro(subtotal / 100)}</span></p>}
      {campaignDiscount > 0 && <p className="minus"><span>Promoções</span><span>−{formatarDinheiro(campaignDiscount / 100)}</span></p>}
      {manualDiscount > 0 && <p className="minus"><span>Desconto</span><span>−{formatarDinheiro(manualDiscount / 100)}</span></p>}
      {method && step === 'pagamento' && <p><span>{nomeDaForma(method)}{method === 'credito' && installments > 1 ? ` em ${installments}x` : ''}</span><span>{paidCash ? formatarDinheiro(receivedCents / 100) : ''}</span></p>}
      <div className="pdv-receipt-total">
        <span>Total</span>
        <ValorEmDestaque cents={total} />
      </div>
      {paidCash && <p className="pdv-receipt-change"><span>Troco</span><ValorEmDestaque cents={change} /></p>}
    </div>
  )
}

const nomeDoBotao = ({ step, busy, cliente }: Venda): string => {
  if (step === 'pagamento') return busy ? 'Registrando…' : 'Finalizar venda'
  if (step !== 'cliente' || cliente.customer) return 'Continuar'
  if (cliente.mode === 'register') return busy ? 'Cadastrando…' : 'Cadastrar e seguir'
  if (cliente.mode === 'cpf' && normalizarCpf(cliente.cpf).length === 11) return busy ? 'Buscando…' : 'Buscar CPF'
  return 'Seguir sem CPF'
}

const AcoesDoCupom = ({ venda }: { venda: Venda }) => {
  const { step, stepIndex, finishing, busy, carrinho, pagamento } = venda
  return (
    <div className="pdv-receipt-actions">
      {stepIndex > 0 && !finishing && (
        <button type="button" className="pdv-ghost pdv-back" onClick={venda.back} aria-label="Voltar (Esc)" title="Voltar (Esc)"><ArrowLeft size={18} /><small>Esc</small></button>
      )}
      {finishing ? (
        <button type="button" className="pdv-primary" onClick={venda.newSale}>Nova venda<kbd>Enter</kbd></button>
      ) : (
        <button type="button" className="pdv-primary" onClick={() => (step === 'pagamento' ? void venda.finish() : venda.next())}
          disabled={!carrinho.lines.length || busy || (step === 'pagamento' && !pagamento.method)}>
          {nomeDoBotao(venda)}<kbd>Enter</kbd>
        </button>
      )}
    </div>
  )
}
