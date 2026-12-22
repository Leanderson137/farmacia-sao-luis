import { diasAte, prazoDeValidade } from '@/comum/utils/datas'
import { formatarData } from '@/comum/utils/formato'

export const ValidadeMaisProxima = ({ value, alertDays }: { value: string | null; alertDays: number }) => {
  if (!value) return <span className="stk-faint">—</span>
  const days = diasAte(value)
  const tone = days <= alertDays ? 'red' : days <= 60 ? 'amber' : ''
  return (
    <span className={`stk-expiry ${tone}`}>
      <span>{formatarData(value)}</span>
      <small>{prazoDeValidade(days)}</small>
    </span>
  )
}
