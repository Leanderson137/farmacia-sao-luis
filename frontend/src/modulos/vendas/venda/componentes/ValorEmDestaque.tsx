import { formatarDinheiro } from '@/comum/utils/formato'

/** Valor em destaque: "R$" pequeno, reais grandes, centavos menores. */
export const ValorEmDestaque = ({ cents: value, className }: { cents: number; className?: string }) => {
  const [int, dec] = formatarDinheiro(value / 100).replace(/^-?R\$\s?/, '').split(',')
  return <span className={`pdv-amount ${className ?? ''}`}><span className="pdv-amount-cur">R$</span>{value < 0 ? '−' : ''}{int}<span className="pdv-amount-dec">,{dec}</span></span>
}
