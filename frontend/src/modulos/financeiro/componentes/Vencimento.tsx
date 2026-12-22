import { diasAte, mesCurto } from '@/comum/utils/datas'

/** Data de vencimento como um "calendário" pequeno: vermelho se venceu, amarelo se é hoje. */
export const Vencimento = ({ value, done = false }: { value: string; done?: boolean }) => {
  const days = diasAte(value)
  const tone = done ? 'done' : days < 0 ? 'late' : days === 0 ? 'today' : days <= 7 ? 'soon' : ''
  return (
    <span className={`fin-due ${tone}`}>
      <strong>{value.slice(8, 10)}</strong>
      <small>{mesCurto(value)}</small>
    </span>
  )
}
