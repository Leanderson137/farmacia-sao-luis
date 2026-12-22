import { Carregando, Vazio } from '@/comum/componentes'
import { formatarDataHora } from '@/comum/utils/formato'
import { tiposDeMovimentacao } from '@/comum/utils/rotulos'
import type { MovimentacaoResponse } from '../tipos'

/** As últimas entradas e saídas do produto. */
export const MovimentacoesDoProduto = ({ movements, loading }: { movements: MovimentacaoResponse[] | null; loading: boolean }) => {
  if (loading) return <Carregando />
  if (!movements) return null
  if (movements.length === 0) return <Vazio>Sem movimentações.</Vazio>
  return (
    <ul className="stk-moves">
      {movements.map((m) => (
        <li key={m.id}>
          <span className={`stk-delta ${m.quantityDelta < 0 ? 'out' : 'in'}`}>{m.quantityDelta > 0 ? '+' : '−'}{Math.abs(m.quantityDelta)}</span>
          <span className="stk-move-main">
            <strong>{tiposDeMovimentacao[m.type]}</strong>
            <small>{[m.reason, `lote ${m.lotNumber}`].filter(Boolean).join(' · ')}</small>
          </span>
          <span className="stk-move-side">
            <span>saldo {m.balanceAfter}</span>
            <small>{formatarDataHora(m.movedAt)}</small>
          </span>
        </li>
      ))}
    </ul>
  )
}
