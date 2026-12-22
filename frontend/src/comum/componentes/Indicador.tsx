import type { ReactNode } from 'react'
import type { LucideIcon } from 'lucide-react'

export const Indicador = ({ label, value, hint, icon: Icon, tone = 'blue' }: {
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
