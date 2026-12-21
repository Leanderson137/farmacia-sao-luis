import { useState } from 'react'
import { Download } from 'lucide-react'
import Layout from '@/components/Layout'
import { Card, Empty, ErrorMessage, Field, FilterBar, Loading, PageHeader, Table, Tabs } from '@/components/ui'
import { useApi } from '@/hooks/useApi'
import { controlledApi, downloadCsv, productsApi, type Row } from '@/services/adminApi'
import { date, dateTime, firstDayOfMonth, movementLabels, prescriptionTypeLabels, today } from '@/utils/format'

const Controlled = () => {
  const [tab, setTab] = useState<'ledger' | 'prescriptions' | 'balances'>('ledger')
  return (
    <Layout>
      <PageHeader title="Medicamentos controlados" />
      <div className="callout warning">
        O livro e as receitas já ficam registrados. O envio do arquivo ao SNGPC, obrigatório no Nordeste desde 02/01/2026,
        ainda precisa ser implementado e validado com o farmacêutico responsável.
      </div>
      <Tabs value={tab} onChange={setTab} items={[
        { value: 'ledger', label: 'Livro de registro' }, { value: 'prescriptions', label: 'Receitas retidas' }, { value: 'balances', label: 'Saldos atuais' }
      ]} />
      {tab === 'ledger' && <Ledger />}
      {tab === 'prescriptions' && <Prescriptions />}
      {tab === 'balances' && <Balances />}
    </Layout>
  )
}

