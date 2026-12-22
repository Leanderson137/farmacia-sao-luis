import { useState } from 'react'
import { BarraDeFiltros, Campo, Carregando, Cartao, MensagemDeErro, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje, primeiroDiaDoMes } from '@/comum/utils/datas'
import { formatarData, formatarDataHora } from '@/comum/utils/formato'
import { tiposDeReceita } from '@/comum/utils/rotulos'
import { controladosApi } from './api'

export const ReceitasRetidas = () => {
  const [filters, setFilters] = useState({ start: primeiroDiaDoMes(), end: hoje(), search: '' })
  const { data, loading, error } = useConsulta(() => controladosApi.receitas(filters), [filters.start, filters.end, filters.search])
  return (
    <>
      <BarraDeFiltros>
        <Campo label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Campo>
        <Campo label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Campo>
        <Campo label="Paciente, prescritor ou comprador"><input className="form-control" value={filters.search} onChange={(e) => setFilters({ ...filters, search: e.target.value })} /></Campo>
      </BarraDeFiltros>
      <MensagemDeErro message={error} />
      <Cartao flush>
        {loading && !data ? <Carregando /> : (data ?? []).length === 0 ? <Vazio>Nenhuma receita no período.</Vazio> : (
          <Tabela>
            <thead><tr><th>Venda</th><th>Receita</th><th>Prescritor</th><th>Paciente</th><th>Comprador</th><th>Itens</th></tr></thead>
            <tbody>
              {(data ?? []).map((r) => (
                <tr key={r.id}>
                  <td>#{r.saleNumber}<div className="muted">{formatarDataHora(r.soldAt)}</div></td>
                  <td>{tiposDeReceita[r.prescriptionType]}<div className="muted">{r.prescriptionNumber && `nº ${r.prescriptionNumber} · `}{formatarData(r.issueDate)}</div></td>
                  <td>{r.prescriberName}<div className="muted">{r.prescriberCouncil} {r.prescriberCouncilNumber}/{r.prescriberUf}</div></td>
                  <td>{r.patientName}</td>
                  <td>{r.buyerName}<div className="muted">{r.buyerDocumentType} {r.buyerDocument}</div></td>
                  <td className="small">{(r.items ?? []).map((i) => `${i.quantity}× ${i.productName} (${i.lotNumber})`).join('; ')}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
    </>
  )
}
