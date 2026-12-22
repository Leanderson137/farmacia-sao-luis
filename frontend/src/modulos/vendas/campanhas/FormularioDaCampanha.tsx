import { useState } from 'react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { produtosApi, SeletorDeProduto } from '@/modulos/produtos'
import { campanhasApi } from '../api'
import type { CampanhaResponse } from '../tipos'
import { campanhaNova, daCampanha, paraRequest, type DadosDaCampanha } from './dados'

/** Cadastra, altera ou exclui uma campanha. */
export const FormularioDaCampanha = ({ campaign, onClose, onSaved }: {
  campaign: CampanhaResponse | null; onClose: () => void; onSaved: () => void
}) => {
  const categories = useConsulta(() => produtosApi.categorias())
  const [form, setForm] = useState(() => campaign ? daCampanha(campaign) : campanhaNova(''))
  const action = useAcao()
  const set = <K extends keyof DadosDaCampanha>(key: K, value: DadosDaCampanha[K]) => setForm((current) => ({ ...current, [key]: value }))
  // Sem escolha, vale a primeira categoria da lista (a que aparece no campo).
  const firstCategory = categories.data?.[0]?.id ?? ''
  const targetId = form.targetId || (form.target === 'category' ? firstCategory : '')

  const save = async () => {
    const dados = paraRequest({ ...form, targetId })
    const result = await action.run(() => campaign ? campanhasApi.atualizar(campaign.id, dados) : campanhasApi.cadastrar(dados))
    if (result) onSaved()
  }
  const remove = async () => {
    if (!campaign) return
    const result = await action.run(() => campanhasApi.excluir(campaign.id))
    if (result) onSaved()
  }

  return (
    <Modal open title={campaign ? 'Editar campanha' : 'Nova campanha'} onClose={onClose} footer={<>
      {campaign && <button type="button" className="btn btn-outline-danger me-auto" onClick={() => void remove()} disabled={action.busy}>Excluir</button>}
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
      <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>Salvar campanha</button>
    </>}>
      <MensagemDeErro message={action.error || categories.error} />
      <div className="form-grid">
        <Campo label="Nome" className="span-2"><input className="form-control" value={form.name} onChange={(e) => set('name', e.target.value)} placeholder="Semana da saúde" /></Campo>
        <Campo label="Desconto (%)"><input className="form-control" inputMode="decimal" value={form.discountPercent} onChange={(e) => set('discountPercent', e.target.value)} /></Campo>
        <Campo label="Aplicar em">
          <select className="form-select" value={form.target} onChange={(e) => setForm({ ...form, target: e.target.value as DadosDaCampanha['target'], targetId: '' })}>
            <option value="category">Uma categoria</option><option value="product">Um produto</option>
          </select>
        </Campo>
        <Campo label={form.target === 'product' ? 'Produto' : 'Categoria'} className="span-2">
          {form.target === 'product'
            ? <SeletorDeProduto size="md" value={targetId} label={campaign?.productId === targetId ? campaign.productName ?? undefined : undefined} onChange={(id) => set('targetId', id)} />
            : (
              <select className="form-select" value={targetId} onChange={(e) => set('targetId', e.target.value)}>
                {(categories.data ?? []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            )}
        </Campo>
        <Campo label="Início"><input type="datetime-local" className="form-control" value={form.startsAt} onChange={(e) => set('startsAt', e.target.value)} /></Campo>
        <Campo label="Fim"><input type="datetime-local" className="form-control" value={form.endsAt} onChange={(e) => set('endsAt', e.target.value)} /></Campo>
      </div>
      <label className="form-check">
        <input type="checkbox" className="form-check-input" checked={form.active} onChange={(e) => set('active', e.target.checked)} />
        <span className="form-check-label">Campanha ativa</span>
      </label>
    </Modal>
  )
}
