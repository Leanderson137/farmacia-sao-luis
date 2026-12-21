import { useEffect, useState } from 'react'
import { FileInput, Plus, Send, Trash2, Undo2, X } from 'lucide-react'
import Layout from '@/components/Layout'
import ProductPicker from '@/components/ProductPicker'
import Suppliers from '@/screens/compras/Suppliers'
import { Badge, Card, Empty, ErrorMessage, Field, FilterBar, Loading, Modal, PageHeader, Table, Tabs } from '@/components/ui'
import { useAction, useApi } from '@/hooks/useApi'
import { catalogApi, purchasesApi, suppliersApi, type Row } from '@/services/adminApi'
import { addDays, date, dateTime, money, parseDecimal, today } from '@/utils/format'

type TabKey = 'receipts' | 'orders' | 'suppliers'

const orderStatus: Record<string, { label: string; tone: 'gray' | 'blue' | 'yellow' | 'green' | 'red' }> = {
  draft: { label: 'Rascunho', tone: 'gray' }, sent: { label: 'Enviado', tone: 'blue' }, partial: { label: 'Recebido parcial', tone: 'yellow' },
  received: { label: 'Recebido', tone: 'green' }, cancelled: { label: 'Cancelado', tone: 'red' }
}

const Purchases = () => {
  const [tab, setTab] = useState<TabKey>('receipts')
  const suppliers = useApi(() => suppliersApi.list(), [tab])
  const [receiptDraft, setReceiptDraft] = useState<Row | null>(null)
  const [orderDraft, setOrderDraft] = useState<Row | null>(null)
  const [version, setVersion] = useState(0)
  const bump = () => setVersion((v) => v + 1)

  const noSuppliers = suppliers.data && suppliers.data.length === 0

  return (
    <Layout>
      <PageHeader title="Compras"
        actions={<>
          <button type="button" className="btn btn-outline-primary" onClick={() => setOrderDraft({ items: [] })} disabled={!suppliers.data?.length}><Plus size={16} />Novo pedido</button>
          <button type="button" className="btn btn-primary" onClick={() => setReceiptDraft({ items: [] })} disabled={!suppliers.data?.length}><FileInput size={16} />Lançar nota de entrada</button>
        </>} />
      {noSuppliers && tab !== 'suppliers' && <div className="callout warning">Cadastre um fornecedor na aba Fornecedores antes de lançar compras.</div>}
      <Tabs value={tab} onChange={setTab} items={[
        { value: 'receipts', label: 'Notas de entrada' }, { value: 'orders', label: 'Pedidos' },
        { value: 'suppliers', label: 'Fornecedores' }
      ]} />
      {tab === 'suppliers' && <Suppliers />}
      {tab === 'receipts' && <ReceiptsTab key={version} />}
      {tab === 'orders' && <OrdersTab key={version} onEdit={(order) => setOrderDraft(order)} onReceive={(order) => setReceiptDraft({
        supplierId: order.supplierId, purchaseOrderId: order.id,
        items: order.items.filter((i: Row) => i.quantity > i.receivedQuantity).map((i: Row) => ({
          productId: i.productId, quantity: String(i.quantity - i.receivedQuantity), unitCost: String(i.unitCost).replace('.', ','), lotNumber: '', expirationDate: '', manufactureDate: ''
        }))
      })} />}

      {receiptDraft && (
        <ReceiptForm draft={receiptDraft} suppliers={suppliers.data ?? []}
          onClose={() => setReceiptDraft(null)} onSaved={() => { setReceiptDraft(null); setTab('receipts'); bump() }} />
      )}
      {orderDraft && (
        <OrderForm draft={orderDraft} suppliers={suppliers.data ?? []}
          onClose={() => setOrderDraft(null)} onSaved={() => { setOrderDraft(null); setTab('orders'); bump() }} />
      )}
    </Layout>
  )
}

// ---------------- Notas de entrada ----------------

