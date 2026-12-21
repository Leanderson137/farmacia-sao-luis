import { useEffect, useId, useRef, useState, type KeyboardEvent } from 'react'
import { productsApi, type Row } from '@/services/adminApi'

const labelOf = (product: Row): string =>
  `${product.name}${product.barcode ? ` · ${product.barcode}` : ''}`

/**
 * Campo de produto com busca no servidor (nome, princípio ativo ou código de barras).
 * Aceita o leitor de código de barras: bipar e Enter seleciona o produto exato.
 */
const ProductPicker = ({ value, onChange, label, placeholder = 'Buscar produto ou bipar código', size = 'sm', includeInactive = false }: {
  value: string
  onChange: (productId: string, product: Row | null) => void
  /** Nome já conhecido do produto selecionado (evita buscar de novo). */
  label?: string
  placeholder?: string
  size?: 'sm' | 'md'
  /** A nota de entrada aceita produtos inativos: a entrada ativa o produto. */
  includeInactive?: boolean
}) => {
  const listId = useId()
  const [text, setText] = useState(label ?? '')
  const [options, setOptions] = useState<Row[]>([])
  const [open, setOpen] = useState(false)
  const [highlight, setHighlight] = useState(0)
  const selectedLabel = useRef(label ?? '')
  const inputRef = useRef<HTMLInputElement>(null)
  // A lista é posicionada na tela (position: fixed) para não ser cortada por tabelas e modais.
  const [box, setBox] = useState<{ top: number; left: number; width: number } | null>(null)

  // Mostra o nome do produto já escolhido (por exemplo, itens vindos de um pedido).
  useEffect(() => {
    if (!value) { if (selectedLabel.current) { selectedLabel.current = ''; setText('') } return }
    if (label) { selectedLabel.current = label; setText(label); return }
    let active = true
    productsApi.get(value).then((product) => {
      if (active) { selectedLabel.current = labelOf(product); setText(labelOf(product)) }
    }).catch(() => undefined)
    return () => { active = false }
  }, [value, label])

  useEffect(() => {
    const term = text.trim()
    if (!open || term.length < 2 || term === selectedLabel.current) { setOptions([]); return }
    let active = true
    const timer = setTimeout(() => {
      productsApi.list({ search: term, limit: 20, sort: 'stock', active: includeInactive ? 'all' : undefined })
        .then((rows) => {
          if (!active) return
          const rect = inputRef.current?.getBoundingClientRect()
          if (rect) setBox({ top: rect.bottom + 4, left: rect.left, width: Math.max(rect.width, 380) })
          setOptions(rows)
          setHighlight(0)
        })
        .catch(() => undefined)
    }, 220)
    return () => { active = false; clearTimeout(timer) }
  }, [text, open, includeInactive])

  const choose = (product: Row) => {
    selectedLabel.current = labelOf(product)
    setText(labelOf(product))
    setOpen(false)
    setOptions([])
    onChange(product.id, product)
  }

  const onKeyDown = async (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown') { event.preventDefault(); setHighlight((h) => Math.min(h + 1, options.length - 1)) }
    if (event.key === 'ArrowUp') { event.preventDefault(); setHighlight((h) => Math.max(h - 1, 0)) }
    if (event.key === 'Escape') setOpen(false)
    if (event.key !== 'Enter') return
    event.preventDefault()
    const term = text.trim()
    if (/^\d{6,14}$/.test(term)) {
      const { product } = await productsApi.byBarcode(term)
      if (product) { choose(product); return }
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
          setText(event.target.value)
          setOpen(true)
          if (!event.target.value.trim() && value) { selectedLabel.current = ''; onChange('', null) }
        }}
        onKeyDown={(event) => void onKeyDown(event)}
      />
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

export default ProductPicker
