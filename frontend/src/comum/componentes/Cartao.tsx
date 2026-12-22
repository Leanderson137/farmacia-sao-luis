import type { ReactNode } from 'react'

export const Cartao = ({ title, actions, children, className = '', flush = false }: {
  title?: ReactNode; actions?: ReactNode; children: ReactNode; className?: string; flush?: boolean
}) => (
  <section className={`admin-card ${className}`}>
    {(title || actions) && (
      <header className="admin-card-header">
        {title && <h2>{title}</h2>}
        {actions && <div className="d-flex gap-2 flex-wrap">{actions}</div>}
      </header>
    )}
    <div className={flush ? 'admin-card-body flush' : 'admin-card-body'}>{children}</div>
  </section>
)
