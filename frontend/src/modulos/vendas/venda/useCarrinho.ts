import { useState } from 'react'
import type { ProdutoResponse } from '@/modulos/produtos'
import type { ItemDoCarrinho } from './calculos'

/** Os itens da venda. Nenhuma quantidade passa do estoque válido; quando passaria, "avisar" recebe o motivo. */
export const useCarrinho = (avisar: (mensagem: string) => void) => {
  const [lines, setLines] = useState<ItemDoCarrinho[]>([])
  const [selectedId, setSelectedId] = useState<string | null>(null)

  const quantityOf = (id: string): number => lines.find((l) => l.product.id === id)?.quantity ?? 0

  const add = (product: ProdutoResponse, quantity: number) => {
    if (!product.active) {
      avisar(`${product.name} está inativo: ainda não teve entrada de estoque. Lance a nota de entrada em Compras.`)
      return
    }
    const available = product.availableQuantity - quantityOf(product.id)
    if (available <= 0) {
      avisar(`${product.name}: só há ${product.availableQuantity} unidade(s) válidas em estoque.`)
      return
    }
    const added = Math.min(quantity, available)
    if (added < quantity) avisar(`${product.name}: só havia ${available} unidade(s) disponíveis; lancei ${added}.`)
    setLines((current) => current.some((l) => l.product.id === product.id)
      ? current.map((l) => l.product.id === product.id ? { ...l, quantity: l.quantity + added } : l)
      : [...current, { product, quantity: added, discountPercent: 0 }])
    setSelectedId(product.id)
  }

  const setQuantity = (id: string, quantity: number) =>
    setLines((current) => current.flatMap((l) => l.product.id !== id ? [l] : quantity <= 0 ? [] : [{ ...l, quantity: Math.min(quantity, l.product.availableQuantity) }]))

  const setDiscount = (id: string, discountPercent: number) =>
    setLines((current) => current.map((l) => l.product.id === id ? { ...l, discountPercent } : l))
  const clearDiscounts = () => setLines((current) => current.map((l) => ({ ...l, discountPercent: 0 })))

  /** Item que + / − / Delete alteram: o escolhido no carrinho ou, se nenhum, o último lançado. */
  const selected = lines.find((l) => l.product.id === selectedId) ?? lines.at(-1)

  const changeSelected = (delta: number | 'remove') => {
    if (!selected) return
    avisar('')
    if (delta === 'remove') {
      const index = lines.indexOf(selected)
      setQuantity(selected.product.id, 0)
      const neighbour = lines[index + 1] ?? lines[index - 1]
      setSelectedId(neighbour?.product.id ?? null)
      return
    }
    if (delta > 0 && selected.quantity >= selected.product.availableQuantity) {
      avisar(`${selected.product.name}: só há ${selected.product.availableQuantity} unidade(s) válidas em estoque.`)
      return
    }
    if (selected.quantity + delta <= 0) return
    setQuantity(selected.product.id, selected.quantity + delta)
  }

  const moveSelection = (delta: number) => {
    if (!selected) return
    setSelectedId(lines[Math.min(lines.length - 1, Math.max(0, lines.indexOf(selected) + delta))].product.id)
  }

  const removeProducts = (ids: string[]) => setLines((current) => current.filter((l) => !ids.includes(l.product.id)))
  /** Troca os dados dos produtos (preço, estoque) mantendo as quantidades. */
  const updateProducts = (products: ProdutoResponse[]) =>
    setLines((current) => current.map((l) => ({ ...l, product: products.find((p) => p.id === l.product.id) ?? l.product })))

  return {
    lines, selected, quantityOf, add, setQuantity, setDiscount, clearDiscounts, select: setSelectedId, changeSelected, moveSelection,
    removeProducts, updateProducts, clear: () => setLines([])
  }
}
