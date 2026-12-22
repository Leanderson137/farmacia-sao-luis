import { formatarDinheiro } from '@/comum/utils/formato'

/** Valor em destaque: "R$" pequeno e centavos menores, como no caixa. */
export const ValorGrande = ({ value, tone, className = '' }: { value: number; tone?: 'in' | 'out' | 'auto'; className?: string }) => {
  const [int, dec] = formatarDinheiro(Math.abs(value)).replace(/^-?R\$\s?/, '').split(',')
  const toneClass = tone === 'auto' ? (value < 0 ? 'out' : 'in') : tone ?? ''
  return (
    <span className={`fin-big ${toneClass} ${className}`}>
      <span className="fin-big-cur">{value < 0 ? '−R$' : 'R$'}</span>{int}<span className="fin-big-dec">,{dec}</span>
    </span>
  )
}