const Ledger = () => {
  const [filters, setFilters] = useState({ start: firstDayOfMonth(), end: today(), productId: '' })
  const products = useApi(() => productsApi.list({ controlled: 'true', active: 'all', limit: 'all' }))
  const { data, loading, error } = useApi(() => controlledApi.ledger(filters), [filters.start, filters.end, filters.productId])
  const rows = data?.movements ?? []
  return (
    <>
      <FilterBar>
        <Field label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Field>
        <Field label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Field>
        <Field label="Produto">
          <select className="form-select" value={filters.productId} onChange={(e) => setFilters({ ...filters, productId: e.target.value })}>
            <option value="">Todos os controlados</option>
            {(products.data ?? []).map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select>
        </Field>
        <button type="button" className="btn btn-outline-secondary ms-auto" disabled={!rows.length} onClick={() => downloadCsv(`livro_controlados_${filters.start}_${filters.end}.csv`, [
          { key: 'movedAt', label: 'Data' }, { key: 'productName', label: 'Produto' }, { key: 'activeIngredient', label: 'Substância' },
          { key: 'controlList', label: 'Lista' }, { key: 'anvisaRegistration', label: 'Registro MS' }, { key: 'lotNumber', label: 'Lote' },
          { key: 'type', label: 'Operação' }, { key: 'quantityDelta', label: 'Quantidade' }, { key: 'productBalanceAfter', label: 'Saldo' },
          { key: 'invoiceNumber', label: 'NF entrada' }, { key: 'supplierName', label: 'Fornecedor' }, { key: 'prescriptionNumber', label: 'Nº notificação' },
          { key: 'prescriberName', label: 'Prescritor' }, { key: 'prescriberCouncilNumber', label: 'Conselho' }, { key: 'patientName', label: 'Paciente' },
          { key: 'buyerName', label: 'Comprador' }, { key: 'buyerDocument', label: 'Documento comprador' }
        ], rows.map((r: Row) => ({ ...r, type: movementLabels[r.type] })))}><Download size={16} />Exportar livro</button>
      </FilterBar>
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : rows.length === 0 ? <Empty>Nenhuma movimentação de controlados no período.</Empty> : (
          <Table>
            <thead><tr><th>Data</th><th>Produto</th><th>Lote</th><th>Operação</th><th className="num">Qtd.</th><th className="num">Saldo</th><th>Origem / receita</th></tr></thead>
            <tbody>
              {rows.map((r: Row) => (
                <tr key={r.id}>
                  <td className="muted">{dateTime(r.movedAt)}</td>
                  <td>{r.productName}<div className="muted">{r.activeIngredient} · {r.controlList === 'ANTIMICROBIANO' ? 'Antimicrobiano' : `Lista ${r.controlList}`}</div></td>
                  <td>{r.lotNumber}<div className="muted">{date(r.expirationDate)}</div></td>
                  <td>{movementLabels[r.type]}</td>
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
          </Table>
        )}
      </Card>
    </>
  )
}

const Prescriptions = () => {
  const [filters, setFilters] = useState({ start: firstDayOfMonth(), end: today(), search: '' })
  const { data, loading, error } = useApi(() => controlledApi.prescriptions(filters), [filters.start, filters.end, filters.search])
  return (
    <>
      <FilterBar>
        <Field label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Field>
        <Field label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Field>
        <Field label="Paciente, prescritor ou comprador"><input className="form-control" value={filters.search} onChange={(e) => setFilters({ ...filters, search: e.target.value })} /></Field>
      </FilterBar>
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : (data ?? []).length === 0 ? <Empty>Nenhuma receita no período.</Empty> : (
          <Table>
            <thead><tr><th>Venda</th><th>Receita</th><th>Prescritor</th><th>Paciente</th><th>Comprador</th><th>Itens</th></tr></thead>
            <tbody>
              {(data ?? []).map((r) => (
                <tr key={r.id}>
                  <td>#{r.saleNumber}<div className="muted">{dateTime(r.soldAt)}</div></td>
                  <td>{prescriptionTypeLabels[r.prescriptionType]}<div className="muted">{r.prescriptionNumber && `nº ${r.prescriptionNumber} · `}{date(r.issueDate)}</div></td>
                  <td>{r.prescriberName}<div className="muted">{r.prescriberCouncil} {r.prescriberCouncilNumber}/{r.prescriberUf}</div></td>
                  <td>{r.patientName}</td>
                  <td>{r.buyerName}<div className="muted">{r.buyerDocumentType} {r.buyerDocument}</div></td>
                  <td className="small">{(r.items ?? []).map((i: Row) => `${i.quantity}× ${i.productName} (${i.lotNumber})`).join('; ')}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
    </>
  )
}

const Balances = () => {
  const { data, loading, error } = useApi(() => controlledApi.balances())
  return (
    <>
      <ErrorMessage message={error} />
      <Card flush actions={<button type="button" className="btn btn-sm btn-outline-secondary" disabled={!data?.length} onClick={() => downloadCsv('saldos_controlados.csv', [
        { key: 'productName', label: 'Produto' }, { key: 'activeIngredient', label: 'Substância' }, { key: 'controlList', label: 'Lista' },
        { key: 'anvisaRegistration', label: 'Registro MS' }, { key: 'lotNumber', label: 'Lote' }, { key: 'expirationDate', label: 'Validade' }, { key: 'quantity', label: 'Quantidade' }
      ], data ?? [])}><Download size={14} /></button>} title="Saldo por lote (base para o inventário do SNGPC)">
        {loading && !data ? <Loading /> : (data ?? []).length === 0 ? <Empty>Nenhum controlado em estoque.</Empty> : (
          <Table>
            <thead><tr><th>Produto</th><th>Substância</th><th>Lista</th><th>Registro MS</th><th>Lote</th><th>Validade</th><th className="num">Quantidade</th></tr></thead>
            <tbody>
              {(data ?? []).map((r, index) => (
                <tr key={index}><td>{r.productName}</td><td className="muted">{r.activeIngredient ?? '—'}</td><td>{r.controlList}</td><td className="muted">{r.anvisaRegistration ?? <span className="text-danger">não informado</span>}</td><td>{r.lotNumber}</td><td>{date(r.expirationDate)}</td><td className="num">{r.quantity}</td></tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
    </>
  )
}

export default Controlled
