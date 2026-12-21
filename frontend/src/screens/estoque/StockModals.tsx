import { useEffect, useState } from 'react'
import { ErrorMessage, Field, Modal } from '@/components/ui'
import { lotsApi, movementsApi, type Row } from '@/services/adminApi'
import { useAction } from '@/hooks/useApi'
import { date, lossReasonLabels, money, parseDecimal } from '@/utils/format'

export type LotAction = 'adjustment' | 'loss' | 'discard' | 'edit'

const titles: Record<LotAction, string> = {
  adjustment: 'Ajustar saldo do lote', loss: 'Registrar perda', discard: 'Descartar lote', edit: 'Editar lote'
}

export const LotActionModal = ({ open, lot, action, onClose, onSaved }: {
  open: boolean; lot: Row | null; action: LotAction; onClose: () => void; onSaved: () => void
}) => {
  const [form, setForm] = useState({ quantity: '', newQuantity: '', lossReason: 'avaria', reason: '', lotNumber: '', expirationDate: '', manufactureDate: '', unitCost: '' })
  const { busy, error, setError, run } = useAction()
  useEffect(() => {
    if (open && lot) {
      setForm({
        quantity: '', newQuantity: String(lot.quantity), lossReason: action === 'discard' ? 'vencimento' : 'avaria', reason: '',
        lotNumber: lot.lotNumber, expirationDate: lot.expirationDate ?? '', manufactureDate: lot.manufactureDate ?? '',
        unitCost: String(lot.unitCost ?? '').replace('.', ',')
      })
      setError('')
    }
  }, [open, lot, action, setError])
  if (!lot) return null
  const set = (key: keyof typeof form, value: string) => setForm((current) => ({ ...current, [key]: value }))
  const delta = action === 'adjustment' ? Number(form.newQuantity || 0) - lot.quantity : 0

  const save = async () => {
    const result = await run(async () => {
      if (action === 'discard') return lotsApi.discard(lot.id, { lossReason: form.lossReason, reason: form.reason })
      if (action === 'edit') {
        return lotsApi.update(lot.id, {
          lotNumber: form.lotNumber, expirationDate: form.expirationDate, manufactureDate: form.manufactureDate || null,
          unitCost: parseDecimal(form.unitCost)
        })
      }
      return movementsApi.create({
        lotId: lot.id, type: action, quantity: Number(form.quantity), newQuantity: Number(form.newQuantity),
        lossReason: action === 'loss' ? form.lossReason : undefined, reason: form.reason
      })
    })
    if (result) onSaved()
  }

  return (
    <Modal open={open} title={titles[action]} onClose={onClose} size="sm" footer={<>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
      <button type="button" className={`btn ${action === 'discard' || action === 'loss' ? 'btn-danger' : 'btn-primary'}`} onClick={() => void save()} disabled={busy}>
        {busy ? 'Salvando...' : 'Confirmar'}
      </button>
    </>}>
      <p className="small text-secondary">
        Lote <strong>{lot.lotNumber}</strong> · validade {date(lot.expirationDate)} · saldo atual <strong>{lot.quantity}</strong> · custo {money(lot.unitCost)}
      </p>
      <ErrorMessage message={error} />
      {action === 'adjustment' && (
        <>
          <Field label="Novo saldo do lote *" hint={`Diferença registrada: ${delta > 0 ? '+' : ''}${delta}`}>
            <input type="number" min={0} className="form-control" value={form.newQuantity} onChange={(e) => set('newQuantity', e.target.value)} />
          </Field>
          <Field label="Motivo do ajuste *"><input className="form-control" value={form.reason} onChange={(e) => set('reason', e.target.value)} /></Field>
        </>
      )}
      {action === 'loss' && (
        <Field label="Quantidade *"><input type="number" min={1} max={lot.quantity} className="form-control" value={form.quantity} onChange={(e) => set('quantity', e.target.value)} /></Field>
      )}
      {(action === 'loss' || action === 'discard') && (
        <Field label="Motivo da perda *">
          <select className="form-select" value={form.lossReason} onChange={(e) => set('lossReason', e.target.value)}>
            {Object.entries(lossReasonLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Field>
      )}
      {(action === 'loss' || action === 'discard') && (
        <Field label="Observação"><input className="form-control" value={form.reason} onChange={(e) => set('reason', e.target.value)} /></Field>
      )}
      {action === 'discard' && <div className="callout danger mb-0">Todo o saldo ({lot.quantity}) será baixado como perda e o lote ficará bloqueado.</div>}
      {action === 'edit' && (
        <>
          <Field label="Número do lote"><input className="form-control" value={form.lotNumber} onChange={(e) => set('lotNumber', e.target.value.toUpperCase())} /></Field>
          <Field label="Validade"><input type="date" className="form-control" value={form.expirationDate} onChange={(e) => set('expirationDate', e.target.value)} /></Field>
          <Field label="Fabricação"><input type="date" className="form-control" value={form.manufactureDate} onChange={(e) => set('manufactureDate', e.target.value)} /></Field>
          <Field label="Custo unitário (R$)" hint="A correção de custo fica registrada na auditoria."><input className="form-control" value={form.unitCost} onChange={(e) => set('unitCost', e.target.value)} /></Field>
        </>
      )}
    </Modal>
  )
}
