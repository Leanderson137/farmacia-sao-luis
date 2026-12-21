import { ReactNode, useEffect } from 'react'
import type { LucideIcon } from 'lucide-react'
import { Inbox, X } from 'lucide-react'
import '@/styles/ui.css'

export const PageHeader = ({ title, subtitle, actions }: { title: string; subtitle?: string; actions?: ReactNode }) => (
  <div className="admin-page-header">
    <div>
      <h1>{title}</h1>
      {subtitle && <p>{subtitle}</p>}
    </div>
    {actions && <div className="admin-page-header-actions">{actions}</div>}
  </div>
)

/** Barra de uma aba: explicação curta à esquerda, ações à direita. */
export const SectionBar = ({ hint, actions }: { hint?: string; actions?: ReactNode }) => (
  <div className="section-bar">
    {hint ? <p>{hint}</p> : <span />}
    {actions && <div className="admin-page-header-actions">{actions}</div>}
  </div>
)

export const Card = ({ title, actions, children, className = '', flush = false }: {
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

export const Stat = ({ label, value, hint, icon: Icon, tone = 'blue' }: {
  label: string; value: ReactNode; hint?: ReactNode; icon?: LucideIcon; tone?: 'blue' | 'green' | 'red' | 'yellow' | 'purple' | 'gray'
}) => (
  <div className={`stat-card tone-${tone}`}>
    <div className="stat-top">
      <span className="stat-label">{label}</span>
      {Icon && <span className="stat-icon"><Icon size={15} strokeWidth={1.75} /></span>}
    </div>
    <div className="stat-value">{value}</div>
    {hint && <div className="stat-hint">{hint}</div>}
  </div>
)

export const Badge = ({ children, tone = 'gray' }: { children: ReactNode; tone?: 'blue' | 'green' | 'red' | 'yellow' | 'purple' | 'gray' | 'orange' }) => (
  <span className={`ui-badge tone-${tone}`}>{children}</span>
)

export const Tabs = <T extends string>({ value, onChange, items }: {
  value: T; onChange: (value: T) => void; items: Array<{ value: T; label: string; count?: number }>
}) => (
  <div className="ui-tabs" role="tablist">
    {items.map((item) => (
      <button
        key={item.value}
        type="button"
        role="tab"
        aria-selected={value === item.value}
        className={value === item.value ? 'active' : ''}
        onClick={() => onChange(item.value)}
      >
        {item.label}
        {item.count !== undefined && <span className="ui-tab-count">{item.count}</span>}
      </button>
    ))}
  </div>
)

export const Empty = ({ children = 'Nada para mostrar.' }: { children?: ReactNode }) => (
  <div className="ui-empty"><Inbox size={28} strokeWidth={1.5} /><span>{children}</span></div>
)

export const Loading = () => (
  <div className="ui-loading" role="status"><div className="spinner-border spinner-border-sm" style={{ color: 'var(--red)' }} /> Carregando</div>
)

export const ErrorMessage = ({ message }: { message?: string }) =>
  message ? <div className="alert alert-danger py-2 small mb-3" role="alert">{message}</div> : null

export const Field = ({ label, children, hint, className = '' }: { label: string; children: ReactNode; hint?: ReactNode; className?: string }) => (
  <label className={`ui-field ${className}`}>
    <span className="ui-field-label">{label}</span>
    {children}
    {hint && <small className="ui-field-hint">{hint}</small>}
  </label>
)

export const Modal = ({ open, title, onClose, children, footer, size = 'md' }: {
  open: boolean; title: string; onClose: () => void; children: ReactNode; footer?: ReactNode; size?: 'sm' | 'md' | 'lg' | 'xl'
}) => {
  useEffect(() => {
    if (!open) return
    const onKey = (event: KeyboardEvent) => { if (event.key === 'Escape') onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open, onClose])
  if (!open) return null
  return (
    <div className="ui-modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <div className={`ui-modal size-${size}`} role="dialog" aria-modal="true" aria-label={title}>
        <header className="ui-modal-header">
          <h3>{title}</h3>
          <button type="button" className="ui-icon-button" onClick={onClose} aria-label="Fechar"><X size={18} /></button>
        </header>
        <div className="ui-modal-body">{children}</div>
        {footer && <footer className="ui-modal-footer">{footer}</footer>}
      </div>
    </div>
  )
}

export const Table = ({ children, className = '' }: { children: ReactNode; className?: string }) => (
  <div className="table-responsive">
    <table className={`table ui-table align-middle mb-0 ${className}`}>{children}</table>
  </div>
)

export const Money = ({ value, signed = false }: { value: number | null | undefined; signed?: boolean }) => {
  const amount = Number(value ?? 0)
  const text = amount.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
  return <span className={signed ? (amount < 0 ? 'text-danger' : amount > 0 ? 'text-success' : '') : ''}>{text}</span>
}

export const FilterBar = ({ children }: { children: ReactNode }) => <div className="ui-filter-bar">{children}</div>
