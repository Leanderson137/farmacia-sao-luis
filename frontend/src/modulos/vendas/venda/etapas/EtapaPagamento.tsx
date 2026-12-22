import type { FormEvent } from 'react'
import { escreverDecimal, formatarDinheiro } from '@/comum/utils/formato'
import { valoresSugeridos } from '../calculos'
import { Pergunta } from '../componentes/Pergunta'
import { formas } from '../formas'
import type { Venda } from '../useVenda'

/** Etapa do pagamento: as formas em lista; os detalhes abrem logo abaixo da forma escolhida. */
export const EtapaPagamento = ({ venda }: { venda: Venda }) => {
  const { method, chooseMethod } = venda.pagamento
  return (
    <Pergunta title="Forma de pagamento">
      <div className="pdv-methods" role="radiogroup" aria-label="Forma de pagamento">
        {formas.map((forma, index) => {
          const active = method === forma.value
          return (
            <div key={forma.value} className={`pdv-method-group${active ? ' open' : ''}`}>
              <button type="button" role="radio" aria-checked={active} className={`pdv-method${active ? ' active' : ''}`}
                onClick={() => chooseMethod(forma.value)} autoFocus={!method && index === 0}
                onKeyDown={(event) => { if (event.key === 'Enter' && active) { event.preventDefault(); void venda.finish() } }}>
                <span className="pdv-choice-key">{index + 1}</span>
                <forma.icon size={20} strokeWidth={1.6} />
                <strong>{forma.label}</strong>
                <kbd className="pdv-enter">{active && forma.value !== 'dinheiro' ? 'Enter finaliza' : 'Enter'}</kbd>
              </button>
              {active && (forma.value === 'dinheiro' ? <DetalhesDoDinheiro venda={venda} /> : <DetalhesDoCartaoOuPix venda={venda} />)}
            </div>
          )
        })}
      </div>
    </Pergunta>
  )
}

const finalizar = (venda: Venda) => (event: FormEvent) => { event.preventDefault(); void venda.finish() }

/** Valor recebido, para o troco. */
const DetalhesDoDinheiro = ({ venda }: { venda: Venda }) => {
  const { received, changePayment } = venda.pagamento
  const { total } = venda.totais
  return (
    <form className="pdv-method-details" onSubmit={finalizar(venda)}>
      <label className="pdv-field"><span>Valor recebido <small>vazio = valor exato</small></span>
        <input ref={venda.refs.received} className="pdv-big-input" inputMode="decimal" value={received} onChange={(event) => changePayment({ received: event.target.value })} placeholder="0,00" />
      </label>
      <div className="pdv-chips pdv-chips-small">
        {valoresSugeridos(total).map((cash) => (
          <button key={cash} type="button" className="pdv-chip" onClick={() => changePayment({ received: escreverDecimal(cash / 100, 2) })}>{cash === total ? 'Valor exato' : formatarDinheiro(cash / 100)}</button>
        ))}
      </div>
    </form>
  )
}

/** Parcelas, bandeira e o código do comprovante. */
const DetalhesDoCartaoOuPix = ({ venda }: { venda: Venda }) => {
  const { method, installments, cardBrand, authorizationCode, changePayment } = venda.pagamento
  const { total } = venda.totais
  return (
    <form className="pdv-method-details" onSubmit={finalizar(venda)}>
      {method === 'credito' && (
        <label className="pdv-field">Parcelas
          <select value={installments} onChange={(event) => changePayment({ installments: Number(event.target.value) })}>
            {Array.from({ length: 12 }, (_, i) => i + 1).map((n) => <option key={n} value={n}>{n}x {n > 1 ? `de ${formatarDinheiro(total / 100 / n)}` : 'à vista'}</option>)}
          </select>
        </label>
      )}
      <div className="pdv-payment-row">
        {method !== 'pix' && (
          <label className="pdv-field"><span>Bandeira <small>opcional</small></span><input value={cardBrand} onChange={(event) => changePayment({ cardBrand: event.target.value })} placeholder="Visa, Elo…" /></label>
        )}
        <label className="pdv-field"><span>{method === 'pix' ? 'ID do Pix' : 'Autorização'} <small>opcional</small></span><input value={authorizationCode} onChange={(event) => changePayment({ authorizationCode: event.target.value })} placeholder="Do comprovante" /></label>
      </div>
      <button type="submit" hidden aria-hidden tabIndex={-1} />
    </form>
  )
}
