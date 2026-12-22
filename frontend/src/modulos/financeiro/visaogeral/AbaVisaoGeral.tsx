import { useState } from 'react'
import { Carregando, MensagemDeErro } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { diasAte, hoje, primeiroDiaDoMes, somarDias } from '@/comum/utils/datas'
import { formatarData, formatarDinheiro, formatarNumero } from '@/comum/utils/formato'
import { contasPagarApi, contasReceberApi, dreApi, fluxoDeCaixaApi } from '../api'
import { BaixaDeConta } from '../componentes/BaixaDeConta'
import { GraficoDoSaldo } from '../componentes/GraficoDoSaldo'
import { ValorGrande } from '../componentes/ValorGrande'
import type { AbaDoFinanceiro } from '../TelaDoFinanceiro'
import type { ContaFinanceiraResponse, ContaPagarResponse, DiaDoFluxo } from '../tipos'
import { ProximosPagamentos } from './ProximosPagamentos'
import { ProximosRecebimentos } from './ProximosRecebimentos'

/** O retrato do financeiro hoje: disponível, a receber, a pagar, resultado do mês e os próximos 30 dias. */
export const AbaVisaoGeral = ({ accounts, go, onChanged }: { accounts: ContaFinanceiraResponse[]; go: (tab: AbaDoFinanceiro) => void; onChanged: () => void }) => {
  const horizon = somarDias(hoje(), 30)
  const payables = useConsulta(() => contasPagarApi.listar({ status: 'pending' }))
  const receivables = useConsulta(() => contasReceberApi.listar({ status: 'pending' }))
  const flow = useConsulta(() => fluxoDeCaixaApi.buscar({ start: hoje(), end: horizon }))
  const dre = useConsulta(() => dreApi.buscar({ start: primeiroDiaDoMes(), end: hoje() }))
  const [paying, setPaying] = useState<ContaPagarResponse | null>(null)

  const available = accounts.filter((a) => a.kind !== 'acquirer').reduce((sum, a) => sum + a.balance, 0)
  const pay = payables.data ?? []
  const rec = receivables.data ?? []
  const payTotal = pay.reduce((s, r) => s + r.openAmount, 0)
  const payLate = pay.filter((r) => diasAte(r.dueDate) < 0).reduce((s, r) => s + r.openAmount, 0)
  const recTotal = rec.reduce((s, r) => s + r.openAmount, 0)
  const recLate = rec.filter((r) => diasAte(r.dueDate) < 0).reduce((s, r) => s + r.openAmount, 0)
  const result = dre.data?.lines?.find((l) => l.key === 'resultado')?.value ?? 0
  const revenue = dre.data?.lines?.find((l) => l.key === 'receita_bruta')?.value ?? 0

  const days = flow.data?.days ?? []
  const lowest = days.reduce<DiaDoFluxo | null>((lo, d) => (!lo || d.projectedBalance < lo.projectedBalance ? d : lo), null)
  const endBalance = days.at(-1)?.projectedBalance ?? available

  // Sem um dos quatro o retrato mentiria ("R$ 0,00", "nada vencido"): melhor só o aviso.
  const error = payables.error || receivables.error || flow.error || dre.error
  if (error) return <MensagemDeErro message={error} />

  return (
    <>
      <section className="fin-summary">
        <div>
          <span className="fin-label">Disponível agora</span>
          <ValorGrande value={available} />
          <small>{accounts.filter((a) => a.kind !== 'acquirer').map((a) => `${a.name} ${formatarDinheiro(a.balance)}`).join(' · ') || 'Nenhuma conta'}</small>
        </div>
        <div>
          <span className="fin-label">A receber</span>
          <ValorGrande value={recTotal} tone="in" />
          <small className={recLate > 0 ? 'bad' : ''}>{recLate > 0 ? `${formatarDinheiro(recLate)} atrasado` : `${formatarNumero(rec.length)} lançamentos de cartão, Pix e outros`}</small>
        </div>
        <div>
          <span className="fin-label">A pagar</span>
          <ValorGrande value={payTotal} tone="out" />
          <small className={payLate > 0 ? 'bad' : ''}>{payLate > 0 ? `${formatarDinheiro(payLate)} vencido` : 'Nada vencido'}</small>
        </div>
        <div>
          <span className="fin-label">Resultado do mês</span>
          <ValorGrande value={result} tone="auto" />
          <small>{revenue > 0 ? `Vendas de ${formatarDinheiro(revenue)} · margem bruta ${formatarNumero(dre.data?.indicators?.grossMarginPercent ?? 0, 1)}%` : 'Sem vendas no mês ainda'}</small>
        </div>
      </section>

      <section className="fin-card">
        <header className="fin-card-head">
          <div>
            <h3>Saldo previsto para os próximos 30 dias</h3>
            <p>O que já está nas contas, mais o que vai entrar e sair conforme os vencimentos.</p>
          </div>
          <div className="fin-legend">
            <span><i className="l-line" />Saldo</span><span><i className="l-in" />Entradas</span><span><i className="l-out" />Saídas</span>
          </div>
        </header>
        {!flow.data ? flow.loading && <Carregando /> : <GraficoDoSaldo days={days} />}
        <div className="fin-chart-facts">
          <p>Em 30 dias: <strong className={endBalance < 0 ? 'bad' : ''}>{formatarDinheiro(endBalance)}</strong></p>
          {lowest && <p>Menor saldo: <strong className={lowest.projectedBalance < 0 ? 'bad' : ''}>{formatarDinheiro(lowest.projectedBalance)}</strong> em {formatarData(lowest.day)}</p>}
          {lowest && lowest.projectedBalance < 0 && <p className="bad">O saldo fica negativo. Antecipe recebimentos ou renegocie vencimentos.</p>}
        </div>
      </section>

      <div className="fin-two">
        <section className="fin-card">
          <header className="fin-card-head">
            <h3>Próximos pagamentos</h3>
            <button type="button" className="stk-link" onClick={() => go('payables')}>Ver todas</button>
          </header>
          {!payables.data ? payables.loading && <Carregando /> : <ProximosPagamentos rows={pay} onPay={setPaying} />}
        </section>
        <section className="fin-card">
          <header className="fin-card-head">
            <h3>Próximos recebimentos</h3>
            <button type="button" className="stk-link" onClick={() => go('receivables')}>Ver todos</button>
          </header>
          {!receivables.data ? receivables.loading && <Carregando /> : <ProximosRecebimentos rows={rec} />}
        </section>
      </div>
      {paying && <BaixaDeConta row={paying} kind="pay" accounts={accounts} onClose={() => setPaying(null)} onDone={() => { setPaying(null); onChanged() }} />}
    </>
  )
}
