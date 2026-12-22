import { useState } from 'react'
import { BarraDaSecao, BarraDeFiltros, Campo, Carregando, Cartao, MensagemDeErro, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje, somarDias } from '@/comum/utils/datas'
import { formatarDataHora } from '@/comum/utils/formato'
import { auditoriaApi } from './api'
import { acoesDaAuditoria, areasDaAuditoria, resumirAlteracao } from './descricoes'

export const AbaAuditoria = () => {
  const [filters, setFilters] = useState({ entity: '', start: somarDias(hoje(), -7), end: hoje() })
  const { data, loading, error } = useConsulta(() => auditoriaApi.listar({ ...filters, limit: 500 }), [filters.entity, filters.start, filters.end])
  return (
    <>
      <BarraDaSecao hint="O que foi alterado e quando: preços, custos, estoque, vendas e financeiro." />
      <BarraDeFiltros>
        <Campo label="Área">
          <select className="form-select" value={filters.entity} onChange={(e) => setFilters({ ...filters, entity: e.target.value })}>
            <option value="">Todas</option>{Object.entries(areasDaAuditoria).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Campo>
        <Campo label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Campo>
        <Campo label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Campo>
      </BarraDeFiltros>
      <MensagemDeErro message={error} />
      <Cartao flush>
        {loading && !data ? <Carregando /> : (data ?? []).length === 0 ? <Vazio>Nenhum registro no período.</Vazio> : (
          <Tabela>
            <thead><tr><th>Data</th><th>Ação</th><th>Área</th><th>Detalhes</th></tr></thead>
            <tbody>
              {(data ?? []).map((row) => (
                <tr key={row.id}>
                  <td className="muted text-nowrap">{formatarDataHora(row.createdAt)}</td>
                  <td>{acoesDaAuditoria[row.action] ?? row.action}</td><td>{areasDaAuditoria[row.entity] ?? row.entity}</td>
                  <td className="small text-secondary" style={{ maxWidth: 520 }}>{resumirAlteracao(row.after) || resumirAlteracao(row.before) || '—'}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
    </>
  )
}
