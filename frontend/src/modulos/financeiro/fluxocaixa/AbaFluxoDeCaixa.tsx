import { useState } from 'react'
import { Carregando, MensagemDeErro, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje, somarDias } from '@/comum/utils/datas'
import { formatarData, formatarDinheiro } from '@/comum/utils/formato'
import { fluxoDeCaixaApi } from '../api'
import { GraficoDoSaldo } from '../componentes/GraficoDoSaldo'
import { ValorGrande } from '../componentes/ValorGrande'
import type { DiaDoFluxo } from '../tipos'

export const AbaFluxoDeCaixa = () => {
  const [ahead, setAhead] = useState(30)
  const range = { start: somarDias(hoje(), -7), end: somarDias(hoje(), ahead) }
  const { data, loading, error } = useConsulta(() => fluxoDeCaixaApi.buscar(range), [range.start, range.end])
  const days = data?.days ?? []
  const moving = days.filter((d) => d.realizedIn || d.realizedOut || d.expectedIn || d.expectedOut)
  const lowest = days.reduce<DiaDoFluxo | null>((lo, d) => (!lo || d.projectedBalance < lo.projectedBalance ? d : lo), null)
  return (
    <>
      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Previsão">
          {[30, 60, 90].map((p) => <button key={p} type="button" role="radio" aria-checked={ahead === p} className={ahead === p ? 'active' : ''} onClick={() => setAhead(p)}>Próximos {p} dias</button>)}
        </div>
        <p className="stk-lead">Os últimos 7 dias mostram o que já aconteceu; daqui para frente, o que está previsto.</p>
      </div>
      <MensagemDeErro message={error} />
      {loading && !data ? <Carregando /> : data && (
        <>
          <section className="fin-summary">
            <div><span className="fin-label">Saldo há 7 dias</span><ValorGrande value={data.openingBalance} /></div>
            <div><span className="fin-label">Previsto em {ahead} dias</span><ValorGrande value={days.at(-1)?.projectedBalance ?? data.openingBalance} tone="auto" /></div>
            <div><span className="fin-label">Menor saldo previsto</span>{lowest ? <><ValorGrande value={lowest.projectedBalance} tone="auto" /><small>em {formatarData(lowest.day)}</small></> : <ValorGrande value={0} />}</div>
            <div>
              <span className="fin-label">Previsto no período</span>
              <small className="fin-late">vai entrar <strong className="fin-in">{formatarDinheiro(days.reduce((s, d) => s + d.expectedIn, 0))}</strong></small>
              <small className="fin-late">vai sair <strong className="fin-out">{formatarDinheiro(days.reduce((s, d) => s + d.expectedOut, 0))}</strong></small>
            </div>
          </section>
          <section className="fin-card">
            <header className="fin-card-head">
              <h3>Saldo dia a dia</h3>
              <div className="fin-legend"><span><i className="l-line" />Saldo</span><span><i className="l-in" />Entradas</span><span><i className="l-out" />Saídas</span></div>
            </header>
            <GraficoDoSaldo days={days} />
          </section>
          <div className="stk-table">
            <div className="stk-head fin-flow-grid" aria-hidden><span>Dia</span><span className="num">Entrou</span><span className="num">Saiu</span><span className="num">Vai entrar</span><span className="num">Vai sair</span><span className="num">Saldo</span></div>
            {moving.length === 0 ? <Vazio>Sem movimento no período.</Vazio> : moving.map((d) => (
              <div key={d.day} className={`fin-flow-row fin-flow-grid${d.day === hoje() ? ' is-today' : ''}`}>
                <span>{d.day === hoje() ? 'Hoje' : formatarData(d.day)}</span>
                <span className="num fin-in">{d.realizedIn ? formatarDinheiro(d.realizedIn) : ''}</span>
                <span className="num fin-out">{d.realizedOut ? formatarDinheiro(d.realizedOut) : ''}</span>
                <span className="num">{d.expectedIn ? formatarDinheiro(d.expectedIn) : ''}</span>
                <span className="num">{d.expectedOut ? formatarDinheiro(d.expectedOut) : ''}</span>
                <span className={`num fin-flow-balance${d.projectedBalance < 0 ? ' bad' : ''}`}>{formatarDinheiro(d.projectedBalance)}</span>
              </div>
            ))}
          </div>
        </>
      )}
    </>
  )
}
