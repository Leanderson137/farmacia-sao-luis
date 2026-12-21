import { useEffect, useState } from 'react'
import { useSearchParams } from '@/lib/navigation'
import { Plus } from 'lucide-react'
import Layout from '@/components/Layout'
import { Badge, Card, Empty, ErrorMessage, Field, Loading, Modal, PageHeader, Table, Tabs } from '@/components/ui'
import { useAction, useApi } from '@/hooks/useApi'
import { campaignsApi, productsApi, settingsApi, type Row } from '@/services/adminApi'
import Fiscal from '@/screens/configuracoes/Fiscal'
import Audit from '@/screens/configuracoes/Audit'
import ReferenceTables from '@/screens/configuracoes/ReferenceTables'
import ProductPicker from '@/components/ProductPicker'
import { date, formatCnpj } from '@/utils/format'

const SettingsPage = () => {
  const [params] = useSearchParams()
  const [tab, setTab] = useState<'company' | 'campaigns' | 'tables' | 'fiscal' | 'audit'>(params.get('aba') === 'tabelas' ? 'tables' : 'company')
  return (
    <Layout>
      <PageHeader title="Configurações" />
      <Tabs value={tab} onChange={setTab} items={[
        { value: 'company', label: 'Empresa' }, { value: 'campaigns', label: 'Campanhas' },
        { value: 'tables', label: 'Tabelas ANVISA' }, { value: 'fiscal', label: 'Notas fiscais' }, { value: 'audit', label: 'Auditoria' }
      ]} />
      {tab === 'company' && <CompanyTab />}
      {tab === 'campaigns' && <CampaignsTab />}
      {tab === 'tables' && <ReferenceTables />}
      {tab === 'fiscal' && <Fiscal />}
      {tab === 'audit' && <Audit />}
    </Layout>
  )
}

const companyFields: Array<{ key: string; label: string; hint?: string; span?: boolean }> = [
  { key: 'legalName', label: 'Razão social', span: true }, { key: 'tradeName', label: 'Nome fantasia' }, { key: 'cnpj', label: 'CNPJ' },
  { key: 'stateRegistration', label: 'Inscrição estadual' }, { key: 'municipalRegistration', label: 'Inscrição municipal' },
  { key: 'addressStreet', label: 'Logradouro', span: true }, { key: 'addressNumber', label: 'Número' }, { key: 'addressDistrict', label: 'Bairro' },
  { key: 'city', label: 'Município' }, { key: 'cityIbgeCode', label: 'Código IBGE do município', hint: '7 dígitos (consulte no site do IBGE).' },
  { key: 'uf', label: 'UF' }, { key: 'zipCode', label: 'CEP' }, { key: 'phone', label: 'Telefone' },
  { key: 'afeNumber', label: 'AFE (ANVISA)' }, { key: 'technicalResponsibleName', label: 'Farmacêutico responsável técnico' },
  { key: 'technicalResponsibleCrf', label: 'CRF do responsável' }
]

