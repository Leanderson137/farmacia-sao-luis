import { ArrowDownLeft, ArrowUpRight } from 'lucide-react'
import { Vazio } from '@/comum/componentes'
import { hoje, somarDias } from '@/comum/utils/datas'
import { formatarDinheiro } from '@/comum/utils/formato'
import type { LancamentoResponse } from '../tipos'

const tituloDoDia = (key: string): string => {
  if (key === hoje()) return 'Hoje'
  if (key === somarDias(hoje(), -1)) return 'Ontem'
  const label = new Date(`${key}T12:00:00`).toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' })
  return label.charAt(0).toUpperCase() + label.slice(1)
}

interface DiaDoExtrato { key: string; rows: LancamentoResponse[]; net: number }

/** Os lançamentos (que já vêm do mais novo para o mais antigo) separados por dia, com o resultado de cada um. */
const separarPorDia = (rows: LancamentoResponse[]): DiaDoExtrato[] => {
  const days: DiaDoExtrato[] = []
  for (const row of rows) {
    const key = row.occurredAt.slice(0, 10)
    const signed = row.direction === 'in' ? row.amount : -row.amount
    const last = days.at(-1)
    if (last?.key === key) { last.rows.push(row); last.net += signed } else days.push({ key, rows: [row], net: signed })
  }
  return days
}

/** Extrato agrupado por dia. O nome da conta só aparece quando a lista mistura todas. */
export const Extrato = ({ rows, showAccount }: { rows: LancamentoResponse[]; showAccount: boolean }) => {
  if (rows.length === 0) return <div className="stk-table"><Vazio>Nenhum lançamento no período.</Vazio></div>
  return (
    <div className="stk-days">
      {separarPorDia(rows).map((day) => (
        <section key={day.key} className="stk-day">
          <h3>{tituloDoDia(day.key)}<span>{day.net >= 0 ? '+' : '−'}{formatarDinheiro(Math.abs(day.net))} no dia</span></h3>
          <div className="stk-table">
            {day.rows.map((row) => (
              <div key={row.id} className="fin-tx">
                <span className={`fin-tx-icon ${row.direction === 'in' ? 'in' : 'out'}`}>{row.direction === 'in' ? <ArrowDownLeft size={16} /> : <ArrowUpRight size={16} />}</span>
                <span className="fin-row-main">
                  <strong title={row.description}>{row.description}</strong>
                  <small>{[row.chartAccountName, showAccount && row.accountName].filter(Boolean).join(' · ')}</small>
                </span>
                <span className={`fin-tx-amount ${row.direction === 'in' ? 'in' : 'out'}`}>{row.direction === 'in' ? '+' : '−'}{formatarDinheiro(row.amount)}</span>
              </div>
            ))}
          </div>
        </section>
      ))}
    </div>
  )
}
