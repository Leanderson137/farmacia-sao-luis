import { diasAte } from '@/comum/utils/datas'

export const textoDoVencimento = (value: string): string => {
  const days = diasAte(value)
  if (days < -1) return `venceu há ${-days} dias`
  if (days === -1) return 'venceu ontem'
  if (days === 0) return 'vence hoje'
  if (days === 1) return 'vence amanhã'
  return `vence em ${days} dias`
}

export const textoDoRecebimento = (value: string): string => {
  const days = diasAte(value)
  if (days < 0) return 'atrasado'
  if (days === 0) return 'cai hoje'
  if (days === 1) return 'cai amanhã'
  return `cai em ${days} dias`
}

export type Prazo = 'late' | 'today' | 'week' | 'later' | 'open' | 'done' | 'cancelled'

export const prazoDaConta = (row: { dueDate: string }): Prazo => {
  const days = diasAte(row.dueDate)
  return days < 0 ? 'late' : days === 0 ? 'today' : days <= 7 ? 'week' : 'later'
}
