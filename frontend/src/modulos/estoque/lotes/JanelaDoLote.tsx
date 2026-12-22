import { useState } from 'react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { escreverDecimal, formatarData, formatarDinheiro, lerDecimal } from '@/comum/utils/formato'
import { motivosDePerda } from '@/comum/utils/rotulos'
import type { LoteDoProdutoResponse } from '@/modulos/produtos'
import { lotesApi, movimentacoesApi } from '../api'

/** O lote como aparece no painel do produto ou na lista de validade (que não traz a fabricação). */
export type LoteParaAlterar = Pick<LoteDoProdutoResponse, 'id' | 'lotNumber' | 'expirationDate' | 'quantity' | 'unitCost'> & { manufactureDate?: string | null }

export type AcaoDoLote = 'adjustment' | 'loss' | 'discard' | 'edit'

const titulosDasAcoes: Record<AcaoDoLote, string> = {
  adjustment: 'Ajustar saldo do lote', loss: 'Registrar perda', discard: 'Descartar lote', edit: 'Editar lote'
}

/** Altera um lote: ajusta o saldo, registra perda, descarta ou corrige o cadastro. */
export const JanelaDoLote = ({ lot, action, onClose, onSaved }: {
  lot: LoteParaAlterar; action: AcaoDoLote; onClose: () => void; onSaved: () => void
}) => {
  const [form, setForm] = useState({
    quantity: '', newQuantity: String(lot.quantity), lossReason: action === 'discard' ? 'vencimento' : 'avaria', reason: '',
    lotNumber: lot.lotNumber, expirationDate: lot.expirationDate, manufactureDate: lot.manufactureDate ?? '', unitCost: escreverDecimal(lot.unitCost)
  })
  const { busy, error, run } = useAcao()
  const set = (key: keyof typeof form, value: string) => setForm((current) => ({ ...current, [key]: value }))
  const delta = action === 'adjustment' ? Number(form.newQuantity || 0) - lot.quantity : 0

  const save = async () => {
    const result = await run(async () => {
      if (action === 'discard') return lotesApi.descartar(lot.id, { lossReason: form.lossReason, reason: form.reason })
      if (action === 'edit') {
        return lotesApi.atualizar(lot.id, {
          lotNumber: form.lotNumber, expirationDate: form.expirationDate, manufactureDate: form.manufactureDate || null,
          unitCost: lerDecimal(form.unitCost)
        })
      }
      return movimentacoesApi.registrar({
        lotId: lot.id, type: action, reason: form.reason,
        ...(action === 'loss' ? { quantity: form.quantity, lossReason: form.lossReason } : { newQuantity: form.newQuantity })
      })
    })
    if (result) onSaved()
  }

  return (
    <Modal open title={titulosDasAcoes[action]} onClose={onClose} size="sm" footer={<>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
      <button type="button" className={`btn ${action === 'discard' || action === 'loss' ? 'btn-danger' : 'btn-primary'}`} onClick={() => void save()} disabled={busy}>
        {busy ? 'Salvando...' : 'Confirmar'}
      </button>
    </>}>
      <p className="small text-secondary">
        Lote <strong>{lot.lotNumber}</strong> · validade {formatarData(lot.expirationDate)} · saldo atual <strong>{lot.quantity}</strong> · custo {formatarDinheiro(lot.unitCost)}
      </p>
      <MensagemDeErro message={error} />
      {action === 'adjustment' && (
        <>
          <Campo label="Novo saldo do lote *" hint={`Diferença registrada: ${delta > 0 ? '+' : ''}${delta}`}>
            <input type="number" min={0} className="form-control" value={form.newQuantity} onChange={(e) => set('newQuantity', e.target.value)} />
          </Campo>
          <Campo label="Motivo do ajuste *"><input className="form-control" value={form.reason} onChange={(e) => set('reason', e.target.value)} /></Campo>
        </>
      )}
      {action === 'loss' && (
        <Campo label="Quantidade *"><input type="number" min={1} max={lot.quantity} className="form-control" value={form.quantity} onChange={(e) => set('quantity', e.target.value)} /></Campo>
      )}
      {(action === 'loss' || action === 'discard') && (
        <Campo label="Motivo da perda *">
          <select className="form-select" value={form.lossReason} onChange={(e) => set('lossReason', e.target.value)}>
            {Object.entries(motivosDePerda).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Campo>
      )}
      {(action === 'loss' || action === 'discard') && (
        <Campo label="Observação"><input className="form-control" value={form.reason} onChange={(e) => set('reason', e.target.value)} /></Campo>
      )}
      {action === 'discard' && <div className="callout danger mb-0">Todo o saldo ({lot.quantity}) será baixado como perda e o lote ficará bloqueado.</div>}
      {action === 'edit' && (
        <>
          <Campo label="Número do lote"><input className="form-control" value={form.lotNumber} onChange={(e) => set('lotNumber', e.target.value.toUpperCase())} /></Campo>
          <Campo label="Validade"><input type="date" className="form-control" value={form.expirationDate} onChange={(e) => set('expirationDate', e.target.value)} /></Campo>
          <Campo label="Fabricação"><input type="date" className="form-control" value={form.manufactureDate} onChange={(e) => set('manufactureDate', e.target.value)} /></Campo>
          <Campo label="Custo unitário (R$)" hint="A correção de custo fica registrada na auditoria."><input className="form-control" value={form.unitCost} onChange={(e) => set('unitCost', e.target.value)} /></Campo>
        </>
      )}
    </Modal>
  )
}
