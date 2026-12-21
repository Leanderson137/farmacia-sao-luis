import { useState } from 'react'
import { Download } from 'lucide-react'
import Layout from '@/components/Layout'
import { Badge, Card, Empty, ErrorMessage, Field, FilterBar, Loading, PageHeader, Stat, Table, Tabs } from '@/components/ui'
import { useApi } from '@/hooks/useApi'
import { downloadCsv, reportsApi, type Row } from '@/services/adminApi'
import { addDays, date, dateTime, lossReasonLabels, money, number, paymentLabels, percent, today } from '@/utils/format'

type TabKey = 'sales' | 'abc' | 'turnover' | 'valuation' | 'losses'

const Reports = () => {
  const [tab, setTab] = useState<TabKey>('sales')
  const [range, setRange] = useState({ start: addDays(today(), -29), end: today() })
  const needsRange = tab !== 'valuation'
  return (
    <Layout>
      <PageHeader title="Relatórios" />
      <Tabs value={tab} onChange={setTab} items={[
        { value: 'sales', label: 'Vendas' }, { value: 'abc', label: 'Curva ABC' }, { value: 'turnover', label: 'Giro e cobertura' },
        { value: 'valuation', label: 'Valor do estoque' }, { value: 'losses', label: 'Perdas' }
      ]} />
      {needsRange && (
        <FilterBar>
          <Field label="De"><input type="date" className="form-control" value={range.start} onChange={(e) => setRange({ ...range, start: e.target.value })} /></Field>
          <Field label="Até"><input type="date" className="form-control" value={range.end} onChange={(e) => setRange({ ...range, end: e.target.value })} /></Field>
          <div className="d-flex gap-1 align-self-end">
            {[7, 30, 90].map((days) => <button key={days} type="button" className="filter-chip" onClick={() => setRange({ start: addDays(today(), -(days - 1)), end: today() })}>{days} dias</button>)}
          </div>
        </FilterBar>
      )}
      {tab === 'sales' && <SalesReport range={range} />}
      {tab === 'abc' && <AbcReport range={range} />}
      {tab === 'turnover' && <TurnoverReport range={range} />}
      {tab === 'valuation' && <ValuationReport />}
      {tab === 'losses' && <LossesReport range={range} />}
    </Layout>
  )
}

type Range = { start: string; end: string }

const SalesReport = ({ range }: { range: Range }) => {
  const { data, loading, error } = useApi(() => reportsApi.salesByDay(range), [range.start, range.end])
  if (loading && !data) return <Loading />
  if (!data) return <ErrorMessage message={error} />
  const totals = data.days.reduce((acc: Row, d: Row) => ({ total: acc.total + d.total, cost: acc.cost + d.cost, count: acc.count + d.count, discounts: acc.discounts + d.discounts }), { total: 0, cost: 0, count: 0, discounts: 0 })
  const max = Math.max(1, ...data.days.map((d: Row) => d.total))
  return (
    <>
      <div className="stat-grid">
        <Stat label="Faturamento" value={money(totals.total)} hint={`${totals.count} venda(s)`} />
        <Stat label="Lucro bruto" value={money(totals.total - totals.cost)} hint={`Margem ${percent(totals.total ? ((totals.total - totals.cost) / totals.total) * 100 : 0)}`} tone="green" />
        <Stat label="Ticket médio" value={money(totals.count ? totals.total / totals.count : 0)} />
        <Stat label="Descontos concedidos" value={money(totals.discounts)} tone="yellow" />
      </div>
      <div className="row g-3">
        <div className="col-lg-8">
          <Card title="Faturamento por dia">
            <div className="bar-chart">
              {data.days.map((d: Row) => (
                <div className="bar-col" key={d.day} title={`${date(d.day)}: ${money(d.total)}`}>
                  <div className="bar" style={{ height: `${Math.max(2, (d.total / max) * 100)}%` }} />
                  {data.days.length <= 31 && <span className="bar-label">{d.day.slice(8, 10)}</span>}
                </div>
              ))}
            </div>
          </Card>
        </div>
        <div className="col-lg-4">
          <Card title="Por forma de pagamento" flush>
            <Table>
              <tbody>
                {data.byMethod.map((m: Row) => <tr key={m.method}><td>{paymentLabels[m.method]}</td><td className="num">{m.count}</td><td className="num">{money(m.amount)}</td></tr>)}
              </tbody>
            </Table>
          </Card>
        </div>
      </div>
      <Card title="Detalhe diário" flush actions={<button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => downloadCsv('vendas_por_dia.csv', [
        { key: 'day', label: 'Dia' }, { key: 'count', label: 'Vendas' }, { key: 'total', label: 'Faturamento' }, { key: 'cost', label: 'Custo' }, { key: 'grossProfit', label: 'Lucro bruto' }
      ], data.days)}><Download size={14} /></button>}>
        <Table>
          <thead><tr><th>Dia</th><th className="num">Vendas</th><th className="num">Faturamento</th><th className="num">Custo</th><th className="num">Lucro bruto</th><th className="num">Margem</th></tr></thead>
          <tbody>
            {data.days.filter((d: Row) => d.count > 0).map((d: Row) => (
              <tr key={d.day}><td>{date(d.day)}</td><td className="num">{d.count}</td><td className="num">{money(d.total)}</td><td className="num">{money(d.cost)}</td><td className="num">{money(d.grossProfit)}</td><td className="num">{percent(d.total ? (d.grossProfit / d.total) * 100 : 0)}</td></tr>
            ))}
          </tbody>
        </Table>
      </Card>
    </>
  )
}

