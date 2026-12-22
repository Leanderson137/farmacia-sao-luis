import type { ContaReceberResponse } from '../tipos'

interface GrupoDeRecebimentos { dueDate: string; method: string; count: number; total: number }

/** Recebimentos agrupados por dia e forma (são muitas vendas pequenas de cartão e Pix), do mais próximo ao mais distante. */
export const agruparRecebimentos = (rows: ContaReceberResponse[]): GrupoDeRecebimentos[] => {
  const grupos = new Map<string, GrupoDeRecebimentos>()
  for (const row of rows) {
    const method = row.method ?? 'outro'
    const chave = `${row.dueDate}|${method}`
    const grupo = grupos.get(chave) ?? { dueDate: row.dueDate, method, count: 0, total: 0 }
    grupo.count += 1
    grupo.total += row.openAmount
    grupos.set(chave, grupo)
  }
  return [...grupos.values()].sort((a, b) => a.dueDate.localeCompare(b.dueDate))
}
