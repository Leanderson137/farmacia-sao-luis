import { Check, Printer } from 'lucide-react'
import { emCentavos } from '@/comum/utils/centavos'
import { imprimirComprovante } from '../../comprovante'
import type { VendaRegistradaResponse } from '../../tipos'
import { ValorEmDestaque } from '../componentes/ValorEmDestaque'
import type { Venda } from '../useVenda'

/** Depois de finalizar: o troco (ou o total) e a impressão do comprovante. */
export const VendaConcluida = ({ sale, run }: { sale: VendaRegistradaResponse; run: Venda['run'] }) => (
  <div className="pdv-done">
    <span className="pdv-done-icon"><Check size={28} strokeWidth={2.5} /></span>
    <h3>Venda {sale.saleNumber} registrada</h3>
    {sale.changeGiven > 0
      ? <p className="pdv-done-change">Troco<ValorEmDestaque cents={emCentavos(sale.changeGiven)} /></p>
      : <p className="pdv-done-change">Total<ValorEmDestaque cents={emCentavos(sale.total)} /></p>}
    <div className="pdv-done-actions">
      <button type="button" className="pdv-ghost" onClick={() => void run(() => imprimirComprovante(sale.saleNumber))}><Printer size={17} />Imprimir comprovante <kbd>F8</kbd></button>
    </div>
    <p className="pdv-done-next">Bipe o próximo produto para começar outra venda.</p>
  </div>
)
