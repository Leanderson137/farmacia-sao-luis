import { useState } from 'react'
import { BarraDeFiltros, Campo, Carregando, Cartao, Indicador, MensagemDeErro, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje, somarDias } from '@/comum/utils/datas'
import { formatarDataHora, formatarDinheiro } from '@/comum/utils/formato'
import { situacoesFiscais } from '@/comum/utils/rotulos'
import { notasFiscaisApi } from '../api'

const corDaNota: Record<string, 'yellow' | 'blue' | 'green' | 'red' | 'gray' | 'orange'> = {
  pending: 'yellow', processing: 'blue', authorized: 'green', rejected: 'red', contingency: 'orange', cancelled: 'gray', not_required: 'gray'
}

export const AbaNotasFiscais = () => {
  const [filters, setFilters] = useState({ status: '', start: somarDias(hoje(), -7), end: hoje() })
  const { data, loading, error } = useConsulta(() => notasFiscaisApi.listar(filters), [filters.status, filters.start, filters.end])
  const count = (status: string) => data?.summary.find((s) => s.status === status)?.count ?? 0

  return (
    <>
      <div className="callout danger">
        A emissão de NFC-e ainda não está integrada, e ela é obrigatória no Ceará. Cada venda fica aqui como pendente até o emissor
        ser contratado e configurado (certificado A1, CSC da SEFAZ-CE e regime tributário definido com o contador).
      </div>
      <div className="stat-grid">
        <Indicador label="Pendentes" value={count('pending')} tone="yellow" />
        <Indicador label="Autorizadas" value={count('authorized')} tone="green" />
        <Indicador label="Rejeitadas" value={count('rejected')} tone="red" />
        <Indicador label="Não necessárias" value={count('not_required')} hint="Vendas canceladas antes da emissão" />
      </div>
      <BarraDeFiltros>
        <Campo label="Situação">
          <select className="form-select" value={filters.status} onChange={(e) => setFilters({ ...filters, status: e.target.value })}>
            <option value="">Todas</option>
            {Object.entries(situacoesFiscais).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Campo>
        <Campo label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Campo>
        <Campo label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Campo>
      </BarraDeFiltros>
      <MensagemDeErro message={error} />
      <Cartao flush>
        {loading && !data ? <Carregando /> : (data?.documents ?? []).length === 0 ? <Vazio>Nenhum documento no período.</Vazio> : (
          <Tabela>
            <thead><tr><th>Venda</th><th>Data</th><th className="num">Total</th><th>Situação</th><th>Número</th><th>Chave</th><th>Mensagem</th></tr></thead>
            <tbody>
              {data?.documents.map((d) => (
                <tr key={d.id}>
                  <td>#{d.saleNumber}</td><td className="muted">{formatarDataHora(d.soldAt)}</td><td className="num">{formatarDinheiro(d.total)}</td>
                  <td><Selo tone={corDaNota[d.status]}>{situacoesFiscais[d.status]}</Selo></td>
                  <td>{d.number ? `${d.series}/${d.number}` : '—'}</td><td className="muted small">{d.accessKey ?? '—'}</td><td className="muted small">{d.statusMessage ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
    </>
  )
}
