import { type KeyboardEvent, useRef, useState } from 'react'
import { Download, Plus, Search, X } from 'lucide-react'
import { createPortal } from 'react-dom'
import { Carregando, MensagemDeErro, Vazio } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { useValorAtrasado } from '@/comum/hooks/useValorAtrasado'
import { baixarCsv } from '@/comum/utils/csv'
import { formatarDinheiroCurto, formatarNumero } from '@/comum/utils/formato'
import { FormularioDeProduto, type ProdutoDetalheResponse, produtosApi } from '@/modulos/produtos'
import { FiltroPorSituacao } from './FiltroPorSituacao'
import { type Ordenacao, ordenacaoPadrao, ordenacoes, type SituacaoDoEstoque } from './filtros'
import { LinhaDoProduto } from './LinhaDoProduto'
import { PainelDoProduto } from './PainelDoProduto'

const POR_PAGINA = 100

/** Produtos e lotes. "header" é o lugar no cabeçalho da tela onde os botões desta aba aparecem, ao lado do título. */
export const AbaProdutos = ({ header }: { header: HTMLElement | null }) => {
  const [search, setSearch] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [situation, setSituation] = useState<SituacaoDoEstoque>('all')
  const [sort, setSort] = useState<Ordenacao>('stock')
  const [pages, setPages] = useState(1)
  const categories = useConsulta(() => produtosApi.categorias())
  const listRef = useRef<HTMLDivElement>(null)

  // A busca vai para o servidor (são milhares de produtos com a tabela da ANVISA), quando a pessoa para de digitar.
  const term = useValorAtrasado(search.trim(), 250)

  // Mudar qualquer filtro volta para o começo da lista.
  const changeSearch = (value: string) => { setSearch(value); setPages(1) }
  const chooseSituation = (value: SituacaoDoEstoque) => { setSituation(value); setSort(ordenacaoPadrao[value] ?? 'stock'); setPages(1) }

  const filters = {
    search: term || undefined, categoryId: categoryId || undefined,
    situation: situation === 'all' ? undefined : situation
  }
  const products = useConsulta(() => produtosApi.listar({ ...filters, limit: POR_PAGINA * pages, sort }), [term, categoryId, situation, sort, pages])
  const summary = useConsulta(() => produtosApi.resumo(filters), [term, categoryId, situation])
  const overview = useConsulta(() => produtosApi.situacoes({ search: term || undefined, categoryId: categoryId || undefined }), [term, categoryId])

  const [editing, setEditing] = useState<ProdutoDetalheResponse | 'novo' | null>(null)
  const [detailId, setDetailId] = useState<string | null>(null)

  const rows = products.data ?? []
  const total = summary.data?.count ?? rows.length
  const reload = () => { void products.reload(); void summary.reload(); void overview.reload() }

  const exportacao = useAcao()
  const exportCsv = () => exportacao.run(async () => baixarCsv('estoque.csv', [
    { key: 'name', label: 'Produto' }, { key: 'categoryName', label: 'Categoria' }, { key: 'barcode', label: 'EAN' },
    { key: 'availableQuantity', label: 'Estoque válido' }, { key: 'minimumStock', label: 'Mínimo' }, { key: 'expiredQuantity', label: 'Vencido' },
    { key: 'averageCost', label: 'Custo médio' }, { key: 'salePrice', label: 'Preço' }, { key: 'stockValue', label: 'Valor em estoque' },
    { key: 'nextExpiration', label: 'Próxima validade' }, { key: 'controlList', label: 'Controle' }
  ], await produtosApi.listar({ ...filters, sort, limit: 'all' })))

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
    if (event.key === 'Escape') changeSearch('')
  }

  const counts = overview.data
  const actions = (
    <div className="stk-actions">
      <button type="button" className="stk-btn ghost" onClick={() => void exportCsv()} disabled={exportacao.busy} title="Exportar a lista filtrada em CSV"><Download size={16} />Exportar</button>
      <button type="button" className="stk-btn primary" onClick={() => setEditing('novo')}><Plus size={16} />Novo produto</button>
    </div>
  )

  return (
    <div className="stk">
      <div className="stk-toolbar">
        <label className="stk-search">
          <Search size={17} strokeWidth={1.7} />
          <input value={search} onChange={(e) => changeSearch(e.target.value)} onKeyDown={onSearchKey}
            placeholder="Buscar por nome, princípio ativo ou código de barras" aria-label="Buscar produto" />
          {search && <button type="button" onClick={() => changeSearch('')} aria-label="Limpar busca"><X size={15} /></button>}
        </label>
        <select className="stk-select" value={categoryId} onChange={(e) => { setCategoryId(e.target.value); setPages(1) }} aria-label="Categoria">
          <option value="">Todas as categorias</option>
          {(categories.data ?? []).map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
        </select>
        {header ? createPortal(actions, header) : actions}
      </div>

      <FiltroPorSituacao value={situation} counts={overview.data} onChange={chooseSituation} />

      <div className="stk-summary">
        <p>
          <strong>{formatarNumero(total)}</strong> {total === 1 ? 'produto' : 'produtos'}
          <span className="stk-sep" /> <strong>{formatarNumero(summary.data?.units ?? 0)}</strong> unidades válidas
          <span className="stk-sep" /> <strong>{formatarDinheiroCurto(summary.data?.value ?? 0)}</strong> a custo
        </p>
        <label className="stk-sort">Ordenar por
          <select value={sort} onChange={(e) => { setSort(e.target.value as Ordenacao); setPages(1) }}>
            {ordenacoes.map((s) => <option key={s.value} value={s.value}>{s.label}</option>)}
          </select>
        </label>
      </div>

      <MensagemDeErro message={exportacao.error || products.error || summary.error || overview.error || categories.error} />
      <div className="stk-table" ref={listRef} onKeyDown={onListKey}>
        <div className="stk-head" aria-hidden>
          <span>Produto</span><span>Estoque</span><span>Próxima validade</span><span className="num">Preço</span><span className="num">Em estoque</span><span />
        </div>
        {!products.data ? products.loading && <Carregando /> : rows.length === 0 ? (
          <Vazio>{term ? `Nenhum produto encontrado para “${term}”.`
            : situation === 'all' && (counts?.inactive ?? 0) > 0
              ? 'Nenhum produto ativo ainda. Os produtos da tabela da ANVISA ficam em “Inativos” até a primeira nota de entrada lançada em Compras.'
              : 'Nenhum produto nesta situação.'}</Vazio>
        ) : rows.map((row) => <LinhaDoProduto key={row.id} row={row} onOpen={setDetailId} />)}
      </div>
      {rows.length < total && (
        <div className="stk-more">
          <span>Mostrando {formatarNumero(rows.length)} de {formatarNumero(total)}</span>
          <button type="button" className="stk-btn ghost" onClick={() => setPages(pages + 1)} disabled={products.loading}>Mostrar mais {POR_PAGINA}</button>
        </div>
      )}

      {editing && (
        <FormularioDeProduto
          product={editing === 'novo' ? null : editing}
          categories={categories.data ?? []}
          onClose={() => setEditing(null)}
          onSaved={(saved) => { setEditing(null); reload(); if (editing !== 'novo') setDetailId(saved.id) }}
        />
      )}
      {detailId && (
        <PainelDoProduto
          id={detailId}
          onClose={() => setDetailId(null)}
          onEdit={(product) => { setEditing(product); setDetailId(null) }}
          onChanged={reload}
        />
      )}
    </div>
  )
}
