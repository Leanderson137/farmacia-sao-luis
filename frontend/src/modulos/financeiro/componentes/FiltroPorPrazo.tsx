import { type Prazo, prazoDaConta } from '../prazos'

export const FiltroPorPrazo = ({ value, onChange, rows, labels }: {
  value: Prazo; onChange: (b: Prazo) => void; rows: Array<{ dueDate: string }>; labels: Record<Prazo, string>
}) => {
  const count = (b: Prazo) => (b === 'open' ? rows : rows.filter((r) => prazoDaConta(r) === b))
  return (
    <div className="stk-situations" role="tablist">
      {(['late', 'today', 'week', 'later', 'open', 'done', 'cancelled'] as Prazo[]).map((b) => {
        const list = ['done', 'cancelled'].includes(b) ? null : count(b)
        return (
          <button key={b} type="button" role="tab" aria-selected={value === b} className={`stk-situation${value === b ? ' active' : ''}`} onClick={() => onChange(b)}>
            {b === 'late' && (list?.length ?? 0) > 0 && <span className="stk-dot red" />}
            {b === 'today' && (list?.length ?? 0) > 0 && <span className="stk-dot amber" />}
            {labels[b]}
            {list && <span className="stk-count">{list.length}</span>}
          </button>
        )
      })}
    </div>
  )
}
