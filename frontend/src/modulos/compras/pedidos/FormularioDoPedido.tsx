import { useState } from 'react'
import { Plus, Trash2 } from 'lucide-react'
import { Campo, MensagemDeErro, Modal, Tabela } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { escreverDecimal, formatarDinheiro, lerDecimal } from '@/comum/utils/formato'
import { SeletorDeProduto } from '@/modulos/produtos'
import { pedidosApi } from '../api'
import type { FornecedorResponse, PedidoCompraDetalheResponse } from '../tipos'

export const FormularioDoPedido = ({ draft, suppliers, onClose, onSaved }: { draft: PedidoCompraDetalheResponse | null; suppliers: FornecedorResponse[]; onClose: () => void; onSaved: () => void }) => {
  const [supplierId, setSupplierId] = useState(draft?.supplierId ?? suppliers[0]?.id ?? '')
  const [expectedDate, setExpectedDate] = useState(draft?.expectedDate ?? '')
  const [notes, setNotes] = useState(draft?.notes ?? '')
  const [items, setItems] = useState<Array<{ productId: string; quantity: string; unitCost: string }>>(
    draft?.items.length ? draft.items.map((i) => ({ productId: i.productId, quantity: String(i.quantity), unitCost: escreverDecimal(i.unitCost) })) : [{ productId: '', quantity: '', unitCost: '' }]
  )
  const action = useAcao()
  const total = items.reduce((sum, i) => sum + Number(i.quantity || 0) * lerDecimal(i.unitCost || '0'), 0)
  const save = async () => {
    const dados = {
      supplierId, expectedDate: expectedDate || undefined, notes,
      items: items.filter((i) => i.productId).map((i) => ({ productId: i.productId, quantity: Number(i.quantity), unitCost: lerDecimal(i.unitCost || '0') }))
    }
    const result = await action.run(() => draft ? pedidosApi.atualizar(draft.id, dados) : pedidosApi.cadastrar(dados))
    if (result) onSaved()
  }
  return (
    <Modal open title={draft ? `Editar pedido #${draft.orderNumber}` : 'Novo pedido de compra'} onClose={onClose} size="lg" footer={<>
      <span className="me-auto small text-secondary">Total estimado {formatarDinheiro(total)}</span>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
      <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>Salvar rascunho</button>
    </>}>
      <MensagemDeErro message={action.error} />
      <div className="form-grid">
        <Campo label="Fornecedor *" className="span-2">
          <select className="form-select" value={supplierId} onChange={(e) => setSupplierId(e.target.value)}>
            {suppliers.map((s) => <option key={s.id} value={s.id}>{s.tradeName || s.legalName}</option>)}
          </select>
        </Campo>
        <Campo label="Previsão de entrega"><input type="date" className="form-control" value={expectedDate} onChange={(e) => setExpectedDate(e.target.value)} /></Campo>
      </div>
      <Tabela>
        <thead><tr><th>Produto</th><th style={{ width: 100 }}>Qtd.</th><th style={{ width: 130 }}>Custo un.</th><th /></tr></thead>
        <tbody>
          {items.map((item, index) => (
            <tr key={index}>
              <td><SeletorDeProduto includeInactive value={item.productId} onChange={(productId, product) => setItems(items.map((it, i) => i === index ? { ...it, productId, unitCost: it.unitCost || escreverDecimal(product?.lastCost) } : it))} /></td>
              <td><input type="number" min={1} className="form-control form-control-sm" value={item.quantity} onChange={(e) => setItems(items.map((it, i) => i === index ? { ...it, quantity: e.target.value } : it))} /></td>
              <td><input className="form-control form-control-sm" value={item.unitCost} onChange={(e) => setItems(items.map((it, i) => i === index ? { ...it, unitCost: e.target.value } : it))} /></td>
              <td><button type="button" className="ui-icon-button" aria-label="Remover" onClick={() => setItems(items.length > 1 ? items.filter((_, i) => i !== index) : [{ productId: '', quantity: '', unitCost: '' }])}><Trash2 size={16} /></button></td>
            </tr>
          ))}
        </tbody>
      </Tabela>
      <button type="button" className="btn btn-sm btn-outline-secondary mt-2" onClick={() => setItems([...items, { productId: '', quantity: '', unitCost: '' }])}><Plus size={14} />Adicionar item</button>
      <Campo label="Observações" className="mt-3"><textarea className="form-control" rows={2} value={notes} onChange={(e) => setNotes(e.target.value)} /></Campo>
    </Modal>
  )
}
