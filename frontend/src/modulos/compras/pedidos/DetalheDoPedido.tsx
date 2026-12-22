import { Send, X } from 'lucide-react'
import { Carregando, MensagemDeErro, Modal, Tabela } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { Aviso } from '@/comum/utils/erros'
import { formatarDinheiro } from '@/comum/utils/formato'
import { pedidosApi } from '../api'
import type { PedidoCompraDetalheResponse } from '../tipos'

export const DetalheDoPedido = ({ id, onClose, onChanged, onEdit, onReceive }: {
  id: string; onClose: () => void; onChanged: () => void; onEdit: (order: PedidoCompraDetalheResponse) => void; onReceive: (order: PedidoCompraDetalheResponse) => void
}) => {
  const { data, loading, error, reload } = useConsulta(() => pedidosApi.buscar(id), [id])
  const action = useAcao()
  const act = async (fn: () => Promise<unknown>) => { const result = await action.run(fn); if (result) { void reload(); onChanged() } }
  const copyText = (order: PedidoCompraDetalheResponse) => action.run(async () => {
    const text = [`Pedido #${order.orderNumber} - Farmácia São Luís`, ...order.items.map((i) => `${i.quantity} x ${i.productName}${i.barcode ? ` (EAN ${i.barcode})` : ''}`)].join('\n')
    await navigator.clipboard.writeText(text).catch(() => { throw new Aviso('O navegador não deixou copiar a lista.') })
  })
  return (
    <Modal open title={data ? `Pedido #${data.orderNumber} · ${data.supplierName}` : 'Pedido'} onClose={onClose} size="lg" footer={data && <>
      {['draft', 'sent', 'partial'].includes(data.status) && <button type="button" className="btn btn-outline-danger me-auto" onClick={() => void act(() => pedidosApi.cancelar(id))}><X size={16} />Cancelar pedido</button>}
      <button type="button" className="btn btn-outline-secondary" onClick={() => void copyText(data)}>Copiar lista</button>
      {data.status === 'draft' && <button type="button" className="btn btn-outline-secondary" onClick={() => onEdit(data)}>Editar</button>}
      {data.status === 'draft' && <button type="button" className="btn btn-outline-primary" onClick={() => void act(() => pedidosApi.enviar(id))}><Send size={16} />Marcar como enviado</button>}
      {['draft', 'sent', 'partial'].includes(data.status) && <button type="button" className="btn btn-primary" onClick={() => onReceive(data)}>Receber mercadoria</button>}
    </>}>
      <MensagemDeErro message={action.error || error} />
      {!data ? loading && <Carregando /> : (
        <Tabela>
          <thead><tr><th>Produto</th><th className="num">Pedido</th><th className="num">Recebido</th><th className="num">Custo</th><th className="num">Total</th></tr></thead>
          <tbody>
            {data.items.map((item) => (
              <tr key={item.id}><td>{item.productName}</td><td className="num">{item.quantity}</td><td className="num">{item.receivedQuantity}</td><td className="num">{formatarDinheiro(item.unitCost)}</td><td className="num">{formatarDinheiro(item.total)}</td></tr>
            ))}
          </tbody>
          <tfoot><tr><td colSpan={4}>Total</td><td className="num">{formatarDinheiro(data.total)}</td></tr></tfoot>
        </Tabela>
      )}
    </Modal>
  )
}
