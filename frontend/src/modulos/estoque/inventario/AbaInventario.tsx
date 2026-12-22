import { useState } from 'react'
import { Plus } from 'lucide-react'
import { BarraDaSecao, Campo, Carregando, Cartao, Dinheiro, MensagemDeErro, Modal, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarDataHora } from '@/comum/utils/formato'
import { produtosApi } from '@/modulos/produtos'
import { inventarioApi } from '../api'
import { FolhaDeContagem } from './FolhaDeContagem'

const situacoesDoInventario: Record<string, { label: string; tone: 'blue' | 'green' | 'gray' }> = {
  open: { label: 'Em contagem', tone: 'blue' }, closed: { label: 'Encerrado', tone: 'green' }, cancelled: { label: 'Cancelado', tone: 'gray' }
}

export const AbaInventario = () => {
  const { data, loading, error, reload } = useConsulta(() => inventarioApi.listar())
  const categories = useConsulta(() => produtosApi.categorias())
  const [creating, setCreating] = useState(false)
  const [form, setForm] = useState({ description: '', categoryId: '' })
  const [openId, setOpenId] = useState<string | null>(null)
  const action = useAcao()
  const hasOpen = (data ?? []).some((row) => row.status === 'open')

  const create = async () => {
    const result = await action.run(() => inventarioApi.abrir({ description: form.description, categoryId: form.categoryId || undefined }))
    if (result) { setCreating(false); void reload(); setOpenId(result.id) }
  }

  return (
    <>
      <BarraDaSecao hint="Contagem física do estoque por lote. Ao encerrar, as diferenças viram ajustes de inventário."
        actions={<button type="button" className="btn btn-primary" disabled={hasOpen} onClick={() => { setForm({ description: `Inventário ${new Date().toLocaleDateString('pt-BR')}`, categoryId: '' }); action.setError(''); setCreating(true) }}>
          <Plus size={16} />Novo inventário
        </button>} />
      {hasOpen && <div className="callout info">Há um inventário em contagem. Vendas continuam liberadas: a diferença é aplicada sobre o saldo atual, sem desfazer o que foi vendido durante a contagem.</div>}
      <MensagemDeErro message={error || categories.error} />
      <Cartao flush>
        {!data ? loading && <Carregando /> : data.length === 0 ? <Vazio>Nenhum inventário realizado.</Vazio> : (
          <Tabela>
            <thead><tr><th>Nº</th><th>Descrição</th><th>Escopo</th><th>Situação</th><th className="num">Contados</th><th className="num">Diferença (custo)</th><th>Início</th><th>Encerramento</th></tr></thead>
            <tbody>
              {(data ?? []).map((row) => (
                <tr key={row.id} className="clickable" onClick={() => setOpenId(row.id)}>
                  <td>#{row.countNumber}</td><td className="fw-medium">{row.description}</td><td className="muted">{row.categoryName ?? 'Todo o estoque'}</td>
                  <td><Selo tone={situacoesDoInventario[row.status].tone}>{situacoesDoInventario[row.status].label}</Selo></td>
                  <td className="num">{row.countedCount}/{row.itemCount}</td><td className="num"><Dinheiro value={row.differenceValue} signed /></td>
                  <td className="muted">{formatarDataHora(row.startedAt)}</td>
                  <td className="muted">{row.closedAt ? formatarDataHora(row.closedAt) : '—'}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
      <Modal open={creating} title="Novo inventário" onClose={() => setCreating(false)} size="sm" footer={<>
        <button type="button" className="btn btn-outline-secondary" onClick={() => setCreating(false)}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void create()} disabled={action.busy}>Iniciar contagem</button>
      </>}>
        <MensagemDeErro message={action.error} />
        <Campo label="Descrição *"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></Campo>
        <Campo label="Escopo" hint="Inventários por categoria facilitam a contagem cíclica.">
          <select className="form-select" value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })}>
            <option value="">Todo o estoque</option>
            {(categories.data ?? []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </Campo>
      </Modal>
      {openId && <FolhaDeContagem id={openId} onClose={() => setOpenId(null)} onChanged={() => void reload()} />}
    </>
  )
}
