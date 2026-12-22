import { hoje } from '@/comum/utils/datas'

/** Modelos para começar rápido: nome do gasto e um pedaço do nome da categoria. */
export const modelosDeGasto: Array<{ label: string; category: string; dueDay: number; variable?: boolean }> = [
  { label: 'Aluguel', category: 'Aluguel', dueDay: 10 },
  { label: 'Conta de luz', category: 'Energia', dueDay: 15, variable: true },
  { label: 'Conta de água', category: 'Energia', dueDay: 15, variable: true },
  { label: 'Internet e telefone', category: 'Energia', dueDay: 10 },
  { label: 'Salário de funcionário', category: 'Salários', dueDay: 5 },
  { label: 'Pró-labore', category: 'Pró-labore', dueDay: 5 },
  { label: 'Contador', category: 'Contabilidade', dueDay: 10 },
  { label: 'Sistema e softwares', category: 'Sistemas', dueDay: 10 }
]

export const mesDoCampo = (iso: string): string => iso.slice(0, 7)

export const mesQueVem = (): string => {
  const d = new Date(`${hoje()}T12:00:00`)
  d.setMonth(d.getMonth() + 1, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}
