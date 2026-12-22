import { hoje } from '@/comum/utils/datas'
import { formatarData, formatarDinheiro } from '@/comum/utils/formato'
import type { DiaDoFluxo } from '../tipos'

/** Linha do saldo dia a dia; embaixo, barrinhas de entradas (azul) e saídas (vermelho). */
export const GraficoDoSaldo = ({ days }: { days: DiaDoFluxo[] }) => {
  const W = 760
  const H = 230
  const top = 16
  const lineH = 140
  const barsTop = 178
  const barsH = 40
  if (!days.length) return null
  const balances = days.map((d) => d.projectedBalance)
  const min = Math.min(0, ...balances)
  const max = Math.max(...balances, 1)
  const step = W / Math.max(days.length - 1, 1)
  const y = (v: number) => top + lineH - ((v - min) / (max - min || 1)) * lineH
  const points = days.map((d, i) => `${(i * step).toFixed(1)},${y(d.projectedBalance).toFixed(1)}`)
  const flows = days.map((d) => ({ in: d.realizedIn + d.expectedIn, out: d.realizedOut + d.expectedOut }))
  const flowMax = Math.max(1, ...flows.map((f) => Math.max(f.in, f.out)))
  const todayIndex = days.findIndex((d) => d.day === hoje())
  const zeroY = y(0)
  const barW = Math.max(2, Math.min(10, step * 0.32))
  const labelEvery = Math.max(1, Math.round(days.length / 6))
  return (
    <svg className="fin-chart" viewBox={`-8 0 ${W + 16} ${H}`} preserveAspectRatio="none" role="img" aria-label="Saldo previsto dia a dia">
      <defs>
        <linearGradient id="fin-area" x1="0" x2="0" y1="0" y2="1">
          <stop offset="0%" stopColor="var(--blue)" stopOpacity="0.16" />
          <stop offset="100%" stopColor="var(--blue)" stopOpacity="0" />
        </linearGradient>
      </defs>
      {min < 0 && <line x1={0} x2={W} y1={zeroY} y2={zeroY} className="fin-chart-zero" />}
      <polygon points={`0,${top + lineH} ${points.join(' ')} ${W},${top + lineH}`} fill="url(#fin-area)" />
      <polyline points={points.join(' ')} className="fin-chart-line" />
      {todayIndex >= 0 && <line x1={todayIndex * step} x2={todayIndex * step} y1={top - 6} y2={barsTop + barsH} className="fin-chart-today" />}
      <line x1={0} x2={W} y1={barsTop + barsH / 2} y2={barsTop + barsH / 2} className="fin-chart-axis" />
      {flows.map((f, i) => (
        <g key={days[i].day}>
          <title>{`${formatarData(days[i].day)} · entra ${formatarDinheiro(f.in)} · sai ${formatarDinheiro(f.out)} · saldo ${formatarDinheiro(days[i].projectedBalance)}`}</title>
          {f.in > 0 && <rect x={i * step - barW / 2} y={barsTop + barsH / 2 - (f.in / flowMax) * (barsH / 2)} width={barW} height={(f.in / flowMax) * (barsH / 2)} rx={1.5} className="fin-chart-in" />}
          {f.out > 0 && <rect x={i * step - barW / 2} y={barsTop + barsH / 2} width={barW} height={(f.out / flowMax) * (barsH / 2)} rx={1.5} className="fin-chart-out" />}
          <rect x={i * step - step / 2} y={0} width={step} height={H} fill="transparent" />
        </g>
      ))}
      {days.map((d, i) => ((i % labelEvery === 0 && days.length - 1 - i >= labelEvery / 2) || i === days.length - 1) && (
        <text key={`l${d.day}`} x={i * step} y={H - 2} className="fin-chart-label" textAnchor={i === 0 ? 'start' : i === days.length - 1 ? 'end' : 'middle'}>
          {d.day === hoje() ? 'hoje' : `${d.day.slice(8, 10)}/${d.day.slice(5, 7)}`}
        </text>
      ))}
    </svg>
  )
}
