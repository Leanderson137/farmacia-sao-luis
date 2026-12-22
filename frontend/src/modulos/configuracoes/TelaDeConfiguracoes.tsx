import { useState } from 'react'
import { Abas, CabecalhoDaPagina } from '@/comum/componentes'
import { Layout } from '@/comum/layout/Layout'
import { useParametros } from '@/comum/navegacao/navegacao'
import { AbaTabelasAnvisa } from '@/modulos/anvisa'
import { AbaAuditoria } from '@/modulos/auditoria'
import { AbaCampanhas } from '@/modulos/vendas'
import { AbaBackup } from './backup/AbaBackup'
import { AbaEmpresa } from './empresa/AbaEmpresa'
import { AbaNotasFiscais } from './fiscal/AbaNotasFiscais'

export const TelaDeConfiguracoes = () => {
  const [params] = useParametros()
  const [tab, setTab] = useState<'company' | 'campaigns' | 'tables' | 'fiscal' | 'backup' | 'audit'>(
    params.get('aba') === 'tabelas' ? 'tables' : params.get('aba') === 'backup' ? 'backup' : 'company')
  return (
    <Layout>
      <CabecalhoDaPagina title="Configurações" />
      <Abas value={tab} onChange={setTab} items={[
        { value: 'company', label: 'Empresa' }, { value: 'campaigns', label: 'Campanhas' },
        { value: 'tables', label: 'Tabelas ANVISA' }, { value: 'fiscal', label: 'Notas fiscais' },
        { value: 'backup', label: 'Backup' }, { value: 'audit', label: 'Auditoria' }
      ]} />
      {tab === 'company' && <AbaEmpresa />}
      {tab === 'campaigns' && <AbaCampanhas />}
      {tab === 'tables' && <AbaTabelasAnvisa />}
      {tab === 'fiscal' && <AbaNotasFiscais />}
      {tab === 'backup' && <AbaBackup />}
      {tab === 'audit' && <AbaAuditoria />}
    </Layout>
  )
}
