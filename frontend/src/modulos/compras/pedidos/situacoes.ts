export const situacoesDoPedido: Record<string, { label: string; tone: 'gray' | 'blue' | 'yellow' | 'green' | 'red' }> = {
  draft: { label: 'Rascunho', tone: 'gray' }, sent: { label: 'Enviado', tone: 'blue' }, partial: { label: 'Recebido parcial', tone: 'yellow' },
  received: { label: 'Recebido', tone: 'green' }, cancelled: { label: 'Cancelado', tone: 'red' }
}
