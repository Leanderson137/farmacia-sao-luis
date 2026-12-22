import { emCentavos, percentual } from '@/comum/utils/centavos'
import { lerDecimal } from '@/comum/utils/formato'
import type { ProdutoResponse } from '@/modulos/produtos'
import type { CampanhaResponse } from '../tipos'

export interface ItemDoCarrinho { product: ProdutoResponse; quantity: number; discountPercent: number }

/** O item com os valores calculados, em centavos. */
export interface ItemCalculado extends ItemDoCarrinho {
  price: number
  campaign: CampanhaResponse | null
  gross: number
  campaignDiscount: number
  itemDiscount: number
  net: number
}

/** Os totais da venda, em centavos. */
interface Totais {
  subtotal: number
  campaignDiscount: number
  /** Desconto dado pelo operador: nos itens e na venda inteira. */
  manualDiscount: number
  total: number
}

/** Porcentagem digitada ("12,5"), sempre entre 0 e 100. */
export const lerPorcentagem = (value: string): number => Math.min(100, Math.max(0, Number(value.replace(',', '.')) || 0))

/** Mesma regra do servidor: maior desconto; empate favorece a campanha do produto e a que termina antes. */
export const campanhaDoProduto = (product: ProdutoResponse, campaigns: CampanhaResponse[]): CampanhaResponse | null => campaigns
  .filter((c) => c.productId === product.id || (c.categoryId && c.categoryId === product.categoryId))
  .sort((a, b) => b.discountPercent - a.discountPercent || Number(Boolean(b.productId)) - Number(Boolean(a.productId)) ||
    new Date(a.endsAt).getTime() - new Date(b.endsAt).getTime())[0] ?? null

/** Preço de uma unidade com a campanha, em centavos. */
export const precoNaCampanha = (price: number, campaign: CampanhaResponse | null): number =>
  campaign ? percentual(price, 100 - campaign.discountPercent) : price

/** Espelha o cálculo do servidor (CalculoDaVenda): campanha por unidade, depois o desconto do item. */
export const calcularItem = (item: ItemDoCarrinho, campaigns: CampanhaResponse[]): ItemCalculado => {
  const price = emCentavos(item.product.salePrice)
  const campaign = campanhaDoProduto(item.product, campaigns)
  const gross = price * item.quantity
  const campaignDiscount = (price - precoNaCampanha(price, campaign)) * item.quantity
  const itemDiscount = percentual(gross - campaignDiscount, item.discountPercent)
  return { ...item, price, campaign, gross, campaignDiscount, itemDiscount, net: gross - campaignDiscount - itemDiscount }
}

export const calcularTotais = (items: ItemCalculado[], saleDiscountPercent: number): Totais => {
  const somar = (campo: 'gross' | 'campaignDiscount' | 'itemDiscount') => items.reduce((soma, item) => soma + item[campo], 0)
  const subtotal = somar('gross')
  const campaignDiscount = somar('campaignDiscount')
  const itemDiscount = somar('itemDiscount')
  const saleDiscount = percentual(subtotal - campaignDiscount - itemDiscount, saleDiscountPercent)
  return { subtotal, campaignDiscount, manualDiscount: itemDiscount + saleDiscount, total: subtotal - campaignDiscount - itemDiscount - saleDiscount }
}

/** Valores que o cliente costuma entregar: o exato e as notas redondas logo acima (em centavos). */
export const valoresSugeridos = (total: number): number[] => {
  if (total <= 0) return []
  const opcoes = new Set([total, ...[1000, 2000, 5000, 10000].map((nota) => Math.ceil(total / nota) * nota)])
  return [...opcoes].sort((a, b) => a - b).slice(0, 4)
}

/** O dinheiro recebido, em centavos: "1.000" são mil reais, mas "9.50" são nove e cinquenta. */
export const lerValorRecebido = (value: string): number => {
  const texto = value.trim()
  return emCentavos(/^\d{1,3}(\.\d{3})+$/.test(texto) ? Number(texto.replace(/\./g, '')) : lerDecimal(texto))
}

/** Quantidade digitada antes do produto: "3*dipirona" ou "3*7891234567890" lança 3 unidades. */
export const lerBusca = (value: string): { quantity: number; term: string } => {
  const match = /^(\d{1,3})\s*[*xX]\s*(.*)$/.exec(value.trim())
  return match && Number(match[1]) > 0 ? { quantity: Number(match[1]), term: match[2].trim() } : { quantity: 1, term: value.trim() }
}
