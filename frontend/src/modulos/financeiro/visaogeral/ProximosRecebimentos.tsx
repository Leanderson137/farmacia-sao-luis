import { Vazio } from '@/comum/componentes'
import { diasAte } from '@/comum/utils/datas'
import { formatarDinheiro } from '@/comum/utils/formato'
import { formasDePagamento } from '@/comum/utils/rotulos'
import { Vencimento } from '../componentes/Vencimento'
import { textoDoRecebimento } from '../prazos'
import type { ContaReceberResponse } from '../tipos'
import { agruparRecebimentos } from './recebimentos'

/** Os seis próximos dias e formas em que cai dinheiro. */
export const ProximosRecebimentos = ({ rows }: { rows: ContaReceberResponse[] }) => {
  const recGroups = agruparRecebimentos(rows)
  if (recGroups.length === 0) return <Vazio>Nada a receber.</Vazio>
  return (
    <ul className="fin-agenda">
      {recGroups.slice(0, 6).map((g) => (
        <li key={`${g.dueDate}${g.method}`}>
          <Vencimento value={g.dueDate} />
          <span className="fin-agenda-main">
            <strong>{formasDePagamento[g.method] ?? 'Outro'}</strong>
            <small className={diasAte(g.dueDate) < 0 ? 'bad' : ''}>{g.count} {g.count === 1 ? 'lançamento' : 'lançamentos'} · {textoDoRecebimento(g.dueDate)}</small>
          </span>
          <span className="fin-agenda-amount in">{formatarDinheiro(g.total)}</span>
        </li>
      ))}
    </ul>
  )
}
