import { useCallback, useState } from 'react'
import { ClipboardCheck } from 'lucide-react'
import { Campo, Carregando, Dinheiro, MensagemDeErro, Modal, Tabela } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { inventarioApi } from '../api'
import type { InventarioItemResponse } from '../tipos'
import { LinhaDaContagem } from './LinhaDaContagem'

/** Com milhares de lotes, a tabela mostra 200 por vez; a busca encontra os demais. */
const VISIVEIS = 200

/** Folha de um inventário: contar, salvar aos poucos e encerrar (as diferenças viram ajustes). */
export const FolhaDeContagem = ({ id, onClose, onChanged }: { id: string; onClose: () => void; onChanged: () => void }) => {
  const { data, loading, error, reload } = useConsulta(() => inventarioApi.buscar(id), [id])
  const [counts, setCounts] = useState<Record<string, string>>({})
  const [search, setSearch] = useState('')
  const [onlyDiff, setOnlyDiff] = useState(false)
  const [zeroUncounted, setZeroUncounted] = useState(false)
  const action = useAcao()
  const editable = data?.status === 'open'

  // Guarda só o que foi digitado; o resto vem do que já está salvo.
  const saved = (item: InventarioItemResponse) => item.countedQuantity === null ? '' : String(item.countedQuantity)
  const valueOf = (item: InventarioItemResponse) => counts[item.id] ?? saved(item)
  const setCount = useCallback((itemId: string, value: string) => setCounts((current) => ({ ...current, [itemId]: value })), [])
  const dirty = (data?.items ?? []).filter((item) => valueOf(item) !== saved(item))
  const save = async () => {
    if (!dirty.length) return true
    const result = await action.run(() => inventarioApi.salvarContagem(id, {
      items: dirty.map((item) => ({ itemId: item.id, countedQuantity: valueOf(item) === '' ? null : Number(valueOf(item)) }))
    }))
    if (result) { void reload(); onChanged() }
    return Boolean(result)
  }
  const close = async () => {
    if (!(await save())) return
    const result = await action.run(() => inventarioApi.encerrar(id, zeroUncounted))
    if (result) { void reload(); onChanged() }
  }
  const cancel = async () => {
    const result = await action.run(() => inventarioApi.cancelar(id))
    if (result) { void reload(); onChanged() }
  }

  const term = search.toLowerCase()
  const rows = (data?.items ?? []).filter((item) => {
    if (term && !`${item.productName} ${item.lotNumber} ${item.barcode ?? ''}`.toLowerCase().includes(term)) return false
    if (onlyDiff) {
      const value = valueOf(item)
      return value !== '' && Number(value) !== item.systemQuantity
    }
    return true
  })
  const visible = rows.slice(0, VISIVEIS)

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
      <MensagemDeErro message={action.error || error} />
      {!data ? loading && <Carregando /> : (
        <>
          <div className="d-flex gap-3 flex-wrap align-items-end mb-3">
            <Campo label="Buscar produto, lote ou bipar código" className="w-auto flex-grow-1"><input className="form-control" value={search} onChange={(e) => setSearch(e.target.value)} autoFocus /></Campo>
            <div className="form-check mb-3">
              <input id="diff" type="checkbox" className="form-check-input" checked={onlyDiff} onChange={(e) => setOnlyDiff(e.target.checked)} />
              <label htmlFor="diff" className="form-check-label">Só com diferença</label>
            </div>
            <div className="small text-secondary mb-3">{data.countedCount}/{data.itemCount} contados · diferença <Dinheiro value={data.differenceValue} signed /></div>
          </div>
          <div style={{ maxHeight: '55vh', overflowY: 'auto' }}>
            <Tabela>
              <thead><tr><th>Produto</th><th>Lote</th><th>Validade</th><th className="num">Sistema</th><th style={{ width: 120 }}>Contado</th><th className="num">Diferença</th></tr></thead>
              <tbody>
                {visible.map((item) => <LinhaDaContagem key={item.id} item={item} value={valueOf(item)} editable={editable} onChange={setCount} />)}
              </tbody>
            </Tabela>
          </div>
          {rows.length > VISIVEIS && <p className="small text-secondary mt-2 mb-0">Mostrando {VISIVEIS} de {rows.length} lotes. Busque o produto ou bipe o código para encontrar os demais.</p>}
        </>
      )}
    </Modal>
  )
}
