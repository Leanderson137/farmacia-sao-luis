import { Check } from 'lucide-react'
import { nomesDasEtapas } from '../etapas/etapas'
import type { Venda } from '../useVenda'

/** Os passos da venda, com o atual em destaque. Os que já passaram podem ser reabertos. */
export const BarraDeEtapas = ({ venda: { steps, stepIndex, finishing, carrinho, goTo } }: { venda: Venda }) => (
  <ol className={`pdv-steps${steps.length > 4 ? ' many' : ''}`} aria-label="Etapas da venda">
    {steps.map((step, index) => {
      const state = finishing || index < stepIndex ? 'past' : index === stepIndex ? 'current' : 'next'
      const reachable = carrinho.lines.length > 0 && index <= stepIndex
      return (
        <li key={step} className={state}>
          <button type="button" tabIndex={-1} onClick={() => reachable && goTo(step)} disabled={!reachable} aria-current={state === 'current' ? 'step' : undefined}>
            <span className="pdv-step-number">{state === 'past' ? <Check size={12} strokeWidth={3} /> : index + 1}</span>
            <span className="pdv-step-text">{nomesDasEtapas[step]}</span>
          </button>
        </li>
      )
    })}
  </ol>
)
