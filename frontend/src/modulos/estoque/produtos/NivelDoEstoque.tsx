/** Barra do nível de estoque: a marca fina é o mínimo; vermelho abaixo dele, âmbar perto. */
export const NivelDoEstoque = ({ quantity, minimum }: { quantity: number; minimum: number }) => {
  const ceiling = Math.max(minimum * 3, 1)
  const tone = quantity <= minimum ? 'low' : quantity <= minimum * 1.5 ? 'warn' : 'ok'
  return (
    <span className={`stk-level ${tone}`} aria-hidden>
      <span className="stk-level-fill" style={{ width: `${Math.min(quantity / ceiling, 1) * 100}%` }} />
      {minimum > 0 && <span className="stk-level-min" style={{ left: `${(minimum / ceiling) * 100}%` }} />}
    </span>
  )
}
