import { useState } from 'react'
import { ArrowDownLeft, ArrowLeftRight, ArrowUpRight, Plus, Wallet } from 'lucide-react'
import { Carregando, MensagemDeErro } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje, somarDias } from '@/comum/utils/datas'
import { formatarDinheiro } from '@/comum/utils/formato'
import { lancamentosApi } from '../api'
import { ValorGrande } from '../componentes/ValorGrande'
import type { ContaFinanceiraResponse, PlanoDeContasResponse } from '../tipos'
import { Extrato } from './Extrato'
import { NovaConta } from './NovaConta'
import { NovoLancamento, type TipoDeLancamento } from './NovoLancamento'

const tiposDeConta: Record<string, string> = { cash: 'Dinheiro no caixa', bank: 'Banco', acquirer: 'Maquininha e Pix a receber' }

/** Contas (caixa, banco, maquininha) com o saldo de cada uma, e o extrato do período. */
export const AbaContas = ({ accounts, chart, onChanged }: { accounts: ContaFinanceiraResponse[]; chart: PlanoDeContasResponse[]; onChanged: () => void }) => {
  const [accountId, setAccountId] = useState('')
  const [period, setPeriod] = useState(30)
  const start = somarDias(hoje(), -period)
  const { data, loading, error, reload } = useConsulta(() => lancamentosApi.listar({ accountId, start, end: hoje() }), [accountId, start])
  const [creating, setCreating] = useState<TipoDeLancamento | null>(null)
  const [creatingAccount, setCreatingAccount] = useState(false)

  const rows = data ?? []
  const totalIn = rows.filter((r) => r.direction === 'in').reduce((s, r) => s + r.amount, 0)
  const totalOut = rows.filter((r) => r.direction !== 'in').reduce((s, r) => s + r.amount, 0)

  return (
    <>
      <div className="fin-accounts">
        {accounts.map((a) => (
          <button key={a.id} type="button" className={`fin-account${accountId === a.id ? ' active' : ''}`} onClick={() => setAccountId(accountId === a.id ? '' : a.id)} aria-pressed={accountId === a.id}>
            <span className="fin-account-kind"><Wallet size={15} strokeWidth={1.7} />{tiposDeConta[a.kind] ?? a.kind}</span>
            <strong>{a.name}</strong>
            <ValorGrande value={a.balance} tone={a.balance < 0 ? 'out' : undefined} />
          </button>
        ))}
        <button type="button" className="fin-account add" onClick={() => setCreatingAccount(true)}><Plus size={18} />Nova conta</button>
      </div>

      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Período">
          {[7, 30, 90].map((p) => <button key={p} type="button" role="radio" aria-checked={period === p} className={period === p ? 'active' : ''} onClick={() => setPeriod(p)}>{p} dias</button>)}
        </div>
        <div className="stk-actions">
          <button type="button" className="stk-btn ghost" onClick={() => setCreating('in')}><ArrowDownLeft size={16} />Entrada</button>
          <button type="button" className="stk-btn ghost" onClick={() => setCreating('out')}><ArrowUpRight size={16} />Saída</button>
          <button type="button" className="stk-btn ghost" onClick={() => setCreating('transfer')}><ArrowLeftRight size={16} />Transferência</button>
        </div>
      </div>
      <div className="stk-summary">
        <p>
          {accountId ? accounts.find((a) => a.id === accountId)?.name : 'Todas as contas'}
          <span className="stk-sep" />entrou <strong className="fin-in">{formatarDinheiro(totalIn)}</strong>
          <span className="stk-sep" />saiu <strong className="fin-out">{formatarDinheiro(totalOut)}</strong>
        </p>
        {accountId && <button type="button" className="stk-link" onClick={() => setAccountId('')}>Ver todas as contas</button>}
      </div>
      <MensagemDeErro message={error} />
      {loading && !data ? <Carregando /> : <Extrato rows={rows} showAccount={!accountId} />}

      {creating && <NovoLancamento kind={creating} accounts={accounts} chart={chart} accountId={accountId || accounts[0]?.id || ''}
        onClose={() => setCreating(null)} onSaved={() => { setCreating(null); void reload(); onChanged() }} />}
      {creatingAccount && <NovaConta onClose={() => setCreatingAccount(false)} onSaved={() => { setCreatingAccount(false); onChanged() }} />}
    </>
  )
}
