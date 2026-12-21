import { useEffect, useState } from 'react'
import { Field, Modal, ErrorMessage, Tabs } from '@/components/ui'
import { catalogApi, productsApi, type Row } from '@/services/adminApi'
import { useAction } from '@/hooks/useApi'
import { money } from '@/utils/format'

const emptyProduct = {
  name: '', activeIngredient: '', concentration: '', presentation: '', manufacturer: '', barcode: '', sku: '',
  categoryId: '', unitOfMeasure: 'UN', salePrice: '', pmc: '', minimumStock: '0', alertDaysBeforeExpiry: '30',
  anvisaRegistration: '', drugType: '', tarja: '', controlList: '', requiresPrescription: false, retainsPrescription: false,
  ncm: '', cest: '', taxOrigin: '', active: true
}

type FormState = typeof emptyProduct

const fromProduct = (product: Row): FormState => ({
  ...emptyProduct,
  ...Object.fromEntries(Object.keys(emptyProduct).map((key) => {
    const value = product[key]
    if (typeof emptyProduct[key as keyof FormState] === 'boolean') return [key, Boolean(value)]
    if (key === 'salePrice' || key === 'pmc') return [key, value === null || value === undefined ? '' : String(value).replace('.', ',')]
    return [key, value === null || value === undefined ? '' : String(value)]
  }))
}) as FormState

/** Campos que a tabela da ANVISA/CMED preenche (preço de venda, categoria e estoque ficam com a farmácia). */
const fromDraft = (draft: Row): Partial<FormState> => ({
  name: draft.name ?? '', activeIngredient: draft.activeIngredient ?? '', concentration: draft.concentration ?? '',
  presentation: draft.presentation ?? '', manufacturer: draft.manufacturer ?? '', barcode: draft.barcode ?? '',
  pmc: draft.pmc === null || draft.pmc === undefined ? '' : String(draft.pmc).replace('.', ','),
  anvisaRegistration: draft.anvisaRegistration ?? '', drugType: draft.drugType ?? '', tarja: draft.tarja ?? '',
  controlList: draft.controlList ?? '', requiresPrescription: Boolean(draft.requiresPrescription),
  retainsPrescription: Boolean(draft.retainsPrescription)
})

