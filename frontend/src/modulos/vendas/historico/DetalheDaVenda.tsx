import { useState } from 'react'
import { Printer, RotateCcw, XCircle } from 'lucide-react'
import { Carregando, MensagemDeErro, Modal, Selo, Tabela } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarData, formatarDataHora, formatarDinheiro } from '@/comum/utils/formato'
import { formasDePagamento, situacoesDaVenda, situacoesFiscais, tiposDeReceita } from '@/comum/utils/rotulos'
import { vendasApi } from '../api'
import { imprimirComprovante } from '../comprovante'
import { DevolucaoDaVenda } from './DevolucaoDaVenda'
import { corDaSituacao } from './situacoes'

export const DetalheDaVenda = ({ saleNumber, onClose, onChanged }: { saleNumber: string; onClose: () => void; onChanged: () => void }) => {
  const sale = useConsulta(() => vendasApi.comprovante(saleNumber), [saleNumber])
  const [mode, setMode] = useState<'cancellation' | 'return' | null>(null)
  const { busy, error, run } = useAcao()
  const s = sale.data
  const canAct = s && (s.status === 'completed' || s.status === 'partially_returned')
  const hasReturns = s?.items?.some((item) => item.returnedQuantity > 0)

  return (
    <Modal open title={`Venda #${saleNumber}`} onClose={onClose} size="lg" footer={s && <>
      {canAct && !hasReturns && <button type="button" className="btn btn-outline-danger me-auto" onClick={() => setMode('cancellation')}><XCircle size={16} />Cancelar venda</button>}
      {canAct && <button type="button" className={`btn btn-outline-secondary ${hasReturns ? 'me-auto' : ''}`} onClick={() => setMode('return')}><RotateCcw size={16} />Devolver itens</button>}
      <button type="button" className="btn btn-outline-secondary" disabled={busy} onClick={() => void run(() => imprimirComprovante(saleNumber))}><Printer size={16} />Imprimir</button>
      <button type="button" className="btn btn-primary" onClick={onClose}>Fechar</button>
    </>}>
      <MensagemDeErro message={sale.error || error} />
      {!s ? sale.loading && <Carregando /> : (
        <>
          <div className="d-flex flex-wrap gap-3 small text-secondary mb-3">
            <span>{formatarDataHora(s.soldAt)}</span>
            <span>Cliente: {s.customerName ?? 'Consumidor'}</span>
            <Selo tone={corDaSituacao[s.status]}>{situacoesDaVenda[s.status]}</Selo>
            <span>NFC-e: {situacoesFiscais[s.fiscalStatus ?? ''] ?? '—'}</span>
          </div>
          {s.cancelReason && <div className="callout danger">Cancelada em {formatarDataHora(s.cancelledAt)}: {s.cancelReason}</div>}
          <Tabela>
            <thead><tr><th>Produto</th><th>Lote</th><th className="num">Qtd.</th><th className="num">Preço</th><th className="num">Descontos</th><th className="num">Total</th><th className="num">Custo</th></tr></thead>
            <tbody>
              {s.items.map((item) => (
                <tr key={item.id}>
                  <td>{item.productName}{item.campaignName && <div className="muted">Campanha: {item.campaignName}</div>}</td>
                  <td className="muted">{item.lotNumber}<div>{formatarData(item.expirationDate)}</div></td>
                  <td className="num">{item.quantity}{item.returnedQuantity > 0 && <div className="small text-danger">{item.returnedQuantity} devolvido(s)</div>}</td>
                  <td className="num">{formatarDinheiro(item.unitPrice)}</td>
                  <td className="num">{formatarDinheiro(item.campaignDiscountAmount + item.discountAmount + item.saleDiscountAmount)}</td>
                  <td className="num">{formatarDinheiro(item.lineTotal)}</td>
                  <td className="num muted">{formatarDinheiro(item.unitCost * item.quantity)}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr><td colSpan={5}>Total (subtotal {formatarDinheiro(s.subtotal)} − descontos {formatarDinheiro(s.discountTotal)})</td><td className="num">{formatarDinheiro(s.total)}</td><td className="num">{formatarDinheiro(s.costTotal)}</td></tr>
            </tfoot>
          </Tabela>
          <div className="row mt-3 g-3">
            <div className="col-md-6">
              <h6>Pagamento</h6>
              {s.payments.map((p, index) => (
                <div key={index} className="small">
                  {formasDePagamento[p.method]} {formatarDinheiro(p.amount)}
                  {p.method === 'dinheiro' && p.changeGiven > 0 && <> · recebido {formatarDinheiro(p.amountReceived)}, troco {formatarDinheiro(p.changeGiven)}</>}
                  {p.installments > 1 && <> · {p.installments}x</>}
                  {p.authorizationCode && <> · aut. {p.authorizationCode}</>}
                </div>
              ))}
            </div>
            {s.prescription && (
              <div className="col-md-6">
                <h6>Receita retida</h6>
                <div className="small">
                  {tiposDeReceita[s.prescription.prescriptionType]} {s.prescription.prescriptionNumber && `nº ${s.prescription.prescriptionNumber}`}<br />
                  {s.prescription.prescriberName} · {s.prescription.prescriberCouncil} {s.prescription.prescriberCouncilNumber}/{s.prescription.prescriberUf} · {formatarData(s.prescription.issueDate)}<br />
                  Paciente: {s.prescription.patientName} · Comprador: {s.prescription.buyerName}
                </div>
              </div>
            )}
          </div>
          {s.returns.length > 0 && (
            <>
              <h6 className="mt-3">Cancelamentos e devoluções</h6>
              {s.returns.map((r) => (
                <div key={r.returnNumber} className="small">
                  #{r.returnNumber} · {r.kind === 'cancellation' ? 'Cancelamento' : 'Devolução'} em {formatarDataHora(r.createdAt)} · {formasDePagamento[r.refundMethod]} {formatarDinheiro(r.refundAmount)} · {r.reason}
                </div>
              ))}
            </>
          )}
        </>
      )}
      {s && mode && (
        <DevolucaoDaVenda sale={s} mode={mode} onClose={() => setMode(null)} onDone={() => { setMode(null); void sale.reload(); onChanged() }} />
      )}
    </Modal>
  )
}
