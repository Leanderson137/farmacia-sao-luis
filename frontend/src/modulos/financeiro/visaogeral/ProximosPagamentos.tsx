import { Vazio } from '@/comum/componentes'
import { diasAte } from '@/comum/utils/datas'
import { formatarDinheiro } from '@/comum/utils/formato'
import { Vencimento } from '../componentes/Vencimento'
import { textoDoVencimento } from '../prazos'
import type { ContaPagarResponse } from '../tipos'

/** As seis contas a pagar que vencem primeiro. */
export const ProximosPagamentos = ({ rows, onPay }: { rows: ContaPagarResponse[]; onPay: (row: ContaPagarResponse) => void }) => {
  const nextPayables = [...rows].sort((a, b) => a.dueDate.localeCompare(b.dueDate)).slice(0, 6)
  if (nextPayables.length === 0) return <Vazio>Nenhuma conta em aberto.</Vazio>
  return (
    <ul className="fin-agenda">
      {nextPayables.map((row) => (
        <li key={row.id}>
          <Vencimento value={row.dueDate} />
          <span className="fin-agenda-main">
            <strong title={row.description}>{row.description}{row.estimated && <em className="fin-tag warn">estimado</em>}</strong>
            <small className={diasAte(row.dueDate) < 0 ? 'bad' : ''}>{textoDoVencimento(row.dueDate)} · {row.recurringExpenseId ? 'gasto fixo' : row.chartAccountName}</small>
          </span>
          <span className="fin-agenda-amount">{formatarDinheiro(row.openAmount)}</span>
          <button type="button" className="stk-btn small ghost" onClick={() => onPay(row)}>Pagar</button>
        </li>
      ))}
    </ul>
  )
}