const ProductForm = ({ open, product, draft = null, categories, onClose, onSaved }: {
  open: boolean
  product: Row | null
  /** Item da tabela ANVISA/CMED usado para preencher um produto novo. */
  draft?: Row | null
  categories: Array<{ id: string; name: string }>
  onClose: () => void
  onSaved: (product: Row) => void
}) => {
  const [form, setForm] = useState<FormState>(emptyProduct)
  const [tab, setTab] = useState<'geral' | 'regulatorio' | 'fiscal'>('geral')
  const [reference, setReference] = useState<Row | null>(null)
  const { busy, error, setError, run } = useAction()

  useEffect(() => {
    if (open) {
      const base = { ...emptyProduct, categoryId: categories[0]?.id ?? '' }
      setForm(product ? fromProduct(product) : draft ? { ...base, ...fromDraft(draft.draft) } : base)
      setReference(draft)
      setTab('geral')
      setError('')
    }
  }, [open, product, draft, categories, setError])

  // Procura o código de barras na tabela da CMED para mostrar o Preço Fábrica e oferecer o preenchimento.
  const barcode = form.barcode
  useEffect(() => {
    if (!open || !/^\d{8}$|^\d{12,14}$/.test(barcode)) { setReference(null); return }
    if (reference && [reference.ean1, reference.ean2, reference.ean3].includes(barcode)) return
    let active = true
    const timer = setTimeout(() => {
      catalogApi.byEan(barcode).then((found) => { if (active) setReference(found) }).catch(() => undefined)
    }, 300)
    return () => { active = false; clearTimeout(timer) }
  }, [open, barcode]) // eslint-disable-line react-hooks/exhaustive-deps

  const set = <K extends keyof FormState>(key: K, value: FormState[K]) => setForm((current) => ({ ...current, [key]: value }))
  const fillFromReference = () => {
    if (!reference) return
    setForm((current) => ({ ...current, ...fromDraft({ ...reference.draft, barcode: current.barcode || reference.draft.barcode }) }))
  }

  const save = async () => {
    const payload: Row = { ...form }
    for (const key of ['pmc', 'drugType', 'tarja', 'controlList', 'ncm', 'cest', 'taxOrigin', 'sku']) {
      if (payload[key] === '') payload[key] = null
    }
    const saved = await run(() => product ? productsApi.update(product.id, payload) : productsApi.create(payload))
    if (saved) onSaved(saved)
  }

  const controlled = Boolean(form.controlList)

  return (
    <Modal
      open={open}
      title={product ? `Editar ${product.name}` : 'Novo produto'}
      onClose={onClose}
      size="lg"
      footer={<>
        <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={busy}>{busy ? 'Salvando...' : 'Salvar produto'}</button>
      </>}
    >
      <ErrorMessage message={error} />
      {reference && (
        <div className="catalog-hint">
          <div>
            <strong>{reference.productName}</strong> {reference.presentation}
            <div className="catalog-hint-meta">
              {reference.laboratory}
              {reference.pf !== null && <> · Preço Fábrica {money(reference.pf)} (ICMS {reference.icmsRate}%)</>}
              {reference.pmc !== null && <> · PMC {money(reference.pmc)}</>}
            </div>
            {(reference.warnings as string[]).map((warning) => <div key={warning} className="catalog-hint-warning">{warning}</div>)}
          </div>
          {!draft && <button type="button" className="btn btn-sm btn-outline-secondary" onClick={fillFromReference}>Preencher com a tabela</button>}
        </div>
      )}
      <Tabs value={tab} onChange={setTab} items={[
        { value: 'geral', label: 'Dados gerais' },
        { value: 'regulatorio', label: 'Regulatório' },
        { value: 'fiscal', label: 'Fiscal' }
      ]} />

      {tab === 'geral' && (
        <div className="form-grid">
          <Field label="Nome do produto *" className="span-2">
            <input className="form-control" value={form.name} onChange={(e) => set('name', e.target.value)} maxLength={200} autoFocus />
          </Field>
          <Field label="Categoria *">
            <select className="form-select" value={form.categoryId} onChange={(e) => set('categoryId', e.target.value)}>
              {categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
            </select>
          </Field>
          <Field label="Princípio ativo"><input className="form-control" value={form.activeIngredient} onChange={(e) => set('activeIngredient', e.target.value)} /></Field>
          <Field label="Concentração"><input className="form-control" value={form.concentration} onChange={(e) => set('concentration', e.target.value)} placeholder="500 mg" /></Field>
          <Field label="Apresentação"><input className="form-control" value={form.presentation} onChange={(e) => set('presentation', e.target.value)} placeholder="Caixa com 10 comprimidos" /></Field>
          <Field label="Fabricante"><input className="form-control" value={form.manufacturer} onChange={(e) => set('manufacturer', e.target.value)} /></Field>
          <Field label="Código de barras (EAN)"><input className="form-control" value={form.barcode} onChange={(e) => set('barcode', e.target.value.replace(/\D/g, ''))} maxLength={14} inputMode="numeric" /></Field>
          <Field label="SKU interno" hint="Gerado automaticamente se vazio."><input className="form-control" value={form.sku} onChange={(e) => set('sku', e.target.value)} /></Field>
          <Field label="Preço de venda (R$) *"><input className="form-control" value={form.salePrice} onChange={(e) => set('salePrice', e.target.value)} inputMode="decimal" placeholder="0,00" /></Field>
          <Field label="PMC (R$)" hint="Preço máximo ao consumidor (CMED)."><input className="form-control" value={form.pmc} onChange={(e) => set('pmc', e.target.value)} inputMode="decimal" /></Field>
          <Field label="Unidade"><input className="form-control" value={form.unitOfMeasure} onChange={(e) => set('unitOfMeasure', e.target.value.toUpperCase())} maxLength={6} /></Field>
          <Field label="Estoque mínimo"><input type="number" min={0} className="form-control" value={form.minimumStock} onChange={(e) => set('minimumStock', e.target.value)} /></Field>
          <Field label="Alertar validade com (dias)"><input type="number" min={1} className="form-control" value={form.alertDaysBeforeExpiry} onChange={(e) => set('alertDaysBeforeExpiry', e.target.value)} /></Field>
          <Field label="Situação">
            <select className="form-select" value={form.active ? 'true' : 'false'} onChange={(e) => set('active', e.target.value === 'true')}>
              <option value="true">Ativo</option><option value="false">Inativo</option>
            </select>
          </Field>
        </div>
      )}

      {tab === 'regulatorio' && (
        <>
          <div className="form-grid">
            <Field label="Registro na ANVISA"><input className="form-control" value={form.anvisaRegistration} onChange={(e) => set('anvisaRegistration', e.target.value)} maxLength={20} /></Field>
            <Field label="Tipo">
              <select className="form-select" value={form.drugType} onChange={(e) => set('drugType', e.target.value)}>
                <option value="">Não informado</option><option value="referencia">Referência</option>
                <option value="generico">Genérico</option><option value="similar">Similar</option>
                <option value="nao_medicamento">Não é medicamento</option>
              </select>
            </Field>
            <Field label="Tarja">
              <select className="form-select" value={form.tarja} onChange={(e) => set('tarja', e.target.value)}>
                <option value="">Não informada</option><option value="sem_tarja">Sem tarja (MIP)</option>
                <option value="vermelha">Vermelha</option><option value="preta">Preta</option>
              </select>
            </Field>
            <Field label="Controle especial" hint="Portaria 344/98 ou antimicrobiano (RDC 471/2021).">
              <select className="form-select" value={form.controlList} onChange={(e) => set('controlList', e.target.value)}>
                <option value="">Não controlado</option>
                {['A1', 'A2', 'A3', 'B1', 'B2', 'C1', 'C2', 'C3', 'C4', 'C5'].map((list) => <option key={list} value={list}>Lista {list}</option>)}
                <option value="ANTIMICROBIANO">Antimicrobiano</option>
              </select>
            </Field>
          </div>
          <div className="form-check mb-2">
            <input id="rx-required" type="checkbox" className="form-check-input" checked={controlled || form.requiresPrescription}
              disabled={controlled} onChange={(e) => set('requiresPrescription', e.target.checked)} />
            <label htmlFor="rx-required" className="form-check-label">Venda sob prescrição médica</label>
          </div>
          <div className="form-check">
            <input id="rx-retained" type="checkbox" className="form-check-input" checked={controlled || form.retainsPrescription}
              disabled={controlled} onChange={(e) => set('retainsPrescription', e.target.checked)} />
            <label htmlFor="rx-retained" className="form-check-label">Retém a receita (o PDV pede os dados da receita)</label>
          </div>
          {controlled && <div className="callout info mt-3 mb-0">Produtos controlados sempre exigem e retêm receita, e entram no livro de controlados.</div>}
        </>
      )}

      {tab === 'fiscal' && (
        <>
          <div className="callout info">
            O perfil tributário completo (CST/CSOSN, CFOP, alíquotas e IBS/CBS) depende do regime da farmácia e será configurado com o contador junto com a emissão da NFC-e.
          </div>
          <div className="form-grid">
            <Field label="NCM" hint="8 dígitos."><input className="form-control" value={form.ncm} onChange={(e) => set('ncm', e.target.value.replace(/\D/g, ''))} maxLength={8} inputMode="numeric" /></Field>
            <Field label="CEST" hint="7 dígitos."><input className="form-control" value={form.cest} onChange={(e) => set('cest', e.target.value.replace(/\D/g, ''))} maxLength={7} inputMode="numeric" /></Field>
            <Field label="Origem da mercadoria">
              <select className="form-select" value={form.taxOrigin} onChange={(e) => set('taxOrigin', e.target.value)}>
                <option value="">Não informada</option>
                <option value="0">0 - Nacional</option>
                <option value="1">1 - Estrangeira (importação direta)</option>
                <option value="2">2 - Estrangeira (mercado interno)</option>
                {[3, 4, 5, 6, 7, 8].map((code) => <option key={code} value={code}>{code}</option>)}
              </select>
            </Field>
          </div>
        </>
      )}
    </Modal>
  )
}

export default ProductForm
