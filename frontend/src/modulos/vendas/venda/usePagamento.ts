import { useRef, useState, type RefObject } from 'react'
import { formatarDinheiro } from '@/comum/utils/formato'
import { lerValorRecebido } from './calculos'
import type { FormaDePagamento } from './formas'

/** Troco acima de R$ 1.000,00 quase sempre é erro de digitação no valor recebido. */
const TROCO_SUSPEITO = 100_000

const pagamentoVazio = { method: null as FormaDePagamento | null, received: '', installments: 1, authorizationCode: '', cardBrand: '' }

/** A forma de pagamento, o valor recebido e o troco. "total" em centavos; "corpo" é onde as formas aparecem na tela. */
export const usePagamento = (total: number, corpo: RefObject<HTMLDivElement | null>) => {
  const [payment, setPayment] = useState(pagamentoVazio)
  const receivedRef = useRef<HTMLInputElement>(null)
  const receivedCents = lerValorRecebido(payment.received)
  const change = receivedCents - total

  const changePayment = (patch: Partial<typeof pagamentoVazio>) => setPayment((current) => ({ ...current, ...patch }))

  const chooseMethod = (method: FormaDePagamento) => {
    changePayment({ method })
    // Dinheiro: cursor no valor recebido. Pix e cartão: cursor na forma escolhida, e Enter finaliza.
    setTimeout(() => {
      if (method === 'dinheiro') receivedRef.current?.focus()
      else corpo.current?.querySelector<HTMLElement>('.pdv-method[aria-checked="true"]')?.focus()
    }, 0)
  }

  /** O que falta ou está errado para finalizar; null quando está tudo certo. Sem valor recebido, vale o total exato. */
  const conferir = (): string | null => {
    if (!payment.method) return 'Escolha a forma de pagamento.'
    if (payment.method !== 'dinheiro' || !payment.received.trim()) return null
    if (change < 0) return 'O valor recebido é menor que o total.'
    if (change > TROCO_SUSPEITO) return `Confira o valor recebido: o troco daria ${formatarDinheiro(change / 100)}.`
    return null
  }

  return { ...payment, receivedCents, change, receivedRef, changePayment, chooseMethod, conferir, limpar: () => setPayment(pagamentoVazio) }
}
