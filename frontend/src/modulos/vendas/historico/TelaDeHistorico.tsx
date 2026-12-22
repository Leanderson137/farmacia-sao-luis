import { useState } from 'react'
import { Download } from 'lucide-react'
import { BarraDeFiltros, CabecalhoDaPagina, Campo, Carregando, Cartao, MensagemDeErro, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { Layout } from '@/comum/layout/Layout'
import { baixarCsv } from '@/comum/utils/csv'
import { hoje, somarDias } from '@/comum/utils/datas'
import { formatarDataHora, formatarDinheiro } from '@/comum/utils/formato'
import { formasDePagamento, situacoesDaVenda, situacoesFiscais } from '@/comum/utils/rotulos'
import { vendasApi } from '../api'
import { DetalheDaVenda } from './DetalheDaVenda'
import { corDaSituacao } from './situacoes'

export const TelaDeHistorico = () => {
  const [filters, setFilters] = useState({ start: somarDias(hoje(), -7), end: hoje(), status: '', search: '' })
  const [applied, setApplied] = useState(filters)
  const { data, loading, error } = useConsulta(() => vendasApi.listar(applied), [applied])
  const [selected, setSelected] = useState<string | null>(null)
  const [version, setVersion] = useState(0)

  const rows = data ?? []
  const valid = rows.filter((row) => row.status !== 'cancelled')
  const total = valid.reduce((sum, row) => sum + row.total, 0)
  const cost = valid.reduce((sum, row) => sum + row.costTotal, 0)

  return (
    <Layout>
      <CabecalhoDaPagina
        title="Histórico de vendas"
        actions={<button type="button" className="btn btn-outline-secondary" disabled={!rows.length} onClick={() => baixarCsv('vendas.csv', [
          { key: 'saleNumber', label: 'Venda' }, { key: 'soldAt', label: 'Data' }, { key: 'status', label: 'Status' },
          { key: 'total', label: 'Total' }, { key: 'costTotal', label: 'Custo' }, { key: 'paymentMethods', label: 'Pagamento' }
        ], rows)}><Download size={16} />Exportar</button>}
      />
      <BarraDeFiltros>
        <Campo label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Campo>
        <Campo label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Campo>
        <Campo label="Situação">
          <select className="form-select" value={filters.status} onChange={(e) => setFilters({ ...filters, status: e.target.value })}>
            <option value="">Todas</option>
            {Object.entries(situacoesDaVenda).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Campo>
        <Campo label="Nº da venda ou CPF"><input className="form-control" value={filters.search} onChange={(e) => setFilters({ ...filters, search: e.target.value })} onKeyDown={(e) => { if (e.key === 'Enter') setApplied(filters) }} /></Campo>
        <button type="button" className="btn btn-primary" onClick={() => setApplied({ ...filters })}>Filtrar</button>
        <div className="ms-auto small text-secondary align-self-center">
          {valid.length} venda(s) · {formatarDinheiro(total)} · lucro bruto {formatarDinheiro(total - cost)}
        </div>
      </BarraDeFiltros>
      <MensagemDeErro message={error} />
      <Cartao flush>
        {!data ? loading && <Carregando /> : rows.length === 0 ? <Vazio>Nenhuma venda no período.</Vazio> : (
          <Tabela>
            <thead><tr><th>Venda</th><th>Data</th><th>Cliente</th><th>Pagamento</th><th>Situação</th><th>NFC-e</th><th className="num">Total</th><th className="num">Lucro bruto</th></tr></thead>
            <tbody>
              {rows.map((row) => (
                <tr key={`${row.id}-${version}`} className="clickable" onClick={() => setSelected(row.saleNumber)}>
                  <td className="fw-medium">#{row.saleNumber}</td>
                  <td className="muted">{formatarDataHora(row.soldAt)}</td>
                  <td>{row.customerName ?? <span className="muted">Consumidor</span>}</td>
                  <td className="muted">{(row.paymentMethods ?? '').split(', ').map((m) => formasDePagamento[m] ?? m).join(', ')}</td>
                  <td><Selo tone={corDaSituacao[row.status]}>{situacoesDaVenda[row.status]}</Selo></td>
                  <td className="muted">{situacoesFiscais[row.fiscalStatus ?? ''] ?? '—'}</td>
                  <td className="num">{formatarDinheiro(row.total)}</td>
                  <td className="num">{row.status === 'cancelled' ? '—' : formatarDinheiro(row.total - row.costTotal)}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
      {selected !== null && (
        <DetalheDaVenda saleNumber={selected} onClose={() => setSelected(null)} onChanged={() => { setVersion((v) => v + 1); setApplied({ ...applied }) }} />
      )}
    </Layout>
  )
}
