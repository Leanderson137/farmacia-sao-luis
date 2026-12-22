import { useState } from 'react'
import { Plus } from 'lucide-react'
import { BarraDaSecao, BarraDeFiltros, Campo, Carregando, Cartao, MensagemDeErro, Modal, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarCnpj, formatarData, formatarDinheiro } from '@/comum/utils/formato'
import { fornecedoresApi } from '../api'
import type { FornecedorResponse } from '../tipos'

const fornecedorVazio = {
  cnpj: '', legalName: '', tradeName: '', stateRegistration: '', phone: '', email: '', contactName: '',
  leadTimeDays: '3', paymentTermsDays: '30', notes: '', active: true
}

export const AbaFornecedores = () => {
  const [showInactive, setShowInactive] = useState(false)
  const [search, setSearch] = useState('')
  const { data, loading, error, reload } = useConsulta(() => fornecedoresApi.listar({ active: showInactive ? 'all' : undefined }), [showInactive])
  const [editing, setEditing] = useState<FornecedorResponse | 'novo' | null>(null)
  const [form, setForm] = useState(fornecedorVazio)
  const action = useAcao()

  const open = (supplier: FornecedorResponse | null) => {
    setEditing(supplier ?? 'novo')
    setForm(supplier ? {
      cnpj: formatarCnpj(supplier.cnpj), legalName: supplier.legalName, tradeName: supplier.tradeName ?? '',
      stateRegistration: supplier.stateRegistration ?? '', phone: supplier.phone ?? '', email: supplier.email ?? '',
      contactName: supplier.contactName ?? '', leadTimeDays: String(supplier.leadTimeDays), paymentTermsDays: String(supplier.paymentTermsDays),
      notes: supplier.notes ?? '', active: supplier.active
    } : fornecedorVazio)
    action.setError('')
  }
  const save = async () => {
    const result = await action.run(() => editing && editing !== 'novo' ? fornecedoresApi.atualizar(editing.id, form) : fornecedoresApi.cadastrar(form))
    if (result) { setEditing(null); void reload() }
  }
  const set = (key: keyof typeof fornecedorVazio, value: string | boolean) => setForm((current) => ({ ...current, [key]: value }))
  const term = search.toLowerCase()
  const rows = (data ?? []).filter((row) => !term || `${row.legalName} ${row.tradeName ?? ''} ${row.cnpj}`.toLowerCase().includes(term.replace(/[./-]/g, '')) || `${row.legalName} ${row.tradeName ?? ''}`.toLowerCase().includes(term))

  return (
    <>
      <BarraDaSecao hint="Distribuidoras e laboratórios, com prazo de entrega e de pagamento."
        actions={<button type="button" className="btn btn-primary" onClick={() => open(null)}><Plus size={16} />Novo fornecedor</button>} />
      <BarraDeFiltros>
        <Campo label="Buscar"><input className="form-control" value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Nome ou CNPJ" /></Campo>
        <div className="form-check align-self-center">
          <input id="inactive" type="checkbox" className="form-check-input" checked={showInactive} onChange={(e) => setShowInactive(e.target.checked)} />
          <label htmlFor="inactive" className="form-check-label">Mostrar inativos</label>
        </div>
      </BarraDeFiltros>
      <MensagemDeErro message={error} />
      <Cartao flush>
        {loading && !data ? <Carregando /> : rows.length === 0 ? <Vazio>Nenhum fornecedor cadastrado.</Vazio> : (
          <Tabela>
            <thead><tr><th>Fornecedor</th><th>CNPJ</th><th>Contato</th><th className="num">Entrega</th><th className="num">Pagamento</th><th>Última compra</th><th className="num">A pagar</th></tr></thead>
            <tbody>
              {rows.map((row) => (
                <tr key={row.id} className="clickable" onClick={() => open(row)}>
                  <td><div className="fw-medium">{row.tradeName || row.legalName}</div>{row.tradeName && <div className="muted">{row.legalName}</div>}{!row.active && <Selo>Inativo</Selo>}</td>
                  <td className="muted">{formatarCnpj(row.cnpj)}</td>
                  <td className="muted">{[row.contactName, row.phone, row.email].filter(Boolean).join(' · ') || '—'}</td>
                  <td className="num">{row.leadTimeDays} dias</td>
                  <td className="num">{row.paymentTermsDays} dias</td>
                  <td className="muted">{row.lastPurchaseAt ? formatarData(row.lastPurchaseAt) : '—'}</td>
                  <td className="num">{formatarDinheiro(row.openPayables)}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
      <Modal open={Boolean(editing)} title={editing === 'novo' ? 'Novo fornecedor' : 'Editar fornecedor'} onClose={() => setEditing(null)} size="lg" footer={<>
        <button type="button" className="btn btn-outline-secondary" onClick={() => setEditing(null)}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>Salvar</button>
      </>}>
        <MensagemDeErro message={action.error} />
        <div className="form-grid">
          <Campo label="CNPJ *"><input className="form-control" value={form.cnpj} onChange={(e) => set('cnpj', e.target.value)} placeholder="00.000.000/0000-00" /></Campo>
          <Campo label="Razão social *" className="span-2"><input className="form-control" value={form.legalName} onChange={(e) => set('legalName', e.target.value)} /></Campo>
          <Campo label="Nome fantasia"><input className="form-control" value={form.tradeName} onChange={(e) => set('tradeName', e.target.value)} /></Campo>
          <Campo label="Inscrição estadual"><input className="form-control" value={form.stateRegistration} onChange={(e) => set('stateRegistration', e.target.value)} /></Campo>
          <Campo label="Contato"><input className="form-control" value={form.contactName} onChange={(e) => set('contactName', e.target.value)} /></Campo>
          <Campo label="Telefone"><input className="form-control" value={form.phone} onChange={(e) => set('phone', e.target.value)} /></Campo>
          <Campo label="E-mail"><input type="email" className="form-control" value={form.email} onChange={(e) => set('email', e.target.value)} /></Campo>
          <Campo label="Prazo de entrega (dias)"><input type="number" min={0} className="form-control" value={form.leadTimeDays} onChange={(e) => set('leadTimeDays', e.target.value)} /></Campo>
          <Campo label="Prazo de pagamento (dias)" hint="Vencimento padrão das notas."><input type="number" min={0} className="form-control" value={form.paymentTermsDays} onChange={(e) => set('paymentTermsDays', e.target.value)} /></Campo>
          <Campo label="Situação">
            <select className="form-select" value={form.active ? 'true' : 'false'} onChange={(e) => set('active', e.target.value === 'true')}>
              <option value="true">Ativo</option><option value="false">Inativo</option>
            </select>
          </Campo>
          <Campo label="Observações" className="span-all"><textarea className="form-control" rows={2} value={form.notes} onChange={(e) => set('notes', e.target.value)} /></Campo>
        </div>
      </Modal>
    </>
  )
}
