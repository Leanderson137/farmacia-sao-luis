import { useEffect, useState } from 'react'
import { Download, Printer, RotateCcw, XCircle } from 'lucide-react'
import { printReceipt } from '@/utils/printReceipt'
import Layout from '@/components/Layout'
import { Badge, Card, Empty, ErrorMessage, Field, FilterBar, Loading, Modal, PageHeader, Table } from '@/components/ui'
import { useAction, useApi } from '@/hooks/useApi'
import { downloadCsv, salesApi, type Row } from '@/services/adminApi'
import {
  addDays, date, dateTime, fiscalStatusLabels, money, paymentLabels, prescriptionTypeLabels, saleStatusLabels, today
} from '@/utils/format'

const statusTone: Record<string, 'green' | 'red' | 'yellow' | 'gray'> = {
  completed: 'green', cancelled: 'red', partially_returned: 'yellow', returned: 'gray'
}

const SalesHistory = () => {
  const [filters, setFilters] = useState({ start: addDays(today(), -7), end: today(), status: '', search: '' })
  const [applied, setApplied] = useState(filters)
  const { data, loading, error } = useApi(() => salesApi.list(applied), [applied])
  const [selected, setSelected] = useState<number | null>(null)
  const [version, setVersion] = useState(0)

  const rows = data ?? []
  const valid = rows.filter((row) => row.status !== 'cancelled')
  const total = valid.reduce((sum, row) => sum + row.total, 0)
  const cost = valid.reduce((sum, row) => sum + row.costTotal, 0)

  return (
    <Layout>
      <PageHeader
        title="Histórico de vendas"
        actions={<button type="button" className="btn btn-outline-secondary" disabled={!rows.length} onClick={() => downloadCsv('vendas.csv', [
          { key: 'saleNumber', label: 'Venda' }, { key: 'soldAt', label: 'Data' }, { key: 'status', label: 'Status' },
          { key: 'total', label: 'Total' }, { key: 'costTotal', label: 'Custo' }, { key: 'paymentMethods', label: 'Pagamento' }
        ], rows)}><Download size={16} />Exportar</button>}
      />
      <FilterBar>
        <Field label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Field>
        <Field label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Field>
        <Field label="Situação">
          <select className="form-select" value={filters.status} onChange={(e) => setFilters({ ...filters, status: e.target.value })}>
            <option value="">Todas</option>
            {Object.entries(saleStatusLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Field>
        <Field label="Nº da venda ou CPF"><input className="form-control" value={filters.search} onChange={(e) => setFilters({ ...filters, search: e.target.value })} onKeyDown={(e) => { if (e.key === 'Enter') setApplied(filters) }} /></Field>
        <button type="button" className="btn btn-primary" onClick={() => setApplied({ ...filters })}>Filtrar</button>
        <div className="ms-auto small text-secondary align-self-center">
          {valid.length} venda(s) · {money(total)} · lucro bruto {money(total - cost)}
        </div>
      </FilterBar>
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : rows.length === 0 ? <Empty>Nenhuma venda no período.</Empty> : (
          <Table>
            <thead><tr><th>Venda</th><th>Data</th><th>Cliente</th><th>Pagamento</th><th>Situação</th><th>NFC-e</th><th className="num">Total</th><th className="num">Lucro bruto</th></tr></thead>
            <tbody>
              {rows.map((row) => (
                <tr key={`${row.id}-${version}`} className="clickable" onClick={() => setSelected(row.saleNumber)}>
                  <td className="fw-medium">#{row.saleNumber}</td>
                  <td className="muted">{dateTime(row.soldAt)}</td>
                  <td>{row.customerName ?? <span className="muted">Consumidor</span>}</td>
                  <td className="muted">{String(row.paymentMethods ?? '').split(', ').map((m) => paymentLabels[m] ?? m).join(', ')}</td>
                  <td><Badge tone={statusTone[row.status]}>{saleStatusLabels[row.status]}</Badge></td>
                  <td className="muted">{fiscalStatusLabels[row.fiscalStatus] ?? '—'}</td>
                  <td className="num">{money(row.total)}</td>
                  <td className="num">{row.status === 'cancelled' ? '—' : money(row.total - row.costTotal)}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      {selected !== null && (
        <SaleDetail saleNumber={selected} onClose={() => setSelected(null)} onChanged={() => { setVersion((v) => v + 1); setApplied({ ...applied }) }} />
      )}
    </Layout>
  )
}

const SaleDetail = ({ saleNumber, onClose, onChanged }: { saleNumber: number; onClose: () => void; onChanged: () => void }) => {
  const sale = useApi(() => salesApi.receipt(saleNumber), [saleNumber])
  const [mode, setMode] = useState<'cancellation' | 'return' | null>(null)
  const s = sale.data
  const canAct = s && (s.status === 'completed' || s.status === 'partially_returned')
  const hasReturns = s?.items?.some((item: Row) => item.returnedQuantity > 0)

  return (
    <Modal open title={`Venda #${saleNumber}`} onClose={onClose} size="lg" footer={s && <>
      {canAct && !hasReturns && <button type="button" className="btn btn-outline-danger me-auto" onClick={() => setMode('cancellation')}><XCircle size={16} />Cancelar venda</button>}
      {canAct && <button type="button" className={`btn btn-outline-secondary ${hasReturns ? 'me-auto' : ''}`} onClick={() => setMode('return')}><RotateCcw size={16} />Devolver itens</button>}
      <button type="button" className="btn btn-outline-secondary" onClick={() => void printReceipt(saleNumber)}><Printer size={16} />Imprimir</button>
      <button type="button" className="btn btn-primary" onClick={onClose}>Fechar</button>
    </>}>
      <ErrorMessage message={sale.error} />
      {!s ? <Loading /> : (
        <>
          <div className="d-flex flex-wrap gap-3 small text-secondary mb-3">
            <span>{dateTime(s.soldAt)}</span>
            <span>Cliente: {s.customerName ?? 'Consumidor'}</span>
            <Badge tone={statusTone[s.status]}>{saleStatusLabels[s.status]}</Badge>
            <span>NFC-e: {fiscalStatusLabels[s.fiscalStatus] ?? '—'}</span>
          </div>
          {s.cancelReason && <div className="callout danger">Cancelada em {dateTime(s.cancelledAt)}: {s.cancelReason}</div>}
          <Table>
            <thead><tr><th>Produto</th><th>Lote</th><th className="num">Qtd.</th><th className="num">Preço</th><th className="num">Descontos</th><th className="num">Total</th><th className="num">Custo</th></tr></thead>
            <tbody>
              {s.items.map((item: Row) => (
                <tr key={item.id}>
                  <td>{item.productName}{item.campaignName && <div className="muted">Campanha: {item.campaignName}</div>}</td>
                  <td className="muted">{item.lotNumber}<div>{date(item.expirationDate)}</div></td>
                  <td className="num">{item.quantity}{item.returnedQuantity > 0 && <div className="small text-danger">{item.returnedQuantity} devolvido(s)</div>}</td>
                  <td className="num">{money(item.unitPrice)}</td>
                  <td className="num">{money(item.campaignDiscountAmount + item.discountAmount + item.saleDiscountAmount)}</td>
                  <td className="num">{money(item.lineTotal)}</td>
                  <td className="num muted">{money(item.unitCost * item.quantity)}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr><td colSpan={5}>Total (subtotal {money(s.subtotal)} − descontos {money(s.discountTotal)})</td><td className="num">{money(s.total)}</td><td className="num">{money(s.costTotal)}</td></tr>
            </tfoot>
          </Table>
          <div className="row mt-3 g-3">
            <div className="col-md-6">
              <h6>Pagamento</h6>
              {s.payments.map((p: Row, index: number) => (
                <div key={index} className="small">
                  {paymentLabels[p.method]} {money(p.amount)}
                  {p.method === 'dinheiro' && p.changeGiven > 0 && <> · recebido {money(p.amountReceived)}, troco {money(p.changeGiven)}</>}
                  {p.installments > 1 && <> · {p.installments}x</>}
                  {p.authorizationCode && <> · aut. {p.authorizationCode}</>}
                </div>
              ))}
            </div>
            {s.prescription && (
              <div className="col-md-6">
                <h6>Receita retida</h6>
                <div className="small">
                  {prescriptionTypeLabels[s.prescription.prescriptionType]} {s.prescription.prescriptionNumber && `nº ${s.prescription.prescriptionNumber}`}<br />
                  {s.prescription.prescriberName} · {s.prescription.prescriberCouncil} {s.prescription.prescriberCouncilNumber}/{s.prescription.prescriberUf} · {date(s.prescription.issueDate)}<br />
                  Paciente: {s.prescription.patientName} · Comprador: {s.prescription.buyerName}
                </div>
              </div>
            )}
          </div>
          {s.returns.length > 0 && (
            <>
              <h6 className="mt-3">Cancelamentos e devoluções</h6>
              {s.returns.map((r: Row) => (
                <div key={r.returnNumber} className="small">
                  #{r.returnNumber} · {r.kind === 'cancellation' ? 'Cancelamento' : 'Devolução'} em {dateTime(r.createdAt)} · {paymentLabels[r.refundMethod]} {money(r.refundAmount)} · {r.reason}
                </div>
              ))}
            </>
          )}
        </>
      )}
      {s && mode && (
        <ReturnModal sale={s} mode={mode} onClose={() => setMode(null)} onDone={() => { setMode(null); void sale.reload(); onChanged() }} />
      )}
    </Modal>
  )
}

const ReturnModal = ({ sale, mode, onClose, onDone }: { sale: Row; mode: 'cancellation' | 'return'; onClose: () => void; onDone: () => void }) => {
  const method = sale.payments[0]?.method
  const [form, setForm] = useState({
    reason: '',
    refundMethod: method === 'dinheiro' ? 'dinheiro' : method === 'pix' ? 'pix' : 'estorno_cartao',
    restockAll: true
  })
  const [items, setItems] = useState<Record<string, { quantity: number; restock: boolean }>>({})
  const { busy, error, run } = useAction()

  useEffect(() => {
    setItems(Object.fromEntries(sale.items.map((item: Row) => [item.id, { quantity: 0, restock: true }])))
  }, [sale])

  const refund = mode === 'cancellation'
    ? sale.total
    : sale.items.reduce((sum: number, item: Row) => sum + (item.lineTotal / item.quantity) * (items[item.id]?.quantity ?? 0), 0)

  const submit = async () => {
    const payload: Row = { kind: mode, reason: form.reason, refundMethod: form.refundMethod }
    if (mode === 'cancellation') payload.restockAll = form.restockAll
    else payload.items = Object.entries(items).filter(([, value]) => value.quantity > 0).map(([saleItemId, value]) => ({ saleItemId, ...value }))
    const result = await run(() => salesApi.createReturn(sale.id, payload))
    if (result) onDone()
  }

  return (
    <Modal open title={mode === 'cancellation' ? `Cancelar venda #${sale.saleNumber}` : `Devolução da venda #${sale.saleNumber}`} onClose={onClose} size="lg" footer={<>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Voltar</button>
      <button type="button" className="btn btn-danger" onClick={() => void submit()} disabled={busy || !form.reason || refund <= 0}>
        {busy ? 'Registrando...' : `Confirmar e reembolsar ${money(refund)}`}
      </button>
    </>}>
      <ErrorMessage message={error} />
      {mode === 'return' && (
        <Table>
          <thead><tr><th>Produto</th><th className="num">Vendido</th><th className="num">Já devolvido</th><th>Devolver</th><th>Volta ao estoque?</th></tr></thead>
          <tbody>
            {sale.items.map((item: Row) => {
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
        </Table>
      )}
      {mode === 'cancellation' && (
        <div className="form-check mb-3">
          <input id="restock-all" type="checkbox" className="form-check-input" checked={form.restockAll} onChange={(e) => setForm({ ...form, restockAll: e.target.checked })} />
          <label htmlFor="restock-all" className="form-check-label">Devolver todos os itens ao estoque (lotes de origem)</label>
        </div>
      )}
      <div className="form-grid mt-3">
        <Field label="Motivo *" className="span-2"><input className="form-control" value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} /></Field>
        <Field label="Reembolso">
          <select className="form-select" value={form.refundMethod} onChange={(e) => setForm({ ...form, refundMethod: e.target.value })}>
            <option value="dinheiro">Dinheiro (sai do caixa da loja)</option>
            <option value="pix">Pix (sai da conta bancária)</option>
            <option value="estorno_cartao">Estorno no cartão/Pix (abate contas a receber)</option>
          </select>
        </Field>
      </div>
      <p className="small text-secondary mb-0">Itens vencidos não voltam ao estoque. Itens que não voltam ao estoque entram como perda no resultado.</p>
    </Modal>
  )
}

export default SalesHistory
