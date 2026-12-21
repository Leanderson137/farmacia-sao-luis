export const money = (value: number | string | null | undefined): string =>
  Number(value ?? 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })

export const number = (value: number | string | null | undefined, digits = 0): string =>
  Number(value ?? 0).toLocaleString('pt-BR', { minimumFractionDigits: digits, maximumFractionDigits: digits })

export const percent = (value: number | null | undefined): string => `${number(value ?? 0, 1)}%`

/** Data "AAAA-MM-DD" sem conversão de fuso. */
export const date = (value: string | null | undefined): string => {
  if (!value) return '—'
  const iso = value.slice(0, 10)
  if (/^\d{4}-\d{2}-\d{2}$/.test(iso) && value.length <= 10) return iso.split('-').reverse().join('/')
  return new Date(value).toLocaleDateString('pt-BR')
}

export const dateTime = (value: string | null | undefined): string =>
  value ? new Date(value).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' }) : '—'

export const today = (): string => {
  const now = new Date()
  return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export const addDays = (iso: string, days: number): string => {
  const value = new Date(`${iso}T12:00:00`)
  value.setDate(value.getDate() + days)
  return new Date(value.getTime() - value.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export const firstDayOfMonth = (): string => today().slice(0, 8) + '01'

export const formatCnpj = (value: string | null | undefined): string => {
  const d = (value ?? '').replace(/\D/g, '')
  return d.length === 14 ? `${d.slice(0, 2)}.${d.slice(2, 5)}.${d.slice(5, 8)}/${d.slice(8, 12)}-${d.slice(12)}` : value ?? ''
}

/** Converte "1.234,56" ou "1234.56" em número. */
export const parseDecimal = (value: string | number): number => {
  if (typeof value === 'number') return value
  const raw = value.trim()
  if (!raw) return 0
  const parsed = /^-?\d+(\.\d+)?$/.test(raw) ? Number(raw) : Number(raw.replace(/\./g, '').replace(',', '.'))
  return Number.isFinite(parsed) ? parsed : 0
}

export const movementLabels: Record<string, string> = {
  entry: 'Entrada manual', purchase: 'Compra (NF)', sale: 'Venda', sale_return: 'Devolução de cliente',
  supplier_return: 'Devolução ao fornecedor', adjustment: 'Ajuste', inventory: 'Inventário', loss: 'Perda'
}

export const lossReasonLabels: Record<string, string> = {
  vencimento: 'Vencimento', avaria: 'Avaria', furto: 'Furto/extravio', recolhimento: 'Recolhimento', outro: 'Outro'
}

export const paymentLabels: Record<string, string> = {
  dinheiro: 'Dinheiro', pix: 'Pix', debito: 'Débito', credito: 'Crédito', boleto: 'Boleto', outro: 'Outro',
  estorno_cartao: 'Estorno no cartão'
}

export const saleStatusLabels: Record<string, string> = {
  completed: 'Concluída', cancelled: 'Cancelada', partially_returned: 'Devolução parcial', returned: 'Devolvida'
}

export const prescriptionTypeLabels: Record<string, string> = {
  notificacao_a: 'Notificação A (amarela)',
  notificacao_b1: 'Notificação B1 (azul)',
  notificacao_b2: 'Notificação B2 (azul)',
  controle_especial: 'Receita de controle especial (C1, C5 e outras)',
  notificacao_retinoide: 'Notificação de retinoide (C2)',
  notificacao_talidomida: 'Notificação de talidomida (C3)',
  antimicrobiano: 'Receita de antimicrobiano'
}

export const fiscalStatusLabels: Record<string, string> = {
  pending: 'Pendente', processing: 'Processando', authorized: 'Autorizada', rejected: 'Rejeitada',
  contingency: 'Contingência', cancelled: 'Cancelada', not_required: 'Não necessária'
}