const ReceiptsTab = () => {
  const [range, setRange] = useState({ start: addDays(today(), -60), end: today() })
  const { data, loading, error, reload } = useApi(() => purchasesApi.receipts(range), [range.start, range.end])
  const [selected, setSelected] = useState<string | null>(null)
  return (
    <>
      <FilterBar>
        <Field label="Emissão de"><input type="date" className="form-control" value={range.start} onChange={(e) => setRange({ ...range, start: e.target.value })} /></Field>
        <Field label="Até"><input type="date" className="form-control" value={range.end} onChange={(e) => setRange({ ...range, end: e.target.value })} /></Field>
      </FilterBar>
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : (data ?? []).length === 0 ? <Empty>Nenhuma nota lançada no período.</Empty> : (
          <Table>
            <thead><tr><th>Entrada</th><th>Nota</th><th>Fornecedor</th><th>Emissão</th><th>Lançada em</th><th className="num">Total</th><th /></tr></thead>
            <tbody>
              {(data ?? []).map((row) => (
                <tr key={row.id} className="clickable" onClick={() => setSelected(row.id)}>
                  <td>#{row.receiptNumber}</td>
                  <td className="fw-medium">NF {row.invoiceNumber}{row.invoiceSeries && `/${row.invoiceSeries}`}{row.orderNumber && <div className="muted">Pedido #{row.orderNumber}</div>}</td>
                  <td>{row.supplierName}</td>
                  <td>{date(row.issueDate)}</td>
                  <td className="muted">{dateTime(row.receivedAt)}</td>
                  <td className="num">{money(row.total)}</td>
                  <td>{row.status === 'cancelled' && <Badge tone="red">Estornada</Badge>}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      {selected && <ReceiptDetail id={selected} onClose={() => setSelected(null)} onChanged={() => void reload()} />}
    </>
  )
}

const ReceiptDetail = ({ id, onClose, onChanged }: { id: string; onClose: () => void; onChanged: () => void }) => {
  const { data, reload } = useApi(() => purchasesApi.receipt(id), [id])
  const [cancelReason, setCancelReason] = useState('')
  const [confirmCancel, setConfirmCancel] = useState(false)
  const action = useAction()
  const cancel = async () => {
    const result = await action.run(() => purchasesApi.cancelReceipt(id, { reason: cancelReason }))
    if (result) { setConfirmCancel(false); void reload(); onChanged() }
  }
  return (
    <Modal open title={data ? `NF ${data.invoiceNumber} · ${data.supplierName}` : 'Nota de entrada'} onClose={onClose} size="lg" footer={data && <>
      {data.status === 'posted' && <button type="button" className="btn btn-outline-danger me-auto" onClick={() => setConfirmCancel(true)}><Undo2 size={16} />Estornar nota</button>}
      <button type="button" className="btn btn-primary" onClick={onClose}>Fechar</button>
    </>}>
      {!data ? <Loading /> : (
        <>
          <ErrorMessage message={action.error} />
          {data.status === 'cancelled' && <div className="callout danger">Nota estornada. {data.notes}</div>}
          <p className="small text-secondary">Emissão {date(data.issueDate)} · lançada em {dateTime(data.receivedAt)}{data.invoiceKey && <> · chave {data.invoiceKey}</>}</p>
          <Table>
            <thead><tr><th>Produto</th><th>Lote</th><th>Validade</th><th className="num">Qtd.</th><th className="num">Custo na nota</th><th className="num">Custo final</th><th className="num">Total</th></tr></thead>
            <tbody>
              {data.items.map((item: Row) => (
                <tr key={item.id}><td>{item.productName}</td><td>{item.lotNumber}</td><td>{date(item.expirationDate)}</td><td className="num">{item.quantity}</td>
                  <td className="num">{money(item.invoiceUnitCost)}</td><td className="num">{money(item.landedUnitCost)}</td><td className="num">{money(item.total)}</td></tr>
              ))}
            </tbody>
            <tfoot>
              <tr><td colSpan={6}>Produtos {money(data.productsTotal)} + frete {money(data.freight)} + outras {money(data.otherCosts)} − desconto {money(data.discount)}</td><td className="num">{money(data.total)}</td></tr>
            </tfoot>
          </Table>
          <h6 className="mt-3">Parcelas (contas a pagar)</h6>
          {data.payables.map((p: Row) => (
            <div key={p.id} className="small">{date(p.dueDate)} · {money(p.amount)} · {p.status === 'paid' ? 'paga' : p.status === 'cancelled' ? 'cancelada' : `em aberto ${money(p.amount - p.paidAmount)}`}</div>
          ))}
          {confirmCancel && (
            <div className="callout danger mt-3">
              <Field label="Motivo do estorno *"><input className="form-control" value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} /></Field>
              <p className="mb-2">O estoque recebido sai dos lotes e as parcelas em aberto são canceladas. Só funciona se os lotes ainda tiverem o saldo e nada tiver sido pago.</p>
              <button type="button" className="btn btn-danger btn-sm" disabled={!cancelReason || action.busy} onClick={() => void cancel()}>Confirmar estorno</button>
            </div>
          )}
        </>
      )}
    </Modal>
  )
}

interface ReceiptLine { productId: string; lotNumber: string; expirationDate: string; manufactureDate: string; quantity: string; unitCost: string }
const emptyLine = (): ReceiptLine => ({ productId: '', lotNumber: '', expirationDate: '', manufactureDate: '', quantity: '', unitCost: '' })

const ReceiptForm = ({ draft, suppliers, onClose, onSaved }: {
  draft: Row; suppliers: Row[]; onClose: () => void; onSaved: () => void
}) => {
  // Preço Fábrica da CMED por produto: o distribuidor não pode cobrar acima dele.
  const factoryPrices = useApi(() => catalogApi.factoryPrices())
  const [head, setHead] = useState({
    supplierId: draft.supplierId ?? suppliers[0]?.id ?? '', purchaseOrderId: draft.purchaseOrderId ?? '',
    invoiceNumber: '', invoiceSeries: '1', invoiceKey: '', issueDate: today(), freight: '', otherCosts: '', discount: '', notes: ''
  })
  const [lines, setLines] = useState<ReceiptLine[]>(draft.items?.length ? draft.items : [emptyLine()])
  const [installmentCount, setInstallmentCount] = useState(1)
  const [installments, setInstallments] = useState<Array<{ dueDate: string; amount: string }>>([])
  const action = useAction()

  const supplier = suppliers.find((s) => s.id === head.supplierId)
  const productsTotal = lines.reduce((sum, line) => sum + Number(line.quantity || 0) * parseDecimal(line.unitCost || '0'), 0)
  const total = Math.max(0, productsTotal + parseDecimal(head.freight || '0') + parseDecimal(head.otherCosts || '0') - parseDecimal(head.discount || '0'))
  const factor = productsTotal > 0 ? total / productsTotal : 1

  useEffect(() => {
    const terms = supplier?.paymentTermsDays ?? 30
    const cents = Math.round(total * 100)
    setInstallments(Array.from({ length: installmentCount }, (_, index) => {
      const part = index === installmentCount - 1 ? cents - Math.floor(cents / installmentCount) * (installmentCount - 1) : Math.floor(cents / installmentCount)
      const step = installmentCount === 1 ? terms : Math.round(terms * (index + 1))
      return { dueDate: addDays(head.issueDate, installmentCount === 1 ? terms : step), amount: (part / 100).toFixed(2).replace('.', ',') }
    }))
  }, [installmentCount, total, head.issueDate, supplier?.paymentTermsDays])

  const setLine = (index: number, patch: Partial<ReceiptLine>) => setLines((current) => current.map((line, i) => i === index ? { ...line, ...patch } : line))

  const save = async () => {
    const result = await action.run(() => purchasesApi.createReceipt({
      ...head,
      purchaseOrderId: head.purchaseOrderId || undefined,
      freight: parseDecimal(head.freight || '0'), otherCosts: parseDecimal(head.otherCosts || '0'), discount: parseDecimal(head.discount || '0'),
      items: lines.filter((line) => line.productId).map((line) => ({
        ...line, manufactureDate: line.manufactureDate || undefined, quantity: Number(line.quantity), unitCost: parseDecimal(line.unitCost)
      })),
      installments: installments.map((part) => ({ dueDate: part.dueDate, amount: parseDecimal(part.amount) }))
    }))
    if (result) onSaved()
  }

  return (
    <Modal open title="Lançar nota fiscal de entrada" onClose={onClose} size="xl" footer={<>
      <span className="me-auto small text-secondary">Produtos {money(productsTotal)} · Total da nota <strong>{money(total)}</strong></span>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
      <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>{action.busy ? 'Lançando...' : 'Lançar nota e dar entrada'}</button>
    </>}>
      <ErrorMessage message={action.error} />
      <div className="form-grid">
        <Field label="Fornecedor *" className="span-2">
          <select className="form-select" value={head.supplierId} onChange={(e) => setHead({ ...head, supplierId: e.target.value })} disabled={Boolean(draft.purchaseOrderId)}>
            {suppliers.map((s) => <option key={s.id} value={s.id}>{s.tradeName || s.legalName}</option>)}
          </select>
        </Field>
        <Field label="Número da NF *"><input className="form-control" value={head.invoiceNumber} onChange={(e) => setHead({ ...head, invoiceNumber: e.target.value.replace(/\D/g, '') })} /></Field>
        <Field label="Série"><input className="form-control" value={head.invoiceSeries} onChange={(e) => setHead({ ...head, invoiceSeries: e.target.value })} /></Field>
        <Field label="Emissão *"><input type="date" className="form-control" value={head.issueDate} onChange={(e) => setHead({ ...head, issueDate: e.target.value })} /></Field>
        <Field label="Chave de acesso (44 dígitos)" className="span-2"><input className="form-control" value={head.invoiceKey} onChange={(e) => setHead({ ...head, invoiceKey: e.target.value.replace(/\D/g, '').slice(0, 44) })} /></Field>
        <Field label="Frete (R$)"><input className="form-control" value={head.freight} onChange={(e) => setHead({ ...head, freight: e.target.value })} inputMode="decimal" /></Field>
        <Field label="Outras despesas (R$)"><input className="form-control" value={head.otherCosts} onChange={(e) => setHead({ ...head, otherCosts: e.target.value })} inputMode="decimal" /></Field>
        <Field label="Desconto (R$)"><input className="form-control" value={head.discount} onChange={(e) => setHead({ ...head, discount: e.target.value })} inputMode="decimal" /></Field>
      </div>

      <h6 className="mt-2">Itens da nota</h6>
      <Table>
        <thead><tr><th style={{ minWidth: 240 }}>Produto</th><th>Lote</th><th>Validade</th><th>Fabricação</th><th style={{ width: 90 }}>Qtd.</th><th style={{ width: 120 }}>Custo un.</th><th className="num">Custo final</th><th /></tr></thead>
        <tbody>
          {lines.map((line, index) => (
            <tr key={index}>
              <td><ProductPicker includeInactive value={line.productId} onChange={(productId, product) => setLine(index, { productId, unitCost: line.unitCost || (product?.lastCost ? String(product.lastCost).replace('.', ',') : '') })} /></td>
              <td><input className="form-control form-control-sm" value={line.lotNumber} onChange={(e) => setLine(index, { lotNumber: e.target.value.toUpperCase() })} /></td>
              <td><input type="date" className="form-control form-control-sm" value={line.expirationDate} onChange={(e) => setLine(index, { expirationDate: e.target.value })} /></td>
              <td><input type="date" className="form-control form-control-sm" value={line.manufactureDate} onChange={(e) => setLine(index, { manufactureDate: e.target.value })} /></td>
              <td><input type="number" min={1} className="form-control form-control-sm" value={line.quantity} onChange={(e) => setLine(index, { quantity: e.target.value })} /></td>
              <td>
                <input className="form-control form-control-sm" value={line.unitCost} onChange={(e) => setLine(index, { unitCost: e.target.value })} inputMode="decimal" />
                {(() => {
                  const ceiling = factoryPrices.data?.[line.productId]?.pf
                  return ceiling !== undefined && line.unitCost && parseDecimal(line.unitCost) > ceiling + 0.005
                    ? <div className="over-ceiling" title="Preço Fábrica da lista da CMED">Acima do PF ({money(ceiling)})</div>
                    : null
                })()}
              </td>
              <td className="num small">{line.unitCost ? money(parseDecimal(line.unitCost) * factor) : '—'}</td>
              <td><button type="button" className="ui-icon-button" aria-label="Remover item" onClick={() => setLines(lines.length > 1 ? lines.filter((_, i) => i !== index) : [emptyLine()])}><Trash2 size={16} /></button></td>
            </tr>
          ))}
        </tbody>
      </Table>
      <button type="button" className="btn btn-sm btn-outline-secondary mt-2" onClick={() => setLines([...lines, emptyLine()])}><Plus size={14} />Adicionar item</button>
      <p className="small text-secondary mt-2">O custo final rateia frete, outras despesas e desconto proporcionalmente ao valor de cada item. É esse custo que vai para o lote e para o lucro das vendas.</p>

      <h6 className="mt-3">Pagamento</h6>
      <div className="d-flex gap-3 flex-wrap align-items-end">
        <Field label="Parcelas" className="w-auto">
          <select className="form-select" value={installmentCount} onChange={(e) => setInstallmentCount(Number(e.target.value))}>
            {[1, 2, 3, 4, 5, 6].map((n) => <option key={n} value={n}>{n}x</option>)}
          </select>
        </Field>
        {installments.map((part, index) => (
          <div key={index} className="d-flex gap-1 align-items-end">
            <Field label={`Vencimento ${index + 1}`} className="w-auto"><input type="date" className="form-control" value={part.dueDate} onChange={(e) => setInstallments(installments.map((p, i) => i === index ? { ...p, dueDate: e.target.value } : p))} /></Field>
            <Field label="Valor" className="w-auto"><input className="form-control" style={{ width: 110 }} value={part.amount} onChange={(e) => setInstallments(installments.map((p, i) => i === index ? { ...p, amount: e.target.value } : p))} /></Field>
          </div>
        ))}
      </div>
    </Modal>
  )
}

// ---------------- Pedidos ----------------

const OrdersTab = ({ onEdit, onReceive }: { onEdit: (order: Row) => void; onReceive: (order: Row) => void }) => {
  const [status, setStatus] = useState('')
  const { data, loading, error, reload } = useApi(() => purchasesApi.orders({ status }), [status])
  const [selected, setSelected] = useState<string | null>(null)
  return (
    <>
      <FilterBar>
        <Field label="Situação">
          <select className="form-select" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">Todas</option>
            {Object.entries(orderStatus).map(([value, s]) => <option key={value} value={value}>{s.label}</option>)}
          </select>
        </Field>
      </FilterBar>
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : (data ?? []).length === 0 ? <Empty>Nenhum pedido.</Empty> : (
          <Table>
            <thead><tr><th>Pedido</th><th>Fornecedor</th><th>Situação</th><th>Previsão</th><th className="num">Itens</th><th className="num">Total</th><th>Criado</th></tr></thead>
            <tbody>
              {(data ?? []).map((row) => (
                <tr key={row.id} className="clickable" onClick={() => setSelected(row.id)}>
                  <td className="fw-medium">#{row.orderNumber}</td><td>{row.supplierName}</td>
                  <td><Badge tone={orderStatus[row.status].tone}>{orderStatus[row.status].label}</Badge></td>
                  <td>{date(row.expectedDate)}</td><td className="num">{row.itemCount}</td><td className="num">{money(row.total)}</td>
                  <td className="muted">{dateTime(row.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      {selected && <OrderDetail id={selected} onClose={() => setSelected(null)} onChanged={() => void reload()}
        onEdit={(order) => { setSelected(null); onEdit(order) }} onReceive={(order) => { setSelected(null); onReceive(order) }} />}
    </>
  )
}

const OrderDetail = ({ id, onClose, onChanged, onEdit, onReceive }: {
  id: string; onClose: () => void; onChanged: () => void; onEdit: (order: Row) => void; onReceive: (order: Row) => void
}) => {
  const { data, reload } = useApi(() => purchasesApi.order(id), [id])
  const action = useAction()
  const act = async (fn: () => Promise<unknown>) => { const result = await action.run(fn); if (result) { void reload(); onChanged() } }
  const copyText = () => {
    if (!data) return
    const text = [`Pedido #${data.orderNumber} - Farmácia São Luís`, ...data.items.map((i: Row) => `${i.quantity} x ${i.productName}${i.barcode ? ` (EAN ${i.barcode})` : ''}`)].join('\n')
    void navigator.clipboard.writeText(text)
  }
  return (
    <Modal open title={data ? `Pedido #${data.orderNumber} · ${data.supplierName}` : 'Pedido'} onClose={onClose} size="lg" footer={data && <>
      {['draft', 'sent', 'partial'].includes(data.status) && <button type="button" className="btn btn-outline-danger me-auto" onClick={() => void act(() => purchasesApi.cancelOrder(id))}><X size={16} />Cancelar pedido</button>}
      <button type="button" className="btn btn-outline-secondary" onClick={copyText}>Copiar lista</button>
      {data.status === 'draft' && <button type="button" className="btn btn-outline-secondary" onClick={() => onEdit(data)}>Editar</button>}
      {data.status === 'draft' && <button type="button" className="btn btn-outline-primary" onClick={() => void act(() => purchasesApi.sendOrder(id))}><Send size={16} />Marcar como enviado</button>}
      {['draft', 'sent', 'partial'].includes(data.status) && <button type="button" className="btn btn-primary" onClick={() => onReceive(data)}>Receber mercadoria</button>}
    </>}>
      <ErrorMessage message={action.error} />
      {!data ? <Loading /> : (
        <Table>
          <thead><tr><th>Produto</th><th className="num">Pedido</th><th className="num">Recebido</th><th className="num">Custo</th><th className="num">Total</th></tr></thead>
          <tbody>
            {data.items.map((item: Row) => (
              <tr key={item.id}><td>{item.productName}</td><td className="num">{item.quantity}</td><td className="num">{item.receivedQuantity}</td><td className="num">{money(item.unitCost)}</td><td className="num">{money(item.total)}</td></tr>
            ))}
          </tbody>
          <tfoot><tr><td colSpan={4}>Total</td><td className="num">{money(data.total)}</td></tr></tfoot>
        </Table>
      )}
    </Modal>
  )
}

const OrderForm = ({ draft, suppliers, onClose, onSaved }: { draft: Row; suppliers: Row[]; onClose: () => void; onSaved: () => void }) => {
  const [supplierId, setSupplierId] = useState(draft.supplierId ?? suppliers[0]?.id ?? '')
  const [expectedDate, setExpectedDate] = useState(draft.expectedDate ?? '')
  const [notes, setNotes] = useState(draft.notes ?? '')
  const [items, setItems] = useState<Array<{ productId: string; quantity: string; unitCost: string }>>(
    draft.items?.length ? draft.items.map((i: Row) => ({ productId: i.productId, quantity: String(i.quantity), unitCost: String(i.unitCost ?? '').replace('.', ',') })) : [{ productId: '', quantity: '', unitCost: '' }]
  )
  const action = useAction()
  const total = items.reduce((sum, i) => sum + Number(i.quantity || 0) * parseDecimal(i.unitCost || '0'), 0)
  const save = async () => {
    const result = await action.run(() => purchasesApi.saveOrder(draft.id ?? null, {
      supplierId, expectedDate: expectedDate || undefined, notes,
      items: items.filter((i) => i.productId).map((i) => ({ productId: i.productId, quantity: Number(i.quantity), unitCost: parseDecimal(i.unitCost || '0') }))
    }))
    if (result) onSaved()
  }
  return (
    <Modal open title={draft.id ? `Editar pedido #${draft.orderNumber}` : 'Novo pedido de compra'} onClose={onClose} size="lg" footer={<>
      <span className="me-auto small text-secondary">Total estimado {money(total)}</span>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
      <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>Salvar rascunho</button>
    </>}>
      <ErrorMessage message={action.error} />
      <div className="form-grid">
        <Field label="Fornecedor *" className="span-2">
          <select className="form-select" value={supplierId} onChange={(e) => setSupplierId(e.target.value)}>
            {suppliers.map((s) => <option key={s.id} value={s.id}>{s.tradeName || s.legalName}</option>)}
          </select>
        </Field>
        <Field label="Previsão de entrega"><input type="date" className="form-control" value={expectedDate} onChange={(e) => setExpectedDate(e.target.value)} /></Field>
      </div>
      <Table>
        <thead><tr><th>Produto</th><th style={{ width: 100 }}>Qtd.</th><th style={{ width: 130 }}>Custo un.</th><th /></tr></thead>
        <tbody>
          {items.map((item, index) => (
            <tr key={index}>
              <td><ProductPicker includeInactive value={item.productId} onChange={(productId, product) => setItems(items.map((it, i) => i === index ? { ...it, productId, unitCost: it.unitCost || String(product?.lastCost ?? '').replace('.', ',') } : it))} /></td>
              <td><input type="number" min={1} className="form-control form-control-sm" value={item.quantity} onChange={(e) => setItems(items.map((it, i) => i === index ? { ...it, quantity: e.target.value } : it))} /></td>
              <td><input className="form-control form-control-sm" value={item.unitCost} onChange={(e) => setItems(items.map((it, i) => i === index ? { ...it, unitCost: e.target.value } : it))} /></td>
              <td><button type="button" className="ui-icon-button" aria-label="Remover" onClick={() => setItems(items.length > 1 ? items.filter((_, i) => i !== index) : [{ productId: '', quantity: '', unitCost: '' }])}><Trash2 size={16} /></button></td>
            </tr>
          ))}
        </tbody>
      </Table>
      <button type="button" className="btn btn-sm btn-outline-secondary mt-2" onClick={() => setItems([...items, { productId: '', quantity: '', unitCost: '' }])}><Plus size={14} />Adicionar item</button>
      <Field label="Observações" className="mt-3"><textarea className="form-control" rows={2} value={notes} onChange={(e) => setNotes(e.target.value)} /></Field>
    </Modal>
  )
}

export default Purchases
