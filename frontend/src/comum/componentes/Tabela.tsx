import type { ReactNode } from 'react'

export const Tabela = ({ children, className = '' }: { children: ReactNode; className?: string }) => (
  <div className="table-responsive">
    <table className={`table ui-table align-middle mb-0 ${className}`}>{children}</table>
  </div>
)
