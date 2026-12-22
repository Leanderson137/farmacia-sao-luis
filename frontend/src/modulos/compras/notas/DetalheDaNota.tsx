import { useState } from 'react'
import { Undo2 } from 'lucide-react'
import { Campo, Carregando, MensagemDeErro, Modal, Tabela } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarData, formatarDataHora, formatarDinheiro } from '@/comum/utils/formato'
import { notasApi } from '../api'

export const DetalheDaNota = ({ id, onClose, onChanged }: { id: string; onClose: () => void; onChanged: () => void }) => {
  const { data, loading, error, reload } = useConsulta(() => notasApi.buscar(id), [id])
  const [cancelReason, setCancelReason] = useState('')
  const [confirmCancel, setConfirmCancel] = useState(false)
  const action = useAcao()
  const cancel = async () => {
    const result = await action.run(() => notasApi.estornar(id, cancelReason))
    if (result) { setConfirmCancel(false); void reload(); onChanged() }
  }
  return (
    <Modal open title={data ? `NF ${data.invoiceNumber} · ${data.supplierName}` : 'Nota de entrada'} onClose={onClose} size="lg" footer={data && <>
      {data.status === 'posted' && <button type="button" className="btn btn-outline-danger me-auto" onClick={() => setConfirmCancel(true)}><Undo2 size={16} />Estornar nota</button>}
      <button type="button" className="btn btn-primary" onClick={onClose}>Fechar</button>
    </>}>
      <MensagemDeErro message={action.error || error} />
      {!data ? loading && <Carregando /> : (
        <>
          {data.status === 'cancelled' && <div className="callout danger">Nota estornada. {data.notes}</div>}
          <p className="small text-secondary">Emissão {formatarData(data.issueDate)} · lançada em {formatarDataHora(data.receivedAt)}{data.invoiceKey && <> · chave {data.invoiceKey}</>}</p>
          <Tabela>
            <thead><tr><th>Produto</th><th>Lote</th><th>Validade</th><th className="num">Qtd.</th><th className="num">Custo na nota</th><th className="num">Custo final</th><th className="num">Total</th></tr></thead>
            <tbody>
              {data.items.map((item) => (
                <tr key={item.id}><td>{item.productName}</td><td>{item.lotNumber}</td><td>{formatarData(item.expirationDate)}</td><td className="num">{item.quantity}</td>
                  <td className="num">{formatarDinheiro(item.invoiceUnitCost)}</td><td className="num">{formatarDinheiro(item.landedUnitCost)}</td><td className="num">{formatarDinheiro(item.total)}</td></tr>
              ))}
            </tbody>
            <tfoot>
              <tr><td colSpan={6}>Produtos {formatarDinheiro(data.productsTotal)} + frete {formatarDinheiro(data.freight)} + outras {formatarDinheiro(data.otherCosts)} − desconto {formatarDinheiro(data.discount)}</td><td className="num">{formatarDinheiro(data.total)}</td></tr>
            </tfoot>
          </Tabela>
          <h6 className="mt-3">Parcelas (contas a pagar)</h6>
          {data.payables.map((p) => (
            <div key={p.id} className="small">{formatarData(p.dueDate)} · {formatarDinheiro(p.amount)} · {p.status === 'paid' ? 'paga' : p.status === 'cancelled' ? 'cancelada' : `em aberto ${formatarDinheiro(p.amount - p.paidAmount)}`}</div>
          ))}
          {confirmCancel && (
            <div className="callout danger mt-3">
              <Campo label="Motivo do estorno *"><input className="form-control" value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} /></Campo>
              <p className="mb-2">O estoque recebido sai dos lotes e as parcelas em aberto são canceladas. Só funciona se os lotes ainda tiverem o saldo e nada tiver sido pago.</p>
              <button type="button" className="btn btn-danger btn-sm" disabled={!cancelReason || action.busy} onClick={() => void cancel()}>Confirmar estorno</button>
            </div>
          )}
        </>
      )}
    </Modal>
  )
}
