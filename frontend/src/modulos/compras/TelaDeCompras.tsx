import { useState } from 'react'
import { FileInput, Plus } from 'lucide-react'
import { Abas, CabecalhoDaPagina, MensagemDeErro } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { Layout } from '@/comum/layout/Layout'
import { escreverDecimal } from '@/comum/utils/formato'
import { fornecedoresApi } from './api'
import { AbaFornecedores } from './fornecedores/AbaFornecedores'
import { AbaNotas } from './notas/AbaNotas'
import { FormularioDaNota, type RascunhoDaNota } from './notas/FormularioDaNota'
import { AbaPedidos } from './pedidos/AbaPedidos'
import { FormularioDoPedido } from './pedidos/FormularioDoPedido'
import type { PedidoCompraDetalheResponse } from './tipos'

type AbaDeCompras = 'receipts' | 'orders' | 'suppliers'

export const TelaDeCompras = () => {
  const [tab, setTab] = useState<AbaDeCompras>('receipts')
  const suppliers = useConsulta(() => fornecedoresApi.listar(), [tab])
  const [receiptDraft, setReceiptDraft] = useState<RascunhoDaNota | null>(null)
  const [orderDraft, setOrderDraft] = useState<PedidoCompraDetalheResponse | 'novo' | null>(null)
  const [version, setVersion] = useState(0)
  const bump = () => setVersion((v) => v + 1)

  const noSuppliers = suppliers.data && suppliers.data.length === 0

  return (
    <Layout>
      <CabecalhoDaPagina title="Compras"
        actions={<>
          <button type="button" className="btn btn-outline-primary" onClick={() => setOrderDraft('novo')} disabled={!suppliers.data?.length}><Plus size={16} />Novo pedido</button>
          <button type="button" className="btn btn-primary" onClick={() => setReceiptDraft({ items: [] })} disabled={!suppliers.data?.length}><FileInput size={16} />Lançar nota de entrada</button>
        </>} />
      <MensagemDeErro message={suppliers.error} />
      {noSuppliers && tab !== 'suppliers' && <div className="callout warning">Cadastre um fornecedor na aba Fornecedores antes de lançar compras.</div>}
      <Abas value={tab} onChange={setTab} items={[
        { value: 'receipts', label: 'Notas de entrada' }, { value: 'orders', label: 'Pedidos' },
        { value: 'suppliers', label: 'Fornecedores' }
      ]} />
      {tab === 'suppliers' && <AbaFornecedores />}
      {tab === 'receipts' && <AbaNotas key={version} />}
      {tab === 'orders' && <AbaPedidos key={version} onEdit={(order) => setOrderDraft(order)} onReceive={(order) => setReceiptDraft({
        supplierId: order.supplierId, purchaseOrderId: order.id,
        items: order.items.filter((i) => i.quantity > i.receivedQuantity).map((i) => ({
          productId: i.productId, quantity: String(i.quantity - i.receivedQuantity), unitCost: escreverDecimal(i.unitCost), lotNumber: '', expirationDate: '', manufactureDate: ''
        }))
      })} />}

      {receiptDraft && (
        <FormularioDaNota draft={receiptDraft} suppliers={suppliers.data ?? []}
          onClose={() => setReceiptDraft(null)} onSaved={() => { setReceiptDraft(null); setTab('receipts'); bump() }} />
      )}
      {orderDraft && (
        <FormularioDoPedido draft={orderDraft === 'novo' ? null : orderDraft} suppliers={suppliers.data ?? []}
          onClose={() => setOrderDraft(null)} onSaved={() => { setOrderDraft(null); setTab('orders'); bump() }} />
      )}
    </Layout>
  )
}
