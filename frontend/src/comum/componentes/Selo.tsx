import type { ReactNode } from 'react'

export const Selo = ({ children, tone = 'gray' }: { children: ReactNode; tone?: 'blue' | 'green' | 'red' | 'yellow' | 'purple' | 'gray' | 'orange' }) => (
  <span className={`ui-badge tone-${tone}`}>{children}</span>
)
