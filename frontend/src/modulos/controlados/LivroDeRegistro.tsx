import { useState } from 'react'
import { Download } from 'lucide-react'
import { BarraDeFiltros, Campo, Carregando, Cartao, MensagemDeErro, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { baixarCsv } from '@/comum/utils/csv'
import { hoje, primeiroDiaDoMes } from '@/comum/utils/datas'
import { formatarData, formatarDataHora } from '@/comum/utils/formato'
import { tiposDeMovimentacao } from '@/comum/utils/rotulos'
import { produtosApi } from '@/modulos/produtos'
import { controladosApi } from './api'

export const LivroDeRegistro = () => {
  const [filters, setFilters] = useState({ start: primeiroDiaDoMes(), end: hoje(), productId: '' })
  const products = useConsulta(() => produtosApi.listar({ controlled: 'true', active: 'all', limit: 'all' }))
  const { data, loading, error } = useConsulta(() => controladosApi.livro(filters), [filters.start, filters.end, filters.productId])
  const rows = data?.movements ?? []
  return (
    <>
      <BarraDeFiltros>
        <Campo label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Campo>
        <Campo label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Campo>
        <Campo label="Produto">
          <select className="form-select" value={filters.productId} onChange={(e) => setFilters({ ...filters, productId: e.target.value })}>
            <option value="">Todos os controlados</option>
            {(products.data ?? []).map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select>
        </Campo>
        <button type="button" className="btn btn-outline-secondary ms-auto" disabled={!rows.length} onClick={() => baixarCsv(`livro_controlados_${filters.start}_${filters.end}.csv`, [
          { key: 'movedAt', label: 'Data' }, { key: 'productName', label: 'Produto' }, { key: 'activeIngredient', label: 'Substância' },
          { key: 'controlList', label: 'Lista' }, { key: 'anvisaRegistration', label: 'Registro MS' }, { key: 'lotNumber', label: 'Lote' },
          { key: 'type', label: 'Operação' }, { key: 'quantityDelta', label: 'Quantidade' }, { key: 'productBalanceAfter', label: 'Saldo' },
          { key: 'invoiceNumber', label: 'NF entrada' }, { key: 'supplierName', label: 'Fornecedor' }, { key: 'prescriptionNumber', label: 'Nº notificação' },
          { key: 'prescriberName', label: 'Prescritor' }, { key: 'prescriberCouncilNumber', label: 'Conselho' }, { key: 'patientName', label: 'Paciente' },
          { key: 'buyerName', label: 'Comprador' }, { key: 'buyerDocument', label: 'Documento comprador' }
        ], rows.map((r) => ({ ...r, type: tiposDeMovimentacao[r.type] })))}><Download size={16} />Exportar livro</button>
      </BarraDeFiltros>
      <MensagemDeErro message={error || products.error} />
      <Cartao flush>
        {!data ? loading && <Carregando /> : rows.length === 0 ? <Vazio>Nenhuma movimentação de controlados no período.</Vazio> : (
          <Tabela>
            <thead><tr><th>Data</th><th>Produto</th><th>Lote</th><th>Operação</th><th className="num">Qtd.</th><th className="num">Saldo</th><th>Origem / receita</th></tr></thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.id}>
                  <td className="muted">{formatarDataHora(r.movedAt)}</td>
                  <td>{r.productName}<div className="muted">{r.activeIngredient} · {r.controlList === 'ANTIMICROBIANO' ? 'Antimicrobiano' : `Lista ${r.controlList}`}</div></td>
                  <td>{r.lotNumber}<div className="muted">{formatarData(r.expirationDate)}</div></td>
                  <td>{tiposDeMovimentacao[r.type]}</td>
                  <td className={`num ${r.quantityDelta < 0 ? 'text-danger' : 'text-success'}`}>{r.quantityDelta > 0 ? '+' : ''}{r.quantityDelta}</td>
                  <td className="num fw-semibold">{r.productBalanceAfter}</td>
                  <td className="small">
                    {r.invoiceNumber && <>NF {r.invoiceNumber} · {r.supplierName}</>}
                    {r.saleNumber && <>Venda #{r.saleNumber}{r.prescriberName && <> · {r.prescriberName} ({r.prescriberCouncil} {r.prescriberCouncilNumber}/{r.prescriberUf}) · paciente {r.patientName}</>}</>}
                    {!r.invoiceNumber && !r.saleNumber && (r.reason ?? '—')}
                  </td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
    </>
  )
}