const CompanyTab = () => {
  const { data, loading } = useApi(() => settingsApi.company())
  const [form, setForm] = useState<Row>({})
  const [saved, setSaved] = useState(false)
  const action = useAction()
  useEffect(() => { if (data) setForm({ ...data, cnpj: formatCnpj(data.cnpj) }) }, [data])
  if (loading && !data) return <Loading />
  const set = (key: string, value: string) => { setSaved(false); setForm({ ...form, [key]: value }) }
  const save = async () => {
    const result = await action.run(() => settingsApi.saveCompany(form))
    if (result) setSaved(true)
  }
  return (
    <>
      <ErrorMessage message={action.error} />
      {saved && <div className="alert alert-success py-2 small">Dados salvos.</div>}
      <Card title="Dados da farmácia">
        <div className="form-grid">
          {companyFields.map((field) => (
            <Field key={field.key} label={field.label} hint={field.hint} className={field.span ? 'span-2' : ''}>
              <input className="form-control" value={form[field.key] ?? ''} onChange={(e) => set(field.key, e.target.value)} />
            </Field>
          ))}
        </div>
      </Card>
      <Card title="Configuração fiscal (NFC-e)">
        <div className="callout info">Estes dados serão usados quando o emissor de NFC-e for integrado. Defina o regime com o contador.</div>
        <div className="form-grid">
          <Field label="Regime tributário">
            <select className="form-select" value={form.taxRegime ?? ''} onChange={(e) => set('taxRegime', e.target.value)}>
              <option value="">Não definido</option><option value="simples_nacional">Simples Nacional</option>
              <option value="simples_excesso">Simples Nacional (excesso de sublimite)</option><option value="regime_normal">Regime normal</option>
            </select>
          </Field>
          <Field label="Ambiente">
            <select className="form-select" value={form.nfceEnvironment ?? 'homologacao'} onChange={(e) => set('nfceEnvironment', e.target.value)}>
              <option value="homologacao">Homologação (testes)</option><option value="producao">Produção</option>
            </select>
          </Field>
          <Field label="Série da NFC-e"><input type="number" min={1} className="form-control" value={form.nfceSeries ?? 1} onChange={(e) => set('nfceSeries', e.target.value)} /></Field>
          <Field label="Próximo número"><input type="number" min={1} className="form-control" value={form.nfceNextNumber ?? 1} onChange={(e) => set('nfceNextNumber', e.target.value)} /></Field>
          <Field label="Identificador do CSC" hint="O código CSC em si não é guardado aqui."><input className="form-control" value={form.nfceCscId ?? ''} onChange={(e) => set('nfceCscId', e.target.value)} /></Field>
        </div>
      </Card>
      <div className="d-flex justify-content-end">
        <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>{action.busy ? 'Salvando…' : 'Salvar alterações'}</button>
      </div>
    </>
  )
}

const toLocalInput = (value: Date): string => new Date(value.getTime() - value.getTimezoneOffset() * 60000).toISOString().slice(0, 16)

