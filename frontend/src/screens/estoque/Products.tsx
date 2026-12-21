import { KeyboardEvent, useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import { ChevronRight, Download, MinusCircle, Pencil, Plus, Search, SlidersHorizontal, Trash2, X } from 'lucide-react'
import ProductForm from '@/screens/estoque/ProductForm'
import { LotActionModal, type LotAction } from '@/screens/estoque/StockModals'
import { Empty, ErrorMessage, Loading } from '@/components/ui'
import { useApi } from '@/hooks/useApi'
import { downloadCsv, movementsApi, productsApi, type Row } from '@/services/adminApi'
import { date, dateTime, money, movementLabels, number, percent } from '@/utils/format'

/** Situações do estoque; cada uma vira um filtro com a contagem ao lado. */
const situations = [
  { value: 'all', label: 'Ativos' },
  { value: 'low', label: 'Abaixo do mínimo', tone: 'red' },
  { value: 'expiring', label: 'Perto de vencer', tone: 'amber' },
  { value: 'expired', label: 'Com vencidos', tone: 'red' },
  { value: 'out', label: 'Sem estoque' },
  { value: 'controlled', label: 'Controlados' },
  { value: 'inactive', label: 'Inativos' }
] as const
type Situation = typeof situations[number]['value']

const sorts = [
  { value: 'stock', label: 'Com estoque primeiro' },
  { value: 'level', label: 'Mais perto do mínimo' },
  { value: 'expiry', label: 'Vence primeiro' },
  { value: 'value', label: 'Maior valor parado' },
  { value: 'name', label: 'Nome, de A a Z' }
] as const
type Sort = typeof sorts[number]['value']
const defaultSort: Partial<Record<Situation, Sort>> = { low: 'level', out: 'name', expiring: 'expiry', expired: 'expiry' }

const DAY = 86_400_000
export const daysUntil = (value: string): number => {
  const today = new Date(); today.setHours(0, 0, 0, 0)
  return Math.round((new Date(`${value.slice(0, 10)}T00:00:00`).getTime() - today.getTime()) / DAY)
}
export const relative = (days: number): string => {
  if (days < 0) return days === -1 ? 'venceu ontem' : `venceu há ${-days} dias`
  if (days === 0) return 'vence hoje'
  if (days === 1) return 'vence amanhã'
  if (days < 45) return `em ${days} dias`
  const months = Math.round(days / 30)
  if (months < 24) return `em ${months} meses`
  return `em ${number(days / 365, 1)} anos`
}
export const compactMoney = (value: number): string =>
  value >= 1_000_000 ? `R$ ${number(value / 1_000_000, 2)} mi` : value >= 10_000 ? `R$ ${number(value / 1_000, 1)} mil` : money(value)

const controlLabel = (list: string): string => list === 'ANTIMICROBIANO' ? 'Antimicrobiano' : `Lista ${list}`

/** Barra do nível de estoque: a marca fina é o mínimo; vermelho abaixo dele, âmbar perto. */
const Level = ({ quantity, minimum }: { quantity: number; minimum: number }) => {
  const ceiling = Math.max(minimum * 3, 1)
  const tone = quantity <= minimum ? 'low' : quantity <= minimum * 1.5 ? 'warn' : 'ok'
  return (
    <span className={`stk-level ${tone}`} aria-hidden>
      <span className="stk-level-fill" style={{ width: `${Math.min(quantity / ceiling, 1) * 100}%` }} />
      {minimum > 0 && <span className="stk-level-min" style={{ left: `${(minimum / ceiling) * 100}%` }} />}
    </span>
  )
}

const Expiry = ({ value, alertDays }: { value: string | null; alertDays: number }) => {
  if (!value) return <span className="stk-faint">—</span>
  const days = daysUntil(value)
  const tone = days <= alertDays ? 'red' : days <= 60 ? 'amber' : ''
  return (
    <span className={`stk-expiry ${tone}`}>
      <span>{date(value)}</span>
      <small>{relative(days)}</small>
    </span>
  )
}

const Products = () => {
  const [search, setSearch] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [situation, setSituation] = useState<Situation>('all')
  const [sort, setSort] = useState<Sort>('stock')
  const [term, setTerm] = useState('')
  const [pages, setPages] = useState(1)
  const categories = useApi(() => productsApi.categories())
  const listRef = useRef<HTMLDivElement>(null)

  // A busca vai para o servidor (são milhares de produtos com a tabela da ANVISA).
  useEffect(() => {
    const timer = setTimeout(() => { setTerm(search.trim()); setPages(1) }, 250)
    return () => clearTimeout(timer)
  }, [search])
  useEffect(() => { setPages(1) }, [categoryId, situation, sort])

  const chooseSituation = (value: Situation) => {
    setSituation(value)
    setSort(defaultSort[value] ?? 'stock')
  }

  const filters = {
    search: term || undefined, categoryId: categoryId || undefined,
    situation: situation === 'all' ? undefined : situation
  }
  const PAGE = 100
  const products = useApi(() => productsApi.list({ ...filters, limit: PAGE * pages, sort }), [term, categoryId, situation, sort, pages])
  const summary = useApi(() => productsApi.summary(filters), [term, categoryId, situation])
  const overview = useApi(() => productsApi.overview({ search: term || undefined, categoryId: categoryId || undefined }), [term, categoryId])

  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Row | null>(null)
  const [detailId, setDetailId] = useState<string | null>(null)

  const rows = products.data ?? []
  const total = summary.data?.count ?? rows.length
  const reload = () => { void products.reload(); void summary.reload(); void overview.reload() }

  const exportCsv = async () => downloadCsv('estoque.csv', [
    { key: 'name', label: 'Produto' }, { key: 'categoryName', label: 'Categoria' }, { key: 'barcode', label: 'EAN' },
    { key: 'availableQuantity', label: 'Estoque válido' }, { key: 'minimumStock', label: 'Mínimo' }, { key: 'expiredQuantity', label: 'Vencido' },
    { key: 'averageCost', label: 'Custo médio' }, { key: 'salePrice', label: 'Preço' }, { key: 'stockValue', label: 'Valor em estoque' },
    { key: 'nextExpiration', label: 'Próxima validade' }, { key: 'controlList', label: 'Controle' }
  ], await productsApi.list({ ...filters, sort, limit: 'all' }))

  // ↑ ↓ andam pela lista; Enter abre o produto.
  const onListKey = (event: KeyboardEvent<HTMLDivElement>) => {
    if (event.key !== 'ArrowDown' && event.key !== 'ArrowUp') return
    const items = Array.from(listRef.current?.querySelectorAll<HTMLButtonElement>('.stk-row') ?? [])
    const index = items.indexOf(document.activeElement as HTMLButtonElement)
    const next = items[index + (event.key === 'ArrowDown' ? 1 : -1)]
    if (next) { event.preventDefault(); next.focus() }
  }
  const onSearchKey = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown') { event.preventDefault(); listRef.current?.querySelector<HTMLButtonElement>('.stk-row')?.focus() }
    if (event.key === 'Escape') setSearch('')
  }

  const counts = overview.data ?? {}
  // Os botões ficam no cabeçalho da página, ao lado do título "Estoque".
  const [headerSlot, setHeaderSlot] = useState<HTMLElement | null>(null)
  useEffect(() => { setHeaderSlot(document.getElementById('stk-header-actions')) }, [])
  const actions = (
    <div className="stk-actions">
      <button type="button" className="stk-btn ghost" onClick={() => void exportCsv()} title="Exportar a lista filtrada em CSV"><Download size={16} />Exportar</button>
      <button type="button" className="stk-btn primary" onClick={() => { setEditing(null); setFormOpen(true) }}><Plus size={16} />Novo produto</button>
    </div>
  )

  return (
    <div className="stk">
      <div className="stk-toolbar">
        <label className="stk-search">
          <Search size={17} strokeWidth={1.7} />
          <input value={search} onChange={(e) => setSearch(e.target.value)} onKeyDown={onSearchKey}
            placeholder="Buscar por nome, princípio ativo ou código de barras" aria-label="Buscar produto" />
          {search && <button type="button" onClick={() => setSearch('')} aria-label="Limpar busca"><X size={15} /></button>}
        </label>
        <select className="stk-select" value={categoryId} onChange={(e) => setCategoryId(e.target.value)} aria-label="Categoria">
          <option value="">Todas as categorias</option>
          {(categories.data ?? []).map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
        </select>
        {headerSlot ? createPortal(actions, headerSlot) : actions}
      </div>

      <div className="stk-situations" role="tablist" aria-label="Situação do estoque">
        {situations.map((s) => {
          const count = counts[s.value]
          return (
            <button key={s.value} type="button" role="tab" aria-selected={situation === s.value}
              className={`stk-situation${situation === s.value ? ' active' : ''}`} onClick={() => chooseSituation(s.value)}>
              {'tone' in s && count > 0 && <span className={`stk-dot ${s.tone}`} />}
              {s.label}
              <span className="stk-count">{count === undefined ? '·' : number(count)}</span>
            </button>
          )
        })}
      </div>

      <div className="stk-summary">
        <p>
          <strong>{number(total)}</strong> {total === 1 ? 'produto' : 'produtos'}
          <span className="stk-sep" /> <strong>{number(summary.data?.units ?? 0)}</strong> unidades válidas
          <span className="stk-sep" /> <strong>{compactMoney(summary.data?.value ?? 0)}</strong> a custo
        </p>
        <label className="stk-sort">Ordenar por
          <select value={sort} onChange={(e) => setSort(e.target.value as Sort)}>
            {sorts.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
          </select>
        </label>
      </div>

      <ErrorMessage message={products.error} />
      <div className="stk-table" ref={listRef} onKeyDown={onListKey}>
        <div className="stk-head" aria-hidden>
          <span>Produto</span><span>Estoque</span><span>Próxima validade</span><span className="num">Preço</span><span className="num">Em estoque</span><span />
        </div>
        {products.loading && !products.data ? <Loading /> : rows.length === 0 ? (
          <Empty>{term ? `Nenhum produto encontrado para “${term}”.`
            : situation === 'all' && (counts.inactive ?? 0) > 0
              ? 'Nenhum produto ativo ainda. Os produtos da tabela da ANVISA ficam em “Inativos” até a primeira nota de entrada lançada em Compras.'
              : 'Nenhum produto nesta situação.'}</Empty>
        ) : rows.map((row) => {
          const margin = row.salePrice > 0 && row.averageCost > 0 ? ((row.salePrice - row.averageCost) / row.salePrice) * 100 : null
          const sub = [row.activeIngredient, row.barcode || row.sku].filter(Boolean).join(' · ')
          return (
            <button key={row.id} type="button" className={`stk-row${!row.active ? ' inactive' : ''}`} onClick={() => setDetailId(row.id)}>
              <span className="stk-product">
                <span className="stk-name" title={row.name}>{row.name}</span>
                <span className="stk-sub">
                  {row.controlList && <em className="stk-tag control">{controlLabel(row.controlList)}</em>}
                  {!row.active && <em className="stk-tag">Inativo</em>}
                  <span title={sub}>{sub}</span>
                </span>
              </span>
              <span className="stk-stock">
                <span className="stk-stock-line">
                  <strong className={row.availableQuantity <= row.minimumStock && row.lotCount > 0 ? 'low' : ''}>{number(row.availableQuantity)}</strong>
                  <small>mín. {row.minimumStock}</small>
                </span>
                <Level quantity={row.availableQuantity} minimum={row.minimumStock} />
                {row.expiredQuantity > 0 && <small className="stk-expired">{row.expiredQuantity} vencido{row.expiredQuantity > 1 ? 's' : ''}</small>}
              </span>
              <Expiry value={row.nextExpiration} alertDays={row.alertDaysBeforeExpiry ?? 15} />
              <span className="stk-money num">
                {money(row.salePrice)}
                <small className={margin !== null && margin < 15 ? 'bad' : ''}>{margin === null ? 'sem custo' : `margem ${percent(margin)}`}</small>
              </span>
              <span className="stk-money num">
                {money(row.stockValue)}
                <small>{row.averageCost ? `custo ${money(row.averageCost)}` : '—'}</small>
              </span>
              <ChevronRight className="stk-chevron" size={17} />
            </button>
          )
        })}
      </div>
      {rows.length < total && (
        <div className="stk-more">
          <span>Mostrando {number(rows.length)} de {number(total)}</span>
          <button type="button" className="stk-btn ghost" onClick={() => setPages(pages + 1)} disabled={products.loading}>Mostrar mais {PAGE}</button>
        </div>
      )}

      <ProductForm
        open={formOpen}
        product={editing}
        categories={categories.data ?? []}
        onClose={() => setFormOpen(false)}
        onSaved={(saved) => { setFormOpen(false); reload(); if (editing) setDetailId(saved.id) }}
      />
      {detailId && (
        <ProductDetail
          id={detailId}
          onClose={() => setDetailId(null)}
          onEdit={(product) => { setEditing(product); setDetailId(null); setFormOpen(true) }}
          onChanged={reload}
        />
      )}
    </div>
  )
}

const lotActions: Array<{ type: LotAction; label: string; icon: typeof Pencil; danger?: boolean }> = [
  { type: 'adjustment', label: 'Ajustar quantidade', icon: SlidersHorizontal },
  { type: 'loss', label: 'Registrar perda', icon: MinusCircle },
  { type: 'edit', label: 'Editar lote', icon: Pencil },
  { type: 'discard', label: 'Descartar lote', icon: Trash2, danger: true }
]

/** Painel lateral do produto: números principais, lotes em ordem de validade e movimentações. */
export const ProductDetail = ({ id, onClose, onEdit, onChanged }: { id: string; onClose: () => void; onEdit?: (product: Row) => void; onChanged: () => void }) => {
  const product = useApi(() => productsApi.get(id), [id])
  const movements = useApi(() => movementsApi.list({ productId: id, limit: 100 }), [id])
  const [tab, setTab] = useState<'lots' | 'movements'>('lots')
  const [showEmpty, setShowEmpty] = useState(false)
  const [action, setAction] = useState<{ lot: Row; type: LotAction } | null>(null)
  const p = product.data
  const reload = () => { void product.reload(); void movements.reload(); onChanged() }
  const allLots: Row[] = p?.lots ?? []
  const lots = allLots.filter((lot) => showEmpty || (lot.quantity > 0 && lot.status !== 'discarded'))
  const hiddenLots = allLots.length - allLots.filter((lot) => lot.quantity > 0 && lot.status !== 'discarded').length
  const biggest = Math.max(1, ...lots.map((lot) => lot.quantity))
  const panelRef = useRef<HTMLElement>(null)

  // Esc fecha o painel (quando nenhuma janela está aberta por cima).
  useEffect(() => {
    const onKey = (event: globalThis.KeyboardEvent) => { if (event.key === 'Escape' && !action) onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [action, onClose])
  useEffect(() => { panelRef.current?.focus() }, [])

  const margin = p && p.salePrice > 0 && p.averageCost > 0 ? ((p.salePrice - p.averageCost) / p.salePrice) * 100 : null

  return (
    <div className="stk-drawer-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <aside className="stk-drawer" role="dialog" aria-modal="true" aria-label={p?.name ?? 'Produto'} tabIndex={-1} ref={panelRef}>
        <header className="stk-drawer-head">
          <div>
            <h2>{p?.name ?? 'Carregando…'}</h2>
            {p && (
              <p className="stk-drawer-sub">
                {[p.activeIngredient, p.concentration, p.categoryName].filter(Boolean).join(' · ')}
                {p.barcode && <span className="stk-code">EAN {p.barcode}</span>}
              </p>
            )}
            {p && (p.controlList || p.requiresPrescription || !p.active) && (
              <p className="stk-drawer-tags">
                {p.controlList && <em className="stk-tag control">{controlLabel(p.controlList)}</em>}
                {!p.controlList && p.requiresPrescription && <em className="stk-tag">Sob prescrição</em>}
                {!p.active && <em className="stk-tag">Inativo</em>}
              </p>
            )}
          </div>
          <button type="button" className="stk-close" onClick={onClose} aria-label="Fechar (Esc)"><X size={19} /></button>
        </header>

        <ErrorMessage message={product.error} />
        {!p ? <Loading /> : (
          <div className="stk-drawer-body">
            <dl className="stk-facts">
              <div>
                <dt>Estoque válido</dt>
                <dd><strong className={p.availableQuantity <= p.minimumStock ? 'low' : ''}>{number(p.availableQuantity)}</strong> un.</dd>
                <Level quantity={p.availableQuantity} minimum={p.minimumStock} />
                <small>mínimo {p.minimumStock}{p.expiredQuantity > 0 ? ` · ${p.expiredQuantity} vencido(s)` : ''}</small>
              </div>
              <div>
                <dt>Preço de venda</dt>
                <dd><strong>{money(p.salePrice)}</strong></dd>
                <small className={margin !== null && margin < 15 ? 'bad' : ''}>{margin === null ? 'sem custo' : `margem ${percent(margin)}`}{p.pmc ? ` · PMC ${money(p.pmc)}` : ''}</small>
              </div>
              <div>
                <dt>Custo médio</dt>
                <dd><strong>{money(p.averageCost)}</strong></dd>
                <small>último {money(p.lastCost)}</small>
              </div>
              <div>
                <dt>Valor em estoque</dt>
                <dd><strong>{money(p.stockValue)}</strong></dd>
                <small>{p.lotCount} lote{p.lotCount === 1 ? '' : 's'} com saldo</small>
              </div>
            </dl>

            <div className="stk-drawer-actions">
              {onEdit && <button type="button" className="stk-btn ghost" onClick={() => onEdit(p)}><Pencil size={15} />Editar cadastro</button>}
            </div>

            <div className="stk-segment" role="tablist">
              <button type="button" role="tab" aria-selected={tab === 'lots'} className={tab === 'lots' ? 'active' : ''} onClick={() => setTab('lots')}>Lotes <span>{lots.length}</span></button>
              <button type="button" role="tab" aria-selected={tab === 'movements'} className={tab === 'movements' ? 'active' : ''} onClick={() => setTab('movements')}>Movimentações</button>
            </div>

            {tab === 'lots' && (
              <>
                <p className="stk-note">Em ordem de validade: a venda sempre tira primeiro do lote que vence antes.</p>
                {lots.length === 0 ? <Empty>Nenhum lote com saldo.</Empty> : (
                  <ul className="stk-lots">
                    {lots.map((lot) => {
                      const days = daysUntil(lot.expirationDate)
                      const tone = lot.status === 'discarded' ? 'gone' : days < 0 ? 'red' : days <= (p.alertDaysBeforeExpiry ?? 15) ? 'red' : days <= 60 ? 'amber' : ''
                      return (
                        <li key={lot.id} className={`stk-lot ${tone}`}>
                          <div className="stk-lot-id">
                            <strong>{lot.lotNumber}</strong>
                            <small>{lot.supplierName ?? lot.supplierLegalName ?? 'Sem fornecedor'}</small>
                          </div>
                          <div className="stk-lot-exp">
                            <span>{date(lot.expirationDate)}</span>
                            <small>{lot.status === 'discarded' ? 'descartado' : relative(days)}</small>
                          </div>
                          <div className="stk-lot-qty">
                            <span className="stk-lot-bar"><span style={{ width: `${(lot.quantity / biggest) * 100}%` }} /></span>
                            <strong>{lot.quantity}</strong>
                          </div>
                          <div className="stk-lot-cost">{money(lot.unitCost)}<small>por un.</small></div>
                          <div className="stk-lot-tools">
                            {lot.status !== 'discarded' && lotActions.map((a) => (
                              <button key={a.type} type="button" className={a.danger ? 'danger' : ''} title={a.label} aria-label={`${a.label} ${lot.lotNumber}`}
                                onClick={() => setAction({ lot, type: a.type })} disabled={a.type === 'loss' && lot.quantity === 0}>
                                <a.icon size={15} strokeWidth={1.7} />
                              </button>
                            ))}
                          </div>
                        </li>
                      )
                    })}
                  </ul>
                )}
                {hiddenLots > 0 && (
                  <button type="button" className="stk-link" onClick={() => setShowEmpty(!showEmpty)}>
                    {showEmpty ? 'Esconder lotes zerados e descartados' : `Mostrar ${hiddenLots} lote${hiddenLots === 1 ? '' : 's'} zerado${hiddenLots === 1 ? '' : 's'} ou descartado${hiddenLots === 1 ? '' : 's'}`}
                  </button>
                )}
              </>
            )}

            {tab === 'movements' && (movements.loading ? <Loading /> : (movements.data ?? []).length === 0 ? <Empty>Sem movimentações.</Empty> : (
              <ul className="stk-moves">
                {(movements.data ?? []).map((m) => (
                  <li key={m.id}>
                    <span className={`stk-delta ${m.quantityDelta < 0 ? 'out' : 'in'}`}>{m.quantityDelta > 0 ? '+' : '−'}{Math.abs(m.quantityDelta)}</span>
                    <span className="stk-move-main">
                      <strong>{movementLabels[m.type]}</strong>
                      <small>{[m.reason, `lote ${m.lotNumber}`].filter(Boolean).join(' · ')}</small>
                    </span>
                    <span className="stk-move-side">
                      <span>saldo {m.balanceAfter}</span>
                      <small>{dateTime(m.movedAt)}</small>
                    </span>
                  </li>
                ))}
              </ul>
            ))}
          </div>
        )}
        <LotActionModal open={Boolean(action)} lot={action?.lot ?? null} action={action?.type ?? 'adjustment'} onClose={() => setAction(null)} onSaved={() => { setAction(null); reload() }} />
      </aside>
    </div>
  )
}

export default Products
