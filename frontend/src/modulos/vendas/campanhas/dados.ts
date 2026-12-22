import type { CampanhaRequest, CampanhaResponse } from '../tipos'

/** Os campos do formulário: a campanha vale para uma categoria ou para um produto (targetId). */
export interface DadosDaCampanha {
  name: string
  discountPercent: string
  target: 'product' | 'category'
  targetId: string
  startsAt: string
  endsAt: string
  active: boolean
}

const UMA_SEMANA = 7 * 86_400_000

/** Data no formato do campo de data e hora, no fuso deste computador. */
const paraCampoDeDataHora = (value: Date): string =>
  new Date(value.getTime() - value.getTimezoneOffset() * 60000).toISOString().slice(0, 16)

export const campanhaNova = (categoryId: string): DadosDaCampanha => ({
  name: '', discountPercent: '10', target: 'category', targetId: categoryId,
  startsAt: paraCampoDeDataHora(new Date()), endsAt: paraCampoDeDataHora(new Date(Date.now() + UMA_SEMANA)), active: true
})

export const daCampanha = (campaign: CampanhaResponse): DadosDaCampanha => ({
  name: campaign.name, discountPercent: String(campaign.discountPercent), target: campaign.productId ? 'product' : 'category',
  targetId: campaign.productId ?? campaign.categoryId ?? '', startsAt: paraCampoDeDataHora(new Date(campaign.startsAt)),
  endsAt: paraCampoDeDataHora(new Date(campaign.endsAt)), active: campaign.active
})

export const paraRequest = (form: DadosDaCampanha): CampanhaRequest => ({
  name: form.name, discountPercent: Number(form.discountPercent.replace(',', '.')),
  productId: form.target === 'product' ? form.targetId : null, categoryId: form.target === 'category' ? form.targetId : null,
  startsAt: new Date(form.startsAt).toISOString(), endsAt: new Date(form.endsAt).toISOString(), active: form.active
})

export const situacaoDaCampanha = (campaign: CampanhaResponse): { tone: 'green' | 'gray' | 'blue'; label: string } => {
  const agora = Date.now()
  if (!campaign.active) return { tone: 'gray', label: 'Pausada' }
  if (new Date(campaign.endsAt).getTime() < agora) return { tone: 'gray', label: 'Encerrada' }
  if (new Date(campaign.startsAt).getTime() > agora) return { tone: 'blue', label: 'Agendada' }
  return { tone: 'green', label: 'Em vigor' }
}
