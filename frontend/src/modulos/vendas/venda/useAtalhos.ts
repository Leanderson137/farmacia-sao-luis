import { useEffect, useEffectEvent } from 'react'
import { imprimirComprovante } from '../comprovante'
import { formas } from './formas'
import { moverFoco } from './teclado'
import type { Venda } from './useVenda'

/** As opções numeradas da pergunta atual: as teclas 1, 2, 3 e 4 escolhem na ordem da tela. */
const opcoesNumeradas = ({ step, next, cliente, receita, desconto, pagamento }: Venda): Array<() => void> => {
  if (step === 'cliente' && cliente.customer) return [next, cliente.changeCustomer]
  if (step === 'cliente' && cliente.mode === 'askRegister') return [cliente.startRegister, cliente.withoutCustomer]
  if (step === 'receita' && !receita.retained.length) return [receita.confirmPrescription, receita.removePrescriptionItems]
  if (step === 'desconto' && desconto.mode === 'ask') return [() => desconto.setMode('edit'), desconto.noDiscount]
  if (step === 'pagamento') return formas.map((forma) => () => pagamento.chooseMethod(forma.value))
  return []
}

/** Teclado da venda: F2 avança (ou finaliza no pagamento), F3 vai para o cupom, F4 para a busca, F8 imprime e Esc volta um passo. */
export const useAtalhos = (venda: Venda) => {
  const aoTeclar = useEffectEvent((event: KeyboardEvent) => {
    const { step, done, finishing, refs, busca } = venda
    const target = event.target as HTMLElement
    const typing = ['INPUT', 'SELECT', 'TEXTAREA'].includes(target.tagName)
    const searchInput = busca.inputRef.current

    if (event.key === 'F2') {
      event.preventDefault()
      if (finishing) venda.newSale()
      else if (step === 'pagamento') void venda.finish()
      else venda.next()
    }
    if (event.key === 'F3') { event.preventDefault(); venda.focusCart() }
    if (event.key === 'F4') { event.preventDefault(); busca.focus() }
    if (event.key === 'F8' && done && finishing) { event.preventDefault(); void venda.run(() => imprimirComprovante(done.saleNumber)) }
    if (event.key === 'Escape' && step === 'pagamento' && typing && target.closest('.pdv-method-details')) {
      // Esc dentro do valor recebido (ou da bandeira) volta para as formas de pagamento antes de voltar de etapa.
      event.preventDefault()
      refs.body.current?.querySelector<HTMLElement>('.pdv-method.active, .pdv-method')?.focus()
      return
    }
    if (event.key === 'Escape' && step !== 'itens' && target !== searchInput) { event.preventDefault(); venda.back() }
    if (event.key.startsWith('Arrow') && step !== 'itens' && !finishing && moverFoco(event, refs.body.current, [searchInput, refs.cart.current])) return
    if (!typing && !event.ctrlKey && !event.altKey && !event.metaKey && /^[1-4]$/.test(event.key)) {
      const escolher = opcoesNumeradas(venda)[Number(event.key) - 1]
      if (escolher) { event.preventDefault(); escolher() }
    }
  })

  useEffect(() => {
    const ouvir = (event: KeyboardEvent) => aoTeclar(event)
    window.addEventListener('keydown', ouvir)
    return () => window.removeEventListener('keydown', ouvir)
  }, [])
}
