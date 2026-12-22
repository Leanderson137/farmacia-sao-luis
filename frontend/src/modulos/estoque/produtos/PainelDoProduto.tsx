import { useEffect, useRef, useState } from 'react'
import { Pencil, X } from 'lucide-react'
import { Carregando, MensagemDeErro } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { type LoteDoProdutoResponse, nomeDoControle, type ProdutoDetalheResponse, produtosApi } from '@/modulos/produtos'
import { movimentacoesApi } from '../api'
import { type AcaoDoLote, JanelaDoLote } from '../lotes/JanelaDoLote'
import { LotesDoProduto, temSaldo } from './LotesDoProduto'
import { MovimentacoesDoProduto } from './MovimentacoesDoProduto'
import { NumerosDoProduto } from './NumerosDoProduto'
import './PainelDoProduto.css'

/** Painel lateral do produto: números principais, lotes em ordem de validade e movimentações. */
export const PainelDoProduto = ({ id, onClose, onEdit, onChanged }: { id: string; onClose: () => void; onEdit?: (product: ProdutoDetalheResponse) => void; onChanged: () => void }) => {
  const product = useConsulta(() => produtosApi.buscar(id), [id])
  const movements = useConsulta(() => movimentacoesApi.listar({ productId: id, limit: 100 }), [id])
  const [tab, setTab] = useState<'lots' | 'movements'>('lots')
  const [action, setAction] = useState<{ lot: LoteDoProdutoResponse; type: AcaoDoLote } | null>(null)
  const p = product.data
  const reload = () => { void product.reload(); void movements.reload(); onChanged() }
  const panelRef = useRef<HTMLElement>(null)

  // Esc fecha o painel (quando nenhuma janela está aberta por cima).
  useEffect(() => {
    const onKey = (event: globalThis.KeyboardEvent) => { if (event.key === 'Escape' && !action) onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [action, onClose])
  useEffect(() => { panelRef.current?.focus() }, [])

  return (
    <div className="stk-drawer-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <aside className="stk-drawer" role="dialog" aria-modal="true" aria-label={p?.name ?? 'Produto'} tabIndex={-1} ref={panelRef}>
        <header className="stk-drawer-head">
          <div>
            <h2>{p?.name ?? (product.error ? 'Produto' : 'Carregando…')}</h2>
            {p && (
              <p className="stk-drawer-sub">
                {[p.activeIngredient, p.concentration, p.categoryName].filter(Boolean).join(' · ')}
                {p.barcode && <span className="stk-code">EAN {p.barcode}</span>}
              </p>
            )}
            {p && (p.controlList || p.requiresPrescription || !p.active) && (
              <p className="stk-drawer-tags">
                {p.controlList && <em className="stk-tag control">{nomeDoControle(p.controlList)}</em>}
                {!p.controlList && p.requiresPrescription && <em className="stk-tag">Sob prescrição</em>}
                {!p.active && <em className="stk-tag">Inativo</em>}
              </p>
            )}
          </div>
          <button type="button" className="stk-close" onClick={onClose} aria-label="Fechar (Esc)"><X size={19} /></button>
        </header>

        <MensagemDeErro message={product.error || movements.error} />
        {!p ? product.loading && <Carregando /> : (
          <div className="stk-drawer-body">
            <NumerosDoProduto product={p} />

            <div className="stk-drawer-actions">
              {onEdit && <button type="button" className="stk-btn ghost" onClick={() => onEdit(p)}><Pencil size={15} />Editar cadastro</button>}
            </div>

            <div className="stk-segment" role="tablist">
              <button type="button" role="tab" aria-selected={tab === 'lots'} className={tab === 'lots' ? 'active' : ''} onClick={() => setTab('lots')}>Lotes <span>{p.lots.filter(temSaldo).length}</span></button>
              <button type="button" role="tab" aria-selected={tab === 'movements'} className={tab === 'movements' ? 'active' : ''} onClick={() => setTab('movements')}>Movimentações</button>
            </div>

            {tab === 'lots' && <LotesDoProduto product={p} onAction={(lot, type) => setAction({ lot, type })} />}
            {tab === 'movements' && <MovimentacoesDoProduto movements={movements.data} loading={movements.loading} />}
          </div>
        )}
        {action && <JanelaDoLote lot={action.lot} action={action.type} onClose={() => setAction(null)} onSaved={() => { setAction(null); reload() }} />}
      </aside>
    </div>
  )
}
