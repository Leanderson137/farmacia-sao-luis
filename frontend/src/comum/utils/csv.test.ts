import { describe, expect, it } from 'vitest'
import { montarCsv } from './csv'

describe('CSV', () => {
  it('usa ponto e vírgula, vírgula nos decimais e aspas só onde precisa', () => {
    const linhas = [{ name: 'Dipirona; 500mg', price: 8.9, stock: null }, { name: 'Gaze "P"', price: 2, stock: 3 }]
    expect(montarCsv([{ key: 'name', label: 'Produto' }, { key: 'price', label: 'Preço' }, { key: 'stock', label: 'Estoque' }], linhas))
      .toBe('\uFEFFProduto;Preço;Estoque\n"Dipirona; 500mg";8,9;\n"Gaze ""P""";2;3')
  })
})
