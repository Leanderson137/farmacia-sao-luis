import { useState } from 'react'
import { Card, Empty, ErrorMessage, Field, FilterBar, Loading, SectionBar, Table } from '@/components/ui'
import { useApi } from '@/hooks/useApi'
import { auditApi } from '@/services/adminApi'
import { addDays, dateTime, today } from '@/utils/format'

const entities: Record<string, string> = {
  product: 'Produto', lot: 'Lote', sale: 'Venda', supplier: 'Fornecedor', purchase_order: 'Pedido de compra', goods_receipt: 'Nota de entrada',
  supplier_return: 'Devolução ao fornecedor', inventory_count: 'Inventário', cash_session: 'Caixa', payable: 'Conta a pagar',
  receivable: 'Conta a receber', financial_transaction: 'Lançamento', financial_account: 'Conta financeira', user: 'Usuário',
  company_settings: 'Empresa', payment_settings: 'Taxas', chart_account: 'Plano de contas', cash_register: 'Caixa (cadastro)'
}

const actions: Record<string, string> = {
  create: 'Criou', update: 'Alterou', delete: 'Excluiu', deactivate: 'Desativou', price_change: 'Alterou preço', manual_entry: 'Entrada manual',
  discard: 'Descartou', movement_entry: 'Entrada', movement_loss: 'Perda', movement_adjustment: 'Ajuste', sale_discount: 'Desconto aprovado',
  sale_cancel: 'Cancelou venda', sale_return: 'Devolução de venda', cancel: 'Cancelou/estornou', close: 'Encerrou', count: 'Registrou contagem',
  cash_open: 'Abriu caixa', cash_close: 'Fechou caixa', cash_withdrawal: 'Sangria', cash_supply: 'Suprimento', pay: 'Pagou', receive: 'Recebeu',
  transfer: 'Transferiu', reset_password: 'Redefiniu senha', order_sent: 'Enviou pedido', order_cancelled: 'Cancelou pedido'
}

const summarize = (value: unknown): string => {
  if (!value || typeof value !== 'object') return ''
  return Object.entries(value as Record<string, unknown>).slice(0, 6).map(([key, item]) => {
    if (item && typeof item === 'object' && 'from' in (item as object)) {
      const change = item as { from: unknown; to: unknown }
      return `${key}: ${String(change.from ?? '—')} → ${String(change.to ?? '—')}`
    }
    return `${key}: ${typeof item === 'object' ? JSON.stringify(item) : String(item)}`
  }).join(' · ')
}

const Audit = () => {
  const [filters, setFilters] = useState({ entity: '', start: addDays(today(), -7), end: today() })
  const { data, loading, error } = useApi(() => auditApi.list({ ...filters, limit: 500 }), [filters.entity, filters.start, filters.end])
  return (
    <>
      <SectionBar hint="O que foi alterado e quando: preços, custos, estoque, vendas e financeiro." />
      <FilterBar>
        <Field label="Área">
          <select className="form-select" value={filters.entity} onChange={(e) => setFilters({ ...filters, entity: e.target.value })}>
            <option value="">Todas</option>{Object.entries(entities).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </Field>
        <Field label="De"><input type="date" className="form-control" value={filters.start} onChange={(e) => setFilters({ ...filters, start: e.target.value })} /></Field>
        <Field label="Até"><input type="date" className="form-control" value={filters.end} onChange={(e) => setFilters({ ...filters, end: e.target.value })} /></Field>
      </FilterBar>
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : (data ?? []).length === 0 ? <Empty>Nenhum registro no período.</Empty> : (
          <Table>
            <thead><tr><th>Data</th><th>Ação</th><th>Área</th><th>Detalhes</th></tr></thead>
            <tbody>
              {(data ?? []).map((row) => (
                <tr key={row.id}>
                  <td className="muted text-nowrap">{dateTime(row.createdAt)}</td>
                  <td>{actions[row.action] ?? row.action}</td><td>{entities[row.entity] ?? row.entity}</td>
                  <td className="small text-secondary" style={{ maxWidth: 520 }}>{summarize(row.after) || summarize(row.before) || '—'}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
    </>
  )
}

export default Audit
