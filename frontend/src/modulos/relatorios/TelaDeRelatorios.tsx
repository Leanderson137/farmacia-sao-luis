import { useState } from 'react'
import { Abas, BarraDeFiltros, CabecalhoDaPagina, Campo } from '@/comum/componentes'
import { Layout } from '@/comum/layout/Layout'
import { hoje, somarDias } from '@/comum/utils/datas'
import { RelatorioCurvaAbc } from './RelatorioCurvaAbc'
import { RelatorioDeEstoque } from './RelatorioDeEstoque'
import { RelatorioDeGiro } from './RelatorioDeGiro'
import { RelatorioDePerdas } from './RelatorioDePerdas'
import { RelatorioDeVendas } from './RelatorioDeVendas'

type AbaDeRelatorio = 'sales' | 'abc' | 'turnover' | 'valuation' | 'losses'

export const TelaDeRelatorios = () => {
  const [tab, setTab] = useState<AbaDeRelatorio>('sales')
  const [range, setRange] = useState({ start: somarDias(hoje(), -29), end: hoje() })
  const needsRange = tab !== 'valuation'
  return (
    <Layout>
      <CabecalhoDaPagina title="Relatórios" />
      <Abas value={tab} onChange={setTab} items={[
        { value: 'sales', label: 'Vendas' }, { value: 'abc', label: 'Curva ABC' }, { value: 'turnover', label: 'Giro e cobertura' },
        { value: 'valuation', label: 'Valor do estoque' }, { value: 'losses', label: 'Perdas' }
      ]} />
      {needsRange && (
        <BarraDeFiltros>
          <Campo label="De"><input type="date" className="form-control" value={range.start} onChange={(e) => setRange({ ...range, start: e.target.value })} /></Campo>
          <Campo label="Até"><input type="date" className="form-control" value={range.end} onChange={(e) => setRange({ ...range, end: e.target.value })} /></Campo>
          <div className="d-flex gap-1 align-self-end">
            {[7, 30, 90].map((days) => <button key={days} type="button" className="filter-chip" onClick={() => setRange({ start: somarDias(hoje(), -(days - 1)), end: hoje() })}>{days} dias</button>)}
          </div>
        </BarraDeFiltros>
      )}
      {tab === 'sales' && <RelatorioDeVendas range={range} />}
      {tab === 'abc' && <RelatorioCurvaAbc range={range} />}
      {tab === 'turnover' && <RelatorioDeGiro range={range} />}
      {tab === 'valuation' && <RelatorioDeEstoque />}
      {tab === 'losses' && <RelatorioDePerdas range={range} />}
    </Layout>
  )
}
