import { type ReactNode, useEffect } from 'react'
import { X } from 'lucide-react'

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
