/** Situações do estoque; cada uma vira um filtro com a contagem ao lado. */
export const situacoesDoEstoque = [
  { value: 'all', label: 'Ativos' },
  { value: 'low', label: 'Abaixo do mínimo', tone: 'red' },
  { value: 'expiring', label: 'Perto de vencer', tone: 'amber' },
  { value: 'expired', label: 'Com vencidos', tone: 'red' },
  { value: 'out', label: 'Sem estoque' },
  { value: 'controlled', label: 'Controlados' },
  { value: 'inactive', label: 'Inativos' }
] as const

export type SituacaoDoEstoque = typeof situacoesDoEstoque[number]['value']

export const ordenacoes = [
  { value: 'stock', label: 'Com estoque primeiro' },
  { value: 'level', label: 'Mais perto do mínimo' },
  { value: 'expiry', label: 'Vence primeiro' },
  { value: 'value', label: 'Maior valor parado' },
  { value: 'name', label: 'Nome, de A a Z' }
] as const

export type Ordenacao = typeof ordenacoes[number]['value']

export const ordenacaoPadrao: Partial<Record<SituacaoDoEstoque, Ordenacao>> = { low: 'level', out: 'name', expiring: 'expiry', expired: 'expiry' }

/** Margem sobre o preço de venda, em %. Sem preço ou sem custo, null. */
export const margemDeLucro = (salePrice: number, averageCost: number | null): number | null =>
  salePrice > 0 && averageCost !== null && averageCost > 0 ? ((salePrice - averageCost) / salePrice) * 100 : null