/** Campanhas: desconto automático por produto ou categoria, aplicado no PDV durante o período. */
const CampaignsTab = () => {
  const { data, loading, reload } = useApi(() => campaignsApi.list())
  const categories = useApi(() => productsApi.categories())
  const [editing, setEditing] = useState<Row | null>(null)
  const [form, setForm] = useState<Row>({})
  const action = useAction()

  const open = (campaign: Row | null) => {
    action.setError('')
    setEditing(campaign ?? {})
    setForm(campaign ? {
      name: campaign.name, discountPercent: String(campaign.discountPercent), target: campaign.productId ? 'product' : 'category',
      targetId: campaign.productId ?? campaign.categoryId, startsAt: toLocalInput(new Date(campaign.startsAt)),
      endsAt: toLocalInput(new Date(campaign.endsAt)), active: campaign.active
    } : {
      name: '', discountPercent: '10', target: 'category', targetId: categories.data?.[0]?.id ?? '',
      startsAt: toLocalInput(new Date()), endsAt: toLocalInput(new Date(Date.now() + 7 * 86400000)), active: true
    })
  }
  const save = async () => {
    const result = await action.run(() => campaignsApi.save(editing?.id ?? null, {
      name: form.name, discountPercent: Number(String(form.discountPercent).replace(',', '.')),
      productId: form.target === 'product' ? form.targetId : null, categoryId: form.target === 'category' ? form.targetId : null,
      startsAt: new Date(form.startsAt).toISOString(), endsAt: new Date(form.endsAt).toISOString(), active: form.active
    }))
    if (result) { setEditing(null); void reload() }
  }
  const remove = async () => {
    if (!editing?.id) return
    const result = await action.run(() => campaignsApi.remove(editing.id))
    if (result) { setEditing(null); void reload() }
  }
  const now = Date.now()
  const status = (c: Row): ['green' | 'gray' | 'blue', string] => !c.active ? ['gray', 'Pausada']
    : new Date(c.endsAt).getTime() < now ? ['gray', 'Encerrada']
      : new Date(c.startsAt).getTime() > now ? ['blue', 'Agendada'] : ['green', 'Em vigor']

  return (
    <>
      <div className="section-bar">
        <p>O desconto entra sozinho no PDV durante o período. Se duas campanhas valem para o mesmo produto, vale a de maior percentual.</p>
        <button type="button" className="btn btn-primary" onClick={() => open(null)}><Plus size={16} />Nova campanha</button>
      </div>
      <Card flush>
        {loading && !data ? <Loading /> : (data ?? []).length === 0 ? <Empty>Nenhuma campanha cadastrada.</Empty> : (
          <Table>
            <thead><tr><th>Campanha</th><th>Aplica em</th><th className="num">Desconto</th><th>Período</th><th>Situação</th></tr></thead>
            <tbody>
              {(data ?? []).map((c) => {
                const [tone, label] = status(c)
                return (
                  <tr key={c.id} className="clickable" onClick={() => open(c)}>
                    <td className="fw-medium">{c.name}</td>
                    <td>{c.productName ?? c.categoryName}</td>
                    <td className="num">{c.discountPercent}%</td>
                    <td className="muted">{date(c.startsAt)} a {date(c.endsAt)}</td>
                    <td><Badge tone={tone}>{label}</Badge></td>
                  </tr>
                )
              })}
            </tbody>
          </Table>
        )}
      </Card>
      <Modal open={Boolean(editing)} title={editing?.id ? 'Editar campanha' : 'Nova campanha'} onClose={() => setEditing(null)} footer={<>
        {editing?.id && <button type="button" className="btn btn-outline-danger me-auto" onClick={() => void remove()} disabled={action.busy}>Excluir</button>}
        <button type="button" className="btn btn-outline-secondary" onClick={() => setEditing(null)}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>Salvar campanha</button>
      </>}>
        <ErrorMessage message={action.error} />
        <div className="form-grid">
          <Field label="Nome" className="span-2"><input className="form-control" value={form.name ?? ''} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Semana da saúde" /></Field>
          <Field label="Desconto (%)"><input className="form-control" inputMode="decimal" value={form.discountPercent ?? ''} onChange={(e) => setForm({ ...form, discountPercent: e.target.value })} /></Field>
          <Field label="Aplicar em">
            <select className="form-select" value={form.target} onChange={(e) => setForm({ ...form, target: e.target.value, targetId: e.target.value === 'product' ? '' : categories.data?.[0]?.id })}>
              <option value="category">Uma categoria</option><option value="product">Um produto</option>
            </select>
          </Field>
          <Field label={form.target === 'product' ? 'Produto' : 'Categoria'} className="span-2">
            {form.target === 'product'
              ? <ProductPicker size="md" value={form.targetId ?? ''} label={editing?.productId === form.targetId ? editing?.productName : undefined} onChange={(id) => setForm((current) => ({ ...current, targetId: id }))} />
              : (
                <select className="form-select" value={form.targetId ?? ''} onChange={(e) => setForm({ ...form, targetId: e.target.value })}>
                  {(categories.data ?? []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
              )}
          </Field>
          <Field label="Início"><input type="datetime-local" className="form-control" value={form.startsAt ?? ''} onChange={(e) => setForm({ ...form, startsAt: e.target.value })} /></Field>
          <Field label="Fim"><input type="datetime-local" className="form-control" value={form.endsAt ?? ''} onChange={(e) => setForm({ ...form, endsAt: e.target.value })} /></Field>
        </div>
        <label className="form-check">
          <input type="checkbox" className="form-check-input" checked={Boolean(form.active)} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
          <span className="form-check-label">Campanha ativa</span>
        </label>
      </Modal>
    </>
  )
}

export default SettingsPage
