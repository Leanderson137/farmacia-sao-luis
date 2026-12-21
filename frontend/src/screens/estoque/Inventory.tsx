import { useEffect, useState } from 'react'
import { ClipboardCheck, Plus } from 'lucide-react'
import { Badge, Card, Empty, ErrorMessage, Field, Loading, Modal, SectionBar, Table, Money } from '@/components/ui'
import { useAction, useApi } from '@/hooks/useApi'
import { inventoryApi, productsApi, type Row } from '@/services/adminApi'
import { date, dateTime } from '@/utils/format'

const statusInfo: Record<string, { label: string; tone: 'blue' | 'green' | 'gray' }> = {
  open: { label: 'Em contagem', tone: 'blue' }, closed: { label: 'Encerrado', tone: 'green' }, cancelled: { label: 'Cancelado', tone: 'gray' }
}

const Inventory = () => {
  const { data, loading, error, reload } = useApi(() => inventoryApi.list())
  const categories = useApi(() => productsApi.categories())
  const [creating, setCreating] = useState(false)
  const [form, setForm] = useState({ description: '', categoryId: '' })
  const [openId, setOpenId] = useState<string | null>(null)
  const action = useAction()
  const hasOpen = (data ?? []).some((row) => row.status === 'open')

  const create = async () => {
    const result = await action.run(() => inventoryApi.create({ description: form.description, categoryId: form.categoryId || undefined }))
    if (result) { setCreating(false); void reload(); setOpenId(result.id) }
  }

  return (
    <>
      <SectionBar hint="Contagem física do estoque por lote. Ao encerrar, as diferenças viram ajustes de inventário."
        actions={<button type="button" className="btn btn-primary" disabled={hasOpen} onClick={() => { setForm({ description: `Inventário ${new Date().toLocaleDateString('pt-BR')}`, categoryId: '' }); action.setError(''); setCreating(true) }}>
          <Plus size={16} />Novo inventário
        </button>} />
      {hasOpen && <div className="callout info">Há um inventário em contagem. Vendas continuam liberadas: a diferença é aplicada sobre o saldo atual, sem desfazer o que foi vendido durante a contagem.</div>}
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : (data ?? []).length === 0 ? <Empty>Nenhum inventário realizado.</Empty> : (
          <Table>
            <thead><tr><th>Nº</th><th>Descrição</th><th>Escopo</th><th>Situação</th><th className="num">Contados</th><th className="num">Diferença (custo)</th><th>Início</th><th>Encerramento</th></tr></thead>
            <tbody>
              {(data ?? []).map((row) => (
                <tr key={row.id} className="clickable" onClick={() => setOpenId(row.id)}>
                  <td>#{row.countNumber}</td><td className="fw-medium">{row.description}</td><td className="muted">{row.categoryName ?? 'Todo o estoque'}</td>
                  <td><Badge tone={statusInfo[row.status].tone}>{statusInfo[row.status].label}</Badge></td>
                  <td className="num">{row.countedCount}/{row.itemCount}</td><td className="num"><Money value={row.differenceValue} signed /></td>
                  <td className="muted">{dateTime(row.startedAt)}</td>
                  <td className="muted">{row.closedAt ? dateTime(row.closedAt) : '—'}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Modal open={creating} title="Novo inventário" onClose={() => setCreating(false)} size="sm" footer={<>
        <button type="button" className="btn btn-outline-secondary" onClick={() => setCreating(false)}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void create()} disabled={action.busy}>Iniciar contagem</button>
      </>}>
        <ErrorMessage message={action.error} />
        <Field label="Descrição *"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Field>
        <Field label="Escopo" hint="Inventários por categoria facilitam a contagem cíclica.">
          <select className="form-select" value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })}>
            <option value="">Todo o estoque</option>
            {(categories.data ?? []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </Field>
      </Modal>
      {openId && <CountSheet id={openId} onClose={() => setOpenId(null)} onChanged={() => void reload()} />}
    </>
  )
}

const CountSheet = ({ id, onClose, onChanged }: { id: string; onClose: () => void; onChanged: () => void }) => {
  const { data, reload } = useApi(() => inventoryApi.get(id), [id])
  const [counts, setCounts] = useState<Record<string, string>>({})
  const [search, setSearch] = useState('')
  const [onlyDiff, setOnlyDiff] = useState(false)
  const [zeroUncounted, setZeroUncounted] = useState(false)
  const action = useAction()
  const editable = data?.status === 'open'

  useEffect(() => {
    if (data) setCounts(Object.fromEntries(data.items.map((item: Row) => [item.id, item.countedQuantity === null ? '' : String(item.countedQuantity)])))
  }, [data])

  const dirty = data ? data.items.filter((item: Row) => (counts[item.id] ?? '') !== (item.countedQuantity === null ? '' : String(item.countedQuantity))) : []
  const save = async () => {
    if (!dirty.length) return true
    const result = await action.run(() => inventoryApi.saveCounts(id, {
      items: dirty.map((item: Row) => ({ itemId: item.id, countedQuantity: counts[item.id] === '' ? null : Number(counts[item.id]) }))
    }))
    if (result) { void reload(); onChanged() }
    return Boolean(result)
  }
  const close = async () => {
    if (!(await save())) return
    const result = await action.run(() => inventoryApi.close(id, { zeroUncounted }))
    if (result) { void reload(); onChanged() }
  }
  const cancel = async () => {
    const result = await action.run(() => inventoryApi.cancel(id))
    if (result) { void reload(); onChanged() }
  }

  const term = search.toLowerCase()
  const rows = (data?.items ?? []).filter((item: Row) => {
    if (term && !`${item.productName} ${item.lotNumber} ${item.barcode ?? ''}`.toLowerCase().includes(term)) return false
    if (onlyDiff) {
      const value = counts[item.id]
      return value !== '' && Number(value) !== item.systemQuantity
    }
    return true
  })
  // Com milhares de lotes, a tabela mostra 200 por vez; a busca encontra os demais.
  const VISIBLE = 200
  const visible = rows.slice(0, VISIBLE)

  return (
    <Modal open title={data ? `Inventário #${data.countNumber} · ${data.description}` : 'Inventário'} onClose={onClose} size="xl" footer={data && editable && <>
      <button type="button" className="btn btn-outline-danger me-auto" onClick={() => void cancel()} disabled={action.busy}>Cancelar inventário</button>
      <div className="form-check me-3">
        <input id="zero" type="checkbox" className="form-check-input" checked={zeroUncounted} onChange={(e) => setZeroUncounted(e.target.checked)} />
        <label htmlFor="zero" className="form-check-label small">Zerar lotes não contados</label>
      </div>
      <button type="button" className="btn btn-outline-primary" onClick={() => void save()} disabled={action.busy || !dirty.length}>Salvar contagem ({dirty.length})</button>
      <button type="button" className="btn btn-primary" onClick={() => void close()} disabled={action.busy}><ClipboardCheck size={16} />Encerrar e ajustar estoque</button>
    </>}>
      <ErrorMessage message={action.error} />
      {!data ? <Loading /> : (
        <>
          <div className="d-flex gap-3 flex-wrap align-items-end mb-3">
            <Field label="Buscar produto, lote ou bipar código" className="w-auto flex-grow-1"><input className="form-control" value={search} onChange={(e) => setSearch(e.target.value)} autoFocus /></Field>
            <div className="form-check mb-3">
              <input id="diff" type="checkbox" className="form-check-input" checked={onlyDiff} onChange={(e) => setOnlyDiff(e.target.checked)} />
              <label htmlFor="diff" className="form-check-label">Só com diferença</label>
            </div>
            <div className="small text-secondary mb-3">{data.countedCount}/{data.itemCount} contados · diferença <Money value={data.differenceValue} signed /></div>
          </div>
          <div style={{ maxHeight: '55vh', overflowY: 'auto' }}>
            <Table>
              <thead><tr><th>Produto</th><th>Lote</th><th>Validade</th><th className="num">Sistema</th><th style={{ width: 120 }}>Contado</th><th className="num">Diferença</th></tr></thead>
              <tbody>
                {visible.map((item: Row) => {
                  const value = counts[item.id] ?? ''
                  const diff = value === '' ? null : Number(value) - item.systemQuantity
                  return (
                    <tr key={item.id}>
                      <td>{item.productName}</td><td>{item.lotNumber}</td><td>{date(item.expirationDate)}</td>
                      <td className="num">{item.systemQuantity}</td>
                      <td>{editable ? <input type="number" min={0} className="form-control form-control-sm" value={value} onChange={(e) => setCounts({ ...counts, [item.id]: e.target.value })} /> : (item.countedQuantity ?? '—')}</td>
                      <td className={`num ${diff ? (diff < 0 ? 'text-danger' : 'text-success') : ''}`}>{diff === null ? '—' : `${diff > 0 ? '+' : ''}${diff}`}</td>
                    </tr>
                  )
                })}
              </tbody>
            </Table>
          </div>
          {rows.length > VISIBLE && <p className="small text-secondary mt-2 mb-0">Mostrando {VISIBLE} de {rows.length} lotes. Busque o produto ou bipe o código para encontrar os demais.</p>}
        </>
      )}
    </Modal>
  )
}

export default Inventory
