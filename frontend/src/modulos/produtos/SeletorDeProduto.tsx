import { useEffect, useId, useRef, useState, type KeyboardEvent } from 'react'
import { mensagemDoErro } from '@/comum/utils/erros'
import { produtosApi } from './api'
import type { ProdutoResponse } from './tipos'

const nomeComCodigo = (product: ProdutoResponse): string =>
  `${product.name}${product.barcode ? ` · ${product.barcode}` : ''}`

/**
 * Campo de produto com busca no servidor (nome, princípio ativo ou código de barras).
 * Aceita o leitor de código de barras: bipar e Enter seleciona o produto exato.
 */
export const SeletorDeProduto = ({ value, onChange, label, placeholder = 'Buscar produto ou bipar código', size = 'sm', includeInactive = false }: {
  value: string
  onChange: (productId: string, product: ProdutoResponse | null) => void
  /** Nome já conhecido do produto selecionado (evita buscar de novo). */
  label?: string
  placeholder?: string
  size?: 'sm' | 'md'
  /** A nota de entrada aceita produtos inativos: a entrada ativa o produto. */
  includeInactive?: boolean
}) => {
  const listId = useId()
  /** O que a pessoa está digitando; null mostra o nome do produto escolhido. */
  const [typed, setTyped] = useState<string | null>(null)
  const [chosen, setChosen] = useState<{ id: string; name: string } | null>(null)
  const [found, setFound] = useState<ProdutoResponse[]>([])
  const [open, setOpen] = useState(false)
  const [highlight, setHighlight] = useState(0)
  const [error, setError] = useState('')
  const inputRef = useRef<HTMLInputElement>(null)
  // A lista é posicionada na tela (position: fixed) para não ser cortada por tabelas e modais.
  const [box, setBox] = useState<{ top: number; left: number; width: number } | null>(null)

  const knownName = label ?? (chosen?.id === value ? chosen.name : undefined)
  const text = typed ?? (value ? knownName ?? '' : '')

  // Descobre o nome do produto já escolhido (por exemplo, itens vindos de um pedido).
  useEffect(() => {
    if (!value || knownName !== undefined) return
    let active = true
    produtosApi.buscar(value).then((product) => { if (active) setChosen({ id: value, name: nomeComCodigo(product) }) })
      .catch((erro: unknown) => { if (active) setError(mensagemDoErro(erro)) })
    return () => { active = false }
  }, [value, knownName])

  const term = typed?.trim() ?? ''
  const searching = open && term.length >= 2
  useEffect(() => {
    if (!searching) return
    let active = true
    const timer = setTimeout(() => {
      produtosApi.listar({ search: term, limit: 20, sort: 'stock', active: includeInactive ? 'all' : undefined })
        .then((products) => {
          if (!active) return
          const rect = inputRef.current?.getBoundingClientRect()
          if (rect) setBox({ top: rect.bottom + 4, left: rect.left, width: Math.max(rect.width, 380) })
          setError('')
          setFound(products)
          setHighlight(0)
        })
        .catch((erro: unknown) => { if (active) setError(mensagemDoErro(erro)) })
    }, 220)
    return () => { active = false; clearTimeout(timer) }
  }, [term, searching, includeInactive])
  const options = searching ? found : []

  const choose = (product: ProdutoResponse) => {
    setChosen({ id: product.id, name: nomeComCodigo(product) })
    setTyped(null)
    setOpen(false)
    setFound([])
    setError('')
    onChange(product.id, product)
  }

  const onKeyDown = async (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown') { event.preventDefault(); setHighlight((h) => Math.min(h + 1, options.length - 1)) }
    if (event.key === 'ArrowUp') { event.preventDefault(); setHighlight((h) => Math.max(h - 1, 0)) }
    if (event.key === 'Escape') setOpen(false)
    if (event.key !== 'Enter') return
    event.preventDefault()
    if (/^\d{6,14}$/.test(term)) {
      try {
        const { product } = await produtosApi.buscarPorCodigo(term)
        if (product) { choose(product); return }
      } catch (erro) {
        setError(mensagemDoErro(erro))
        return
      }
    }
    if (options[highlight]) choose(options[highlight])
  }

  return (
    <div className="product-picker">
      <input
        ref={inputRef}
        className={`form-control${size === 'sm' ? ' form-control-sm' : ''}${value ? '' : ' border-warning-subtle'}`}
        role="combobox"
        aria-expanded={open && options.length > 0}
        aria-controls={listId}
        aria-autocomplete="list"
        value={text}
        placeholder={placeholder}
        onFocus={() => setOpen(true)}
        onBlur={() => setTimeout(() => setOpen(false), 150)}
        onChange={(event) => {
          setTyped(event.target.value)
          setOpen(true)
          if (!event.target.value.trim() && value) { setTyped(null); onChange('', null) }
        }}
        onKeyDown={(event) => void onKeyDown(event)}
      />
      {error && <small className="text-danger" role="alert">{error}</small>}
      {open && options.length > 0 && box && (
        <ul className="product-picker-list" id={listId} role="listbox" style={{ top: box.top, left: box.left, width: box.width }}>
          {options.map((product, index) => (
            <li key={product.id} role="option" aria-selected={index === highlight}>
              <button type="button" className={index === highlight ? 'active' : ''} onMouseDown={(event) => event.preventDefault()} onClick={() => choose(product)}>
                <span>{product.name}</span>
                <small>{product.barcode ?? product.sku} · estoque {product.availableQuantity}{!product.active && ' · inativo, fica ativo com a entrada'}</small>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
