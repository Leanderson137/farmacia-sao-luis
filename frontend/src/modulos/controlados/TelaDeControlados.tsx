import { useState } from 'react'
import { Abas, CabecalhoDaPagina } from '@/comum/componentes'
import { Layout } from '@/comum/layout/Layout'
import { LivroDeRegistro } from './LivroDeRegistro'
import { ReceitasRetidas } from './ReceitasRetidas'
import { SaldosAtuais } from './SaldosAtuais'

export const TelaDeControlados = () => {
  const [tab, setTab] = useState<'ledger' | 'prescriptions' | 'balances'>('ledger')
  return (
    <Layout>
      <CabecalhoDaPagina title="Medicamentos controlados" />
      <div className="callout warning">
        O livro e as receitas já ficam registrados. O envio do arquivo ao SNGPC, obrigatório no Nordeste desde 02/01/2026,
        ainda precisa ser implementado e validado com o farmacêutico responsável.
      </div>
      <Abas value={tab} onChange={setTab} items={[
        { value: 'ledger', label: 'Livro de registro' }, { value: 'prescriptions', label: 'Receitas retidas' }, { value: 'balances', label: 'Saldos atuais' }
      ]} />
      {tab === 'ledger' && <LivroDeRegistro />}
      {tab === 'prescriptions' && <ReceitasRetidas />}
      {tab === 'balances' && <SaldosAtuais />}
    </Layout>
  )
}
