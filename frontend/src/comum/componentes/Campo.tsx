import type { ReactNode } from 'react'

export const Campo = ({ label, children, hint, className = '' }: { label: string; children: ReactNode; hint?: ReactNode; className?: string }) => (
  <label className={`ui-field ${className}`}>
    <span className="ui-field-label">{label}</span>
    {children}
    {hint && <small className="ui-field-hint">{hint}</small>}
  </label>
)
