import { formatarDinheiro } from '@/comum/utils/formato'
import { lerPorcentagem } from '../calculos'
import { Opcao } from '../componentes/Opcao'
import { Pergunta } from '../componentes/Pergunta'
import { enterVaiParaOProximoCampo } from '../teclado'
import type { Venda } from '../useVenda'

const DESCONTOS_COMUNS = [5, 10, 15, 20]

/** Etapa do desconto: na venda inteira ou em um item específico. */
export const EtapaDesconto = ({ venda: { desconto, totais, items, carrinho, next } }: { venda: Venda }) => {
  const { mode, setMode, saleDiscount, setSaleDiscount, itemDiscounts, setItemDiscounts, noDiscount, pickDiscount } = desconto
  const { campaignDiscount, manualDiscount } = totais
  if (mode === 'ask') {
    return (
      <Pergunta title="Vai dar desconto?" hint={campaignDiscount > 0 ? <>As promoções já estão aplicadas: −{formatarDinheiro(campaignDiscount / 100)}.</> : undefined}>
        <div className="pdv-choices">
          <Opcao n={1} label="Sim" detail="Escolher a porcentagem" onClick={() => setMode('edit')} active={manualDiscount > 0} />
          <Opcao n={2} label="Não" detail="Seguir para o pagamento" onClick={noDiscount} autoFocus />
        </div>
      </Pergunta>
    )
  }
  return (
    <Pergunta title="Quanto de desconto?" hint="Escolha com as setas e aperte Enter, ou digite outra porcentagem.">
      <div className="pdv-chips">
        {DESCONTOS_COMUNS.map((value) => (
          <button key={value} type="button" className={`pdv-chip${saleDiscount === value ? ' active' : ''}`} onClick={() => pickDiscount(value)}>{value}%</button>
        ))}
        <label className="pdv-chip pdv-chip-input">
          <input value={DESCONTOS_COMUNS.includes(saleDiscount) ? '' : saleDiscount || ''} onChange={(event) => setSaleDiscount(lerPorcentagem(event.target.value))}
            inputMode="decimal" placeholder="Outro" aria-label="Outra porcentagem de desconto"
            onKeyDown={(event) => { if (event.key === 'Enter') { event.preventDefault(); next() } }} />%
        </label>
      </div>
      {manualDiscount > 0 && <p className="pdv-discount-value">Desconto de {formatarDinheiro(manualDiscount / 100)}</p>}
      <div className="pdv-text-actions">
        <button type="button" className="pdv-link" onClick={() => setItemDiscounts(!itemDiscounts)}>{itemDiscounts ? 'Ocultar desconto por item' : 'Desconto em um item específico'}</button>
        {manualDiscount > 0 && <button type="button" className="pdv-link" onClick={noDiscount}>Tirar o desconto</button>}
      </div>
      {itemDiscounts && (
        <div className="pdv-item-discounts" onKeyDown={(event) => enterVaiParaOProximoCampo(event, next)}>
          {items.map((line) => (
            <label key={line.product.id}>
              <span title={line.product.name}>{line.product.name}</span>
              <input value={line.discountPercent || ''} placeholder="0" inputMode="decimal"
                onChange={(event) => carrinho.setDiscount(line.product.id, lerPorcentagem(event.target.value))} />%
            </label>
          ))}
        </div>
      )}
    </Pergunta>
  )
}
