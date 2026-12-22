import { useState } from 'react'
import { Abas, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { formatarDinheiro } from '@/comum/utils/formato'
import type { CatalogoResponse } from '@/modulos/anvisa'
import { produtosApi } from '../api'
import type { CategoriaResponse, ProdutoResponse } from '../tipos'
import { type CampoDoFormulario, type DadosDoFormulario, doProduto, doRascunho, paraRequest, produtoVazio } from './dados'
import { DadosFiscais } from './DadosFiscais'
import { DadosGerais } from './DadosGerais'
import { DadosRegulatorios } from './DadosRegulatorios'
import { useReferenciaDaCmed } from './useReferenciaDaCmed'

/** Cadastra ou altera um produto. Com "draft" (item da tabela ANVISA/CMED), começa preenchido. */
export const FormularioDeProduto = ({ product, draft = null, categories, onClose, onSaved }: {
  product: ProdutoResponse | null
  draft?: CatalogoResponse | null
  categories: CategoriaResponse[]
  onClose: () => void
  onSaved: (product: ProdutoResponse) => void
}) => {
  const [form, setForm] = useState<DadosDoFormulario>(() => product ? doProduto(product)
    : { ...produtoVazio, categoryId: categories[0]?.id ?? '', ...(draft && doRascunho(draft.draft)) })
  const [tab, setTab] = useState<'geral' | 'regulatorio' | 'fiscal'>('geral')
  const { busy, error, run } = useAcao()
  const reference = useReferenciaDaCmed(form.barcode, draft)

  const set: CampoDoFormulario['set'] = (key, value) => setForm((current) => ({ ...current, [key]: value }))
  const fillFromReference = () => {
    if (!reference) return
    setForm((current) => ({ ...current, ...doRascunho({ ...reference.draft, barcode: current.barcode || reference.draft.barcode }) }))
  }

  const save = async () => {
    const payload = paraRequest(form)
    const saved = await run(() => product ? produtosApi.atualizar(product.id, payload) : produtosApi.cadastrar(payload))
    if (saved) onSaved(saved)
  }

  return (
    <Modal
      open
      title={product ? `Editar ${product.name}` : 'Novo produto'}
      onClose={onClose}
      size="lg"
      footer={<>
        <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={busy}>{busy ? 'Salvando...' : 'Salvar produto'}</button>
      </>}
    >
      <MensagemDeErro message={error} />
      {reference && (
        <div className="catalog-hint">
          <div>
            <strong>{reference.productName}</strong> {reference.presentation}
            <div className="catalog-hint-meta">
              {reference.laboratory}
              {reference.pf !== null && <> · Preço Fábrica {formatarDinheiro(reference.pf)} (ICMS {reference.icmsRate}%)</>}
              {reference.pmc !== null && <> · PMC {formatarDinheiro(reference.pmc)}</>}
            </div>
            {reference.warnings.map((warning) => <div key={warning} className="catalog-hint-warning">{warning}</div>)}
          </div>
          {!draft && <button type="button" className="btn btn-sm btn-outline-secondary" onClick={fillFromReference}>Preencher com a tabela</button>}
        </div>
      )}
      <Abas value={tab} onChange={setTab} items={[
        { value: 'geral', label: 'Dados gerais' },
        { value: 'regulatorio', label: 'Regulatório' },
        { value: 'fiscal', label: 'Fiscal' }
      ]} />

      {tab === 'geral' && <DadosGerais form={form} set={set} categories={categories} />}

      {tab === 'regulatorio' && <DadosRegulatorios form={form} set={set} />}

      {tab === 'fiscal' && <DadosFiscais form={form} set={set} />}
    </Modal>
  )
}
