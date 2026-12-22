import { useState } from 'react'
import { Campo, MensagemDeErro, Modal, Tabela } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { formatarDinheiro } from '@/comum/utils/formato'
import { vendasApi } from '../api'
import type { ComprovanteResponse, DevolucaoRequest } from '../tipos'

export const DevolucaoDaVenda = ({ sale, mode, onClose, onDone }: { sale: ComprovanteResponse; mode: 'cancellation' | 'return'; onClose: () => void; onDone: () => void }) => {
  const method = sale.payments[0]?.method
  const [form, setForm] = useState({
    reason: '',
    refundMethod: method === 'dinheiro' ? 'dinheiro' : method === 'pix' ? 'pix' : 'estorno_cartao',
    restockAll: true
  })
  const [items, setItems] = useState<Record<string, { quantity: number; restock: boolean }>>(
    () => Object.fromEntries(sale.items.map((item) => [item.id, { quantity: 0, restock: true }])))
  const { busy, error, run } = useAcao()

  const refund = mode === 'cancellation'
    ? sale.total
    : sale.items.reduce((sum, item) => sum + (item.lineTotal / item.quantity) * (items[item.id]?.quantity ?? 0), 0)

  const submit = async () => {
    const payload: DevolucaoRequest = {
      kind: mode, reason: form.reason, refundMethod: form.refundMethod,
      ...(mode === 'cancellation'
        ? { restockAll: form.restockAll }
        : { items: Object.entries(items).filter(([, value]) => value.quantity > 0).map(([saleItemId, value]) => ({ saleItemId, ...value })) })
    }
    const result = await run(() => vendasApi.devolver(sale.id, payload))
    if (result) onDone()
  }

  return (
    <Modal open title={mode === 'cancellation' ? `Cancelar venda #${sale.saleNumber}` : `Devolução da venda #${sale.saleNumber}`} onClose={onClose} size="lg" footer={<>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Voltar</button>
      <button type="button" className="btn btn-danger" onClick={() => void submit()} disabled={busy || !form.reason || refund <= 0}>
        {busy ? 'Registrando...' : `Confirmar e reembolsar ${formatarDinheiro(refund)}`}
      </button>
    </>}>
      <MensagemDeErro message={error} />
      {mode === 'return' && (
        <Tabela>
          <thead><tr><th>Produto</th><th className="num">Vendido</th><th className="num">Já devolvido</th><th>Devolver</th><th>Volta ao estoque?</th></tr></thead>
          <tbody>
            {sale.items.map((item) => {
              const max = item.quantity - item.returnedQuantity
              return (
                <tr key={item.id}>
                  <td>{item.productName}<div className="muted">Lote {item.lotNumber}</div></td>
                  <td className="num">{item.quantity}</td>
                  <td className="num">{item.returnedQuantity}</td>
                  <td style={{ width: 110 }}>
                    <input type="number" min={0} max={max} className="form-control form-control-sm" disabled={max === 0}
                      value={items[item.id]?.quantity ?? 0}
                      onChange={(e) => setItems({ ...items, [item.id]: { ...items[item.id], quantity: Math.min(max, Math.max(0, Number(e.target.value))) } })} />
                  </td>
                  <td>
                    <div className="form-check">
                      <input id={`restock-${item.id}`} type="checkbox" className="form-check-input" checked={items[item.id]?.restock ?? true}
                        onChange={(e) => setItems({ ...items, [item.id]: { ...items[item.id], restock: e.target.checked } })} />
                      <label htmlFor={`restock-${item.id}`} className="form-check-label small">Sim (embalagem íntegra)</label>
                    </div>
                  </td>
                </tr>
              )
            })}
          </tbody>
        </Tabela>
      )}
      {mode === 'cancellation' && (
        <div className="form-check mb-3">
          <input id="restock-all" type="checkbox" className="form-check-input" checked={form.restockAll} onChange={(e) => setForm({ ...form, restockAll: e.target.checked })} />
          <label htmlFor="restock-all" className="form-check-label">Devolver todos os itens ao estoque (lotes de origem)</label>
        </div>
      )}
      <div className="form-grid mt-3">
        <Campo label="Motivo *" className="span-2"><input className="form-control" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} /></Campo>
        <Campo label="Reembolso">
          <select className="form-select" value={form.refundMethod} onChange={(e) => setForm({ ...form, refundMethod: e.target.value })}>
            <option value="dinheiro">Dinheiro (sai do caixa da loja)</option>
            <option value="pix">Pix (sai da conta bancária)</option>
            <option value="estorno_cartao">Estorno no cartão/Pix (abate contas a receber)</option>
          </select>
        </Campo>
      </div>
      <p className="small text-secondary mb-0">Itens vencidos não voltam ao estoque. Itens que não voltam ao estoque entram como perda no resultado.</p>
    </Modal>
  )
}