const AbcReport = ({ range }: { range: Range }) => {
  const { data, loading, error } = useApi(() => reportsApi.abc(range), [range.start, range.end])
  if (loading && !data) return <Loading />
  if (!data) return <ErrorMessage message={error} />
  const byClass = (cls: string) => data.items.filter((i: Row) => i.class === cls)
  const sum = (rows: Row[]) => rows.reduce((s, r) => s + r.revenue, 0)
  return (
    <>
      <div className="stat-grid">
        {['A', 'B', 'C'].map((cls) => <Stat key={cls} label={`Classe ${cls}`} value={`${byClass(cls).length} produto(s)`} hint={money(sum(byClass(cls)))} tone={cls === 'A' ? 'green' : cls === 'B' ? 'yellow' : 'gray'} />)}
      </div>
      <div className="callout info">Classe A: produtos que somam 80% do faturamento (nunca podem faltar). B: os próximos 15%. C: os 5% restantes.</div>
      <Card flush actions={<button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => downloadCsv('curva_abc.csv', [
        { key: 'class', label: 'Classe' }, { key: 'productName', label: 'Produto' }, { key: 'quantity', label: 'Qtd' }, { key: 'revenue', label: 'Faturamento' },
        { key: 'grossProfit', label: 'Lucro bruto' }, { key: 'marginPercent', label: 'Margem %' }, { key: 'cumulativePercent', label: 'Acumulado %' }
      ], data.items)}><Download size={14} /></button>} title="Produtos">
        {data.items.length === 0 ? <Empty>Sem vendas no período.</Empty> : (
          <Table>
            <thead><tr><th>Classe</th><th>Produto</th><th className="num">Qtd.</th><th className="num">Faturamento</th><th className="num">Participação</th><th className="num">Acumulado</th><th className="num">Lucro bruto</th><th className="num">Margem</th></tr></thead>
            <tbody>
              {data.items.map((i: Row) => (
                <tr key={i.productId}>
                  <td><Badge tone={i.class === 'A' ? 'green' : i.class === 'B' ? 'yellow' : 'gray'}>{i.class}</Badge></td>
                  <td>{i.productName}<div className="muted">{i.categoryName}</div></td>
                  <td className="num">{i.quantity}</td><td className="num">{money(i.revenue)}</td><td className="num">{percent(i.sharePercent)}</td>
                  <td className="num">{percent(i.cumulativePercent)}</td><td className="num">{money(i.grossProfit)}</td><td className="num">{percent(i.marginPercent)}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
    </>
  )
}

const TurnoverReport = ({ range }: { range: Range }) => {
  const { data, loading, error } = useApi(() => reportsApi.turnover(range), [range.start, range.end])
  if (loading && !data) return <Loading />
  if (!data) return <ErrorMessage message={error} />
  return (
    <>
      <div className="stat-grid">
        <Stat label="Sem venda no período" value={`${number(data.staleCount)} produto(s)`} hint={`${money(data.staleValue)} parados a custo`} tone="red" />
      </div>
      <div className="callout info">Giro = custo vendido no período ÷ valor do estoque atual. Cobertura = quantos dias o estoque atual dura no ritmo de vendas do período.</div>
      <Card flush>
        <Table>
          <thead><tr><th>Produto</th><th className="num">Vendido</th><th className="num">Estoque</th><th className="num">Valor em estoque</th><th className="num">Giro</th><th className="num">Cobertura</th></tr></thead>
          <tbody>
            {data.items.map((i: Row) => (
              <tr key={i.productId}>
                <td>{i.productName}<div className="muted">{i.categoryName}</div></td>
                <td className="num">{i.soldQuantity}</td><td className="num">{i.stockQuantity}</td><td className="num">{money(i.stockValue)}</td>
                <td className="num">{i.turnover === null ? '—' : number(i.turnover, 2)}</td>
                <td className="num">{i.coverageDays === null ? (i.stockQuantity > 0 ? <Badge tone="red">Parado</Badge> : '—') : `${i.coverageDays} dias`}</td>
              </tr>
            ))}
          </tbody>
        </Table>
      </Card>
      {data.totalItems > data.items.length && <p className="small text-secondary">Mostrando os {data.items.length} produtos com mais estoque parado, de {number(data.totalItems)}.</p>}
    </>
  )
}

const ValuationReport = () => {
  const { data, loading, error } = useApi(() => reportsApi.stockValuation())
  if (loading && !data) return <Loading />
  if (!data) return <ErrorMessage message={error} />
  return (
    <>
      <div className="stat-grid">
        <Stat label="Estoque a custo" value={money(data.total.costValue)} hint={`${number(data.total.units)} unidades`} />
        <Stat label="Estoque a preço de venda" value={money(data.total.saleValue)} tone="green" />
        <Stat label="Margem potencial" value={money(data.total.saleValue - data.total.costValue)} tone="purple" />
        <Stat label="Vencido (a custo)" value={money(data.total.expiredValue)} tone="red" />
      </div>
      <Card flush>
        <Table>
          <thead><tr><th>Categoria</th><th className="num">Produtos</th><th className="num">Unidades</th><th className="num">Custo</th><th className="num">Preço de venda</th><th className="num">Vencido</th></tr></thead>
          <tbody>
            {data.categories.map((c: Row) => (
              <tr key={c.categoryName}><td>{c.categoryName}</td><td className="num">{c.products}</td><td className="num">{number(c.units)}</td><td className="num">{money(c.costValue)}</td><td className="num">{money(c.saleValue)}</td><td className="num">{money(c.expiredValue)}</td></tr>
            ))}
          </tbody>
        </Table>
      </Card>
    </>
  )
}

const LossesReport = ({ range }: { range: Range }) => {
  const { data, loading, error } = useApi(() => reportsApi.losses(range), [range.start, range.end])
  if (loading && !data) return <Loading />
  if (!data) return <ErrorMessage message={error} />
  return (
    <>
      <div className="stat-grid">
        {data.byReason.map((r: Row) => <Stat key={r.lossReason} label={lossReasonLabels[r.lossReason]} value={money(r.value)} hint={`${r.quantity} unidade(s)`} tone="red" />)}
        {data.byReason.length === 0 && <Stat label="Perdas" value={money(0)} />}
      </div>
      <Card flush>
        {data.items.length === 0 ? <Empty>Nenhuma perda no período.</Empty> : (
          <Table>
            <thead><tr><th>Data</th><th>Produto</th><th>Lote</th><th>Motivo</th><th className="num">Qtd.</th><th className="num">Valor</th><th>Observação</th><th>Usuário</th></tr></thead>
            <tbody>
              {data.items.map((i: Row, index: number) => (
                <tr key={index}><td className="muted">{dateTime(i.movedAt)}</td><td>{i.productName}</td><td>{i.lotNumber}</td><td>{lossReasonLabels[i.lossReason]}</td><td className="num">{i.quantity}</td><td className="num">{money(i.value)}</td><td className="muted">{i.reason ?? '—'}</td><td className="muted">{i.userName}</td></tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
    </>
  )
}

export default Reports
