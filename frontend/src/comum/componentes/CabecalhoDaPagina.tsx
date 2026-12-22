import type { ReactNode } from 'react'

export const CabecalhoDaPagina = ({ title, subtitle, actions }: { title: string; subtitle?: string; actions?: ReactNode }) => (
  <div className="admin-page-header">
    <div>
      <h1>{title}</h1>
      {subtitle && <p>{subtitle}</p>}
    </div>
    {actions && <div className="admin-page-header-actions">{actions}</div>}
  </div>
)
