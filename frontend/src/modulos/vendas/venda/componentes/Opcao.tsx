export const Opcao = ({ n, label, detail, onClick, autoFocus, active }: {
  n: number; label: string; detail?: string; onClick: () => void; autoFocus?: boolean; active?: boolean
}) => (
  <button type="button" className={`pdv-choice${active ? ' active' : ''}`} onClick={onClick} autoFocus={autoFocus}>
    <span className="pdv-choice-key">{n}</span>
    <span className="pdv-choice-text"><strong>{label}</strong>{detail && <small>{detail}</small>}</span>
    <kbd className="pdv-enter">Enter</kbd>
  </button>
)
