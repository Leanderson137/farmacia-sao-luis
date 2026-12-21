import { useState } from 'react'
import { Plus } from 'lucide-react'
import { Badge, Card, Empty, ErrorMessage, Field, FilterBar, Loading, Modal, SectionBar, Table } from '@/components/ui'
import { useAction, useApi } from '@/hooks/useApi'
import { suppliersApi, type Row } from '@/services/adminApi'
import { date, formatCnpj, money } from '@/utils/format'

const empty = {
  cnpj: '', legalName: '', tradeName: '', stateRegistration: '', phone: '', email: '', contactName: '',
  leadTimeDays: '3', paymentTermsDays: '30', notes: '', active: true
}

const Suppliers = () => {
  const [showInactive, setShowInactive] = useState(false)
  const [search, setSearch] = useState('')
  const { data, loading, error, reload } = useApi(() => suppliersApi.list({ active: showInactive ? 'all' : undefined }), [showInactive])
  const [editing, setEditing] = useState<Row | null>(null)
  const [form, setForm] = useState(empty)
  const action = useAction()

  const open = (supplier: Row | null) => {
    setEditing(supplier ?? {})
    setForm(supplier ? {
      ...empty, ...Object.fromEntries(Object.keys(empty).map((key) => [key, supplier[key] ?? (key === 'active' ? true : '')])),
      cnpj: formatCnpj(supplier.cnpj), leadTimeDays: String(supplier.leadTimeDays), paymentTermsDays: String(supplier.paymentTermsDays)
    } as typeof empty : empty)
    action.setError('')
  }
  const save = async () => {
    const result = await action.run(() => editing?.id ? suppliersApi.update(editing.id, form) : suppliersApi.create(form))
    if (result) { setEditing(null); void reload() }
  }
  const set = (key: keyof typeof empty, value: string | boolean) => setForm((current) => ({ ...current, [key]: value }))
  const term = search.toLowerCase()
  const rows = (data ?? []).filter((row) => !term || `${row.legalName} ${row.tradeName ?? ''} ${row.cnpj}`.toLowerCase().includes(term.replace(/[./-]/g, '')) || `${row.legalName} ${row.tradeName ?? ''}`.toLowerCase().includes(term))

  return (
    <>
      <SectionBar hint="Distribuidoras e laboratórios, com prazo de entrega e de pagamento."
        actions={<button type="button" className="btn btn-primary" onClick={() => open(null)}><Plus size={16} />Novo fornecedor</button>} />
      <FilterBar>
        <Field label="Buscar"><input className="form-control" value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Nome ou CNPJ" /></Field>
        <div className="form-check align-self-center">
          <input id="inactive" type="checkbox" className="form-check-input" checked={showInactive} onChange={(e) => setShowInactive(e.target.checked)} />
          <label htmlFor="inactive" className="form-check-label">Mostrar inativos</label>
        </div>
      </FilterBar>
      <ErrorMessage message={error} />
      <Card flush>
        {loading && !data ? <Loading /> : rows.length === 0 ? <Empty>Nenhum fornecedor cadastrado.</Empty> : (
          <Table>
            <thead><tr><th>Fornecedor</th><th>CNPJ</th><th>Contato</th><th className="num">Entrega</th><th className="num">Pagamento</th><th>Última compra</th><th className="num">A pagar</th></tr></thead>
            <tbody>
              {rows.map((row) => (
                <tr key={row.id} className="clickable" onClick={() => open(row)}>
                  <td><div className="fw-medium">{row.tradeName || row.legalName}</div>{row.tradeName && <div className="muted">{row.legalName}</div>}{!row.active && <Badge>Inativo</Badge>}</td>
                  <td className="muted">{formatCnpj(row.cnpj)}</td>
                  <td className="muted">{[row.contactName, row.phone, row.email].filter(Boolean).join(' · ') || '—'}</td>
                  <td className="num">{row.leadTimeDays} dias</td>
                  <td className="num">{row.paymentTermsDays} dias</td>
                  <td className="muted">{row.lastPurchaseAt ? date(row.lastPurchaseAt) : '—'}</td>
                  <td className="num">{money(row.openPayables)}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Modal open={Boolean(editing)} title={editing?.id ? 'Editar fornecedor' : 'Novo fornecedor'} onClose={() => setEditing(null)} size="lg" footer={<>
        <button type="button" className="btn btn-outline-secondary" onClick={() => setEditing(null)}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>Salvar</button>
      </>}>
        <ErrorMessage message={action.error} />
        <div className="form-grid">
          <Field label="CNPJ *"><input className="form-control" value={form.cnpj} onChange={(e) => set('cnpj', e.target.value)} placeholder="00.000.000/0000-00" /></Field>
          <Field label="Razão social *" className="span-2"><input className="form-control" value={form.legalName} onChange={(e) => set('legalName', e.target.value)} /></Field>
          <Field label="Nome fantasia"><input className="form-control" value={form.tradeName} onChange={(e) => set('tradeName', e.target.value)} /></Field>
          <Field label="Inscrição estadual"><input className="form-control" value={form.stateRegistration} onChange={(e) => set('stateRegistration', e.target.value)} /></Field>
          <Field label="Contato"><input className="form-control" value={form.contactName} onChange={(e) => set('contactName', e.target.value)} /></Field>
          <Field label="Telefone"><input className="form-control" value={form.phone} onChange={(e) => set('phone', e.target.value)} /></Field>
          <Field label="E-mail"><input type="email" className="form-control" value={form.email} onChange={(e) => set('email', e.target.value)} /></Field>
          <Field label="Prazo de entrega (dias)"><input type="number" min={0} className="form-control" value={form.leadTimeDays} onChange={(e) => set('leadTimeDays', e.target.value)} /></Field>
          <Field label="Prazo de pagamento (dias)" hint="Vencimento padrão das notas."><input type="number" min={0} className="form-control" value={form.paymentTermsDays} onChange={(e) => set('paymentTermsDays', e.target.value)} /></Field>
          <Field label="Situação">
            <select className="form-select" value={form.active ? 'true' : 'false'} onChange={(e) => set('active', e.target.value === 'true')}>
              <option value="true">Ativo</option><option value="false">Inativo</option>
            </select>
          </Field>
          <Field label="Observações" className="span-all"><textarea className="form-control" rows={2} value={form.notes} onChange={(e) => set('notes', e.target.value)} /></Field>
        </div>
      </Modal>
    </>
  )
}

export default Suppliers
