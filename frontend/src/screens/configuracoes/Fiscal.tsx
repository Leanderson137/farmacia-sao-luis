import { useState } from 'react'
import { Badge, Card, Empty, ErrorMessage, Field, FilterBar, Loading, Stat, Table } from '@/components/ui'
import { useApi } from '@/hooks/useApi'
import { settingsApi } from '@/services/adminApi'
import { addDays, dateTime, fiscalStatusLabels, money, today } from '@/utils/format'

const tone: Record<string, 'yellow' | 'blue' | 'green' | 'red' | 'gray' | 'orange'> = {
  pending: 'yellow', processing: 'blue', authorized: 'green', rejected: 'red', contingency: 'orange', cancelled: 'gray', not_required: 'gray'
}

const Fiscal = () => {
  const [filters, setFilters] = useState({ status: '', start: addDays(today(), -7), end: today() })
  const { data, loading, error } = useApi(() => settingsApi.fiscalDocuments(filters), [filters.status, filters.start, filters.end])
  const count = (status: string) => data?.summary.find((s: { status: string; count: number }) => s.status === status)?.count ?? 0

  return (
    <>
      
      <div className="callout danger">
        A emissão de NFC-e ainda não está integrada, e ela é obrigatória no Ceará. Cada venda fica aqui como pendente até o emissor
        ser contratado e configurado (certificado A1, CSC da SEFAZ-CE e regime tributário definido com o contador).
      </div>
      <div className="stat-grid">
        <Stat label="Pendentes" value={count('pending')} tone="yellow" />
        <Stat label="Autorizadas" value={count('authorized')} tone="green" />
        <Stat label="Rejeitadas" value={count('rejected')} tone="red" />
        <Stat label="Não necessárias" value={count('not_required')} hint="Vendas canceladas antes da emissão" />
      </div>
      <FilterBar>
        <Field label="Situação">
          <select className="form-select" value={filters.status} onChange={(e) => setFilters({ ...filters, status: e.target.value })}>
            <option value="">Todas</option>
            {Object.entries(fiscalStatusLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Field>
        <Field label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Field>
        <Field label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Field>
      </FilterBar>
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : (data?.documents ?? []).length === 0 ? <Empty>Nenhum documento no período.</Empty> : (
          <Table>
            <thead><tr><th>Venda</th><th>Data</th><th className="num">Total</th><th>Situação</th><th>Número</th><th>Chave</th><th>Mensagem</th></tr></thead>
            <tbody>
              {data?.documents.map((d: Record<string, any>) => (
                <tr key={d.id}>
                  <td>#{d.saleNumber}</td><td className="muted">{dateTime(d.soldAt)}</td><td className="num">{money(d.total)}</td>
                  <td><Badge tone={tone[d.status]}>{fiscalStatusLabels[d.status]}</Badge></td>
                  <td>{d.number ? `${d.series}/${d.number}` : '—'}</td><td className="muted small">{d.accessKey ?? '—'}</td><td className="muted small">{d.statusMessage ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
    </>
  )
}

export default Fiscal
