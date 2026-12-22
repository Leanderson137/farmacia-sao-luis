import { useState } from 'react'
import { Plus } from 'lucide-react'
import { Abas, CabecalhoDaPagina, MensagemDeErro } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { Layout } from '@/comum/layout/Layout'
import { contasApi, planoDeContasApi } from './api'
import { AbaContas } from './contas/AbaContas'
import { AbaContasPagar } from './contaspagar/AbaContasPagar'
import { FormularioDeDespesa } from './contaspagar/FormularioDeDespesa'
import { AbaContasReceber } from './contasreceber/AbaContasReceber'
import { AbaDre } from './dre/AbaDre'
import { AbaFluxoDeCaixa } from './fluxocaixa/AbaFluxoDeCaixa'
import { AbaGastosFixos } from './gastosfixos/AbaGastosFixos'
import { AbaTaxas } from './taxas/AbaTaxas'
import { AbaVisaoGeral } from './visaogeral/AbaVisaoGeral'
import '@/comum/estilos/listas.css'
import './estilos/index.css'

export type AbaDoFinanceiro = 'overview' | 'payables' | 'fixed' | 'receivables' | 'accounts' | 'cashflow' | 'dre' | 'settings'

export const TelaDoFinanceiro = () => {
  const [tab, setTab] = useState<AbaDoFinanceiro>('overview')
  const accounts = useConsulta(() => contasApi.listar())
  const chart = useConsulta(() => planoDeContasApi.listar())
  const [version, setVersion] = useState(0)
  // Depois de pagar ou receber, atualiza os saldos; a visão geral (e um lançamento novo) recarrega a aba inteira.
  const refresh = (remount = tab === 'overview') => { if (remount) setVersion((v) => v + 1); void accounts.reload() }
  const [creatingPayable, setCreatingPayable] = useState(false)
  /** Sem as contas ou o plano de contas nenhuma aba funciona: aparece só o aviso. */
  const semCadastros = Boolean((accounts.error && !accounts.data) || (chart.error && !chart.data))

  return (
    <Layout>
      <CabecalhoDaPagina title="Financeiro" actions={
        <button type="button" className="stk-btn primary" onClick={() => setCreatingPayable(true)}><Plus size={16} />Nova despesa</button>
      } />
      <Abas value={tab} onChange={setTab} items={[
        { value: 'overview', label: 'Visão geral' }, { value: 'payables', label: 'A pagar' }, { value: 'fixed', label: 'Gastos fixos' }, { value: 'receivables', label: 'A receber' },
        { value: 'accounts', label: 'Contas e extrato' }, { value: 'cashflow', label: 'Fluxo de caixa' },
        { value: 'dre', label: 'Resultado (DRE)' }, { value: 'settings', label: 'Taxas e categorias' }
      ]} />
      <MensagemDeErro message={accounts.error || chart.error} />
      {!semCadastros && <div className="stk fin" key={version}>
        {tab === 'overview' && <AbaVisaoGeral accounts={accounts.data ?? []} go={setTab} onChanged={() => refresh(true)} />}
        {tab === 'payables' && <AbaContasPagar accounts={accounts.data ?? []} onChanged={() => refresh(false)} onCreate={() => setCreatingPayable(true)} />}
        {tab === 'fixed' && <AbaGastosFixos chart={chart.data ?? []} />}
        {tab === 'receivables' && <AbaContasReceber accounts={accounts.data ?? []} chart={chart.data ?? []} onChanged={() => refresh(false)} />}
        {tab === 'accounts' && <AbaContas accounts={accounts.data ?? []} chart={chart.data ?? []} onChanged={() => refresh(false)} />}
        {tab === 'cashflow' && <AbaFluxoDeCaixa />}
        {tab === 'dre' && <AbaDre />}
        {tab === 'settings' && <AbaTaxas chart={chart.data ?? []} reloadChart={() => void chart.reload()} />}
      </div>}
      {creatingPayable && (
        <FormularioDeDespesa chart={chart.data ?? []} onClose={() => setCreatingPayable(false)} onSaved={() => { setCreatingPayable(false); setTab('payables'); refresh(true) }} />
      )}
    </Layout>
  )
}
