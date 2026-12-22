import type { ReactNode } from 'react'

/** Barra de uma aba: explicação curta à esquerda, ações à direita. */
export const BarraDaSecao = ({ hint, actions }: { hint?: string; actions?: ReactNode }) => (
  <div className="section-bar">
    {hint ? <p>{hint}</p> : <span />}
    {actions && <div className="admin-page-header-actions">{actions}</div>}
  </div>
)
