import { useState } from 'react'
import { MinusCircle, Pencil, SlidersHorizontal, Trash2 } from 'lucide-react'
import { Vazio } from '@/comum/componentes'
import { diasAte, prazoDeValidade } from '@/comum/utils/datas'
import { formatarData, formatarDinheiro } from '@/comum/utils/formato'
import type { LoteDoProdutoResponse, ProdutoDetalheResponse } from '@/modulos/produtos'
import type { AcaoDoLote } from '../lotes/JanelaDoLote'

const acoesDoLote: Array<{ type: AcaoDoLote; label: string; icon: typeof Pencil; danger?: boolean }> = [
  { type: 'adjustment', label: 'Ajustar quantidade', icon: SlidersHorizontal },
  { type: 'loss', label: 'Registrar perda', icon: MinusCircle },
  { type: 'edit', label: 'Editar lote', icon: Pencil },
  { type: 'discard', label: 'Descartar lote', icon: Trash2, danger: true }
]

export const temSaldo = (lot: LoteDoProdutoResponse): boolean => lot.quantity > 0 && lot.status !== 'discarded'

/** Os lotes em ordem de validade, com as ações de cada um. Zerados e descartados ficam escondidos até a pessoa pedir. */
export const LotesDoProduto = ({ product: p, onAction }: {
  product: ProdutoDetalheResponse; onAction: (lot: LoteDoProdutoResponse, type: AcaoDoLote) => void
}) => {
  const [showEmpty, setShowEmpty] = useState(false)
  const lots = p.lots.filter((lot) => showEmpty || temSaldo(lot))
  const hiddenLots = p.lots.length - p.lots.filter(temSaldo).length
  const biggest = Math.max(1, ...lots.map((lot) => lot.quantity))
  return (
    <>
      <p className="stk-note">Em ordem de validade: a venda sempre tira primeiro do lote que vence antes.</p>
      {lots.length === 0 ? <Vazio>Nenhum lote com saldo.</Vazio> : (
        <ul className="stk-lots">
          {lots.map((lot) => {
            const days = diasAte(lot.expirationDate)
            const tone = lot.status === 'discarded' ? 'gone' : days < 0 ? 'red' : days <= p.alertDaysBeforeExpiry ? 'red' : days <= 60 ? 'amber' : ''
            return (
              <li key={lot.id} className={`stk-lot ${tone}`}>
                <div className="stk-lot-id">
                  <strong>{lot.lotNumber}</strong>
                  <small>{lot.supplierName ?? lot.supplierLegalName ?? 'Sem fornecedor'}</small>
                </div>
                <div className="stk-lot-exp">
                  <span>{formatarData(lot.expirationDate)}</span>
                  <small>{lot.status === 'discarded' ? 'descartado' : prazoDeValidade(days)}</small>
                </div>
                <div className="stk-lot-qty">
                  <span className="stk-lot-bar"><span style={{ width: `${(lot.quantity / biggest) * 100}%` }} /></span>
                  <strong>{lot.quantity}</strong>
                </div>
                <div className="stk-lot-cost">{formatarDinheiro(lot.unitCost)}<small>por un.</small></div>
                <div className="stk-lot-tools">
                  {lot.status !== 'discarded' && acoesDoLote.map((a) => (
                    <button key={a.type} type="button" className={a.danger ? 'danger' : ''} title={a.label} aria-label={`${a.label} ${lot.lotNumber}`}
                      onClick={() => onAction(lot, a.type)} disabled={a.type === 'loss' && lot.quantity === 0}>
                      <a.icon size={15} strokeWidth={1.7} />
                    </button>
                  ))}
                </div>
              </li>
            )
          })}
        </ul>
      )}
      {hiddenLots > 0 && (
        <button type="button" className="stk-link" onClick={() => setShowEmpty(!showEmpty)}>
          {showEmpty ? 'Esconder lotes zerados e descartados' : `Mostrar ${hiddenLots} lote${hiddenLots === 1 ? '' : 's'} zerado${hiddenLots === 1 ? '' : 's'} ou descartado${hiddenLots === 1 ? '' : 's'}`}
        </button>
      )}
    </>
  )
}
