import type { ReactNode } from 'react'
import { Inbox } from 'lucide-react'

export const Vazio = ({ children = 'Nada para mostrar.' }: { children?: ReactNode }) => (
  <div className="ui-empty"><Inbox size={28} strokeWidth={1.5} /><span>{children}</span></div>
)
