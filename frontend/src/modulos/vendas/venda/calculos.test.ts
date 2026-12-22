import { describe, expect, it } from 'vitest'
import { umaCampanha, umProduto } from '@/comum/testes/exemplos'
import { calcularItem, calcularTotais, campanhaDoProduto, lerBusca, valoresSugeridos } from './calculos'

const item = (salePrice: number, quantity: number, discountPercent = 0) => ({ product: umProduto({ salePrice }), quantity, discountPercent })

describe('cálculos da venda', () => {
  it('aplica a campanha por unidade, depois o desconto do item e por fim o da venda', () => {
    const calculado = calcularItem(item(8.9, 3, 10), [umaCampanha({ discountPercent: 10 })])
    expect(calculado).toMatchObject({ price: 890, gross: 2670, campaignDiscount: 267, itemDiscount: 240, net: 2163 })
    expect(calcularTotais([calculado], 5)).toEqual({ subtotal: 2670, campaignDiscount: 267, manualDiscount: 348, total: 2055 })
  })

  it('arredonda meio centavo para cima, como o servidor', () => {
    // 8,85 com 10% = 7,965, que vira 7,97
    expect(calcularItem(item(8.85, 1), [umaCampanha({ discountPercent: 10 })]).net).toBe(797)
    // 1,00 com 34,5% = 0,655 → 0,66
    expect(calcularItem(item(1, 1), [umaCampanha({ discountPercent: 34.5 })]).net).toBe(66)
  })

  it('escolhe o maior desconto e, no empate, a campanha do próprio produto', () => {
    const daCategoria = umaCampanha({ id: 'cat', productId: null, categoryId: 'c-analgesicos' })
    const doProduto = umaCampanha({ id: 'prod' })
    expect(campanhaDoProduto(umProduto(), [daCategoria, doProduto])?.id).toBe('prod')
    expect(campanhaDoProduto(umProduto(), [doProduto, { ...daCategoria, discountPercent: 20 }])?.id).toBe('cat')
    expect(campanhaDoProduto(umProduto({ id: 'outro', categoryId: 'outra' }), [daCategoria, doProduto])).toBeNull()
  })

  it('entende a quantidade digitada antes do produto', () => {
    expect(lerBusca(' 3*dipirona ')).toEqual({ quantity: 3, term: 'dipirona' })
    expect(lerBusca('0*dipirona')).toEqual({ quantity: 1, term: '0*dipirona' })
    expect(lerBusca('7891234567895')).toEqual({ quantity: 1, term: '7891234567895' })
  })

  it('sugere o valor exato e as notas redondas acima', () => {
    expect(valoresSugeridos(890)).toEqual([890, 1000, 2000, 5000])
    expect(valoresSugeridos(1000)).toEqual([1000, 2000, 5000, 10000])
    expect(valoresSugeridos(0)).toEqual([])
  })
})
