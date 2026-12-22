import { formatarNumero } from './formato'

export const hoje = (): string => {
  const now = new Date()
  return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export const somarDias = (iso: string, days: number): string => {
  const value = new Date(`${iso}T12:00:00`)
  value.setDate(value.getDate() + days)
  return new Date(value.getTime() - value.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

export const primeiroDiaDoMes = (): string => hoje().slice(0, 8) + '01'

const UM_DIA = 86_400_000

export const diasAte = (value: string): number => {
  const today = new Date(); today.setHours(0, 0, 0, 0)
  return Math.round((new Date(`${value.slice(0, 10)}T00:00:00`).getTime() - today.getTime()) / UM_DIA)
}

export const prazoDeValidade = (days: number): string => {
  if (days < 0) return days === -1 ? 'venceu ontem' : `venceu há ${-days} dias`
  if (days === 0) return 'vence hoje'
  if (days === 1) return 'vence amanhã'
  if (days < 45) return `em ${days} dias`
  const months = Math.round(days / 30)
  if (months < 24) return `em ${months} meses`
  return `em ${formatarNumero(days / 365, 1)} anos`
}

export const mesCurto = (iso: string): string => new Date(`${iso.slice(0, 10)}T12:00:00`).toLocaleDateString('pt-BR', { month: 'short' }).replace('.', '')
