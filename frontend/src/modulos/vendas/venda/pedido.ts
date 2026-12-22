import type { DadosDaReceita } from '@/modulos/controlados'
import type { VendaRequest } from '../tipos'
import type { ItemCalculado } from './calculos'
import type { FormaDePagamento } from './formas'

/** Tudo o que a pessoa respondeu nas etapas da venda. */
interface Respostas {
  customerId?: string
  items: ItemCalculado[]
  saleDiscount: number
  /** Em centavos. */
  total: number
  payment: { method: FormaDePagamento; received: string; receivedCents: number; installments: number; cardBrand: string; authorizationCode: string }
  /** Os dados da receita, quando ela fica retida na farmácia. */
  prescription?: DadosDaReceita
  /** Se a receita foi apresentada, quando é só isso que se pede. */
  prescriptionPresented?: boolean
}

/** Monta o pedido que vai para o servidor. Cada forma de pagamento leva só os campos que fazem sentido para ela. */
export const montarVenda = ({ customerId, items, saleDiscount, total, payment, prescription, prescriptionPresented }: Respostas): VendaRequest => {
  const dinheiro = payment.method === 'dinheiro'
  const cartao = payment.method === 'debito' || payment.method === 'credito'
  return {
    customerId,
    items: items.map((item) => ({
      productId: item.product.id, quantity: item.quantity, discountPercent: item.discountPercent,
      campaignId: item.campaign?.id ?? null, expectedSalePrice: item.product.salePrice
    })),
    saleDiscountPercent: saleDiscount,
    paymentMethod: payment.method,
    cashReceived: dinheiro ? (payment.received.trim() ? payment.receivedCents : total) / 100 : undefined,
    installments: payment.method === 'credito' ? payment.installments : undefined,
    cardBrand: cartao ? payment.cardBrand || undefined : undefined,
    authorizationCode: dinheiro ? undefined : payment.authorizationCode || undefined,
    prescription,
    prescriptionPresented
  }
}
