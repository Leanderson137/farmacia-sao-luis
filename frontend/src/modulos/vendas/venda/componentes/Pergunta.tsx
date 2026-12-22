import type { ReactNode } from 'react'

export const Pergunta = ({ title, hint, children }: { title: string; hint?: ReactNode; children: ReactNode }) => (
  <div className="pdv-question">
    <h3>{title}</h3>
    {hint && <p className="pdv-question-hint">{hint}</p>}
    {children}
  </div>
)
