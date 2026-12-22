import { describe, expect, it } from 'vitest'
import { sugerirParcelas } from './parcelas'

describe('parcelas da nota de entrada', () => {
  it('divide sem perder centavos: a última fica com a sobra', () => {
    expect(sugerirParcelas(100, 3, '2026-12-21', 30)).toEqual([
      { dueDate: '2027-01-20', amount: '33,33' }, { dueDate: '2027-02-19', amount: '33,33' }, { dueDate: '2027-03-21', amount: '33,34' }
    ])
  })

  it('aceita a data de emissão apagada', () => {
    expect(sugerirParcelas(50, 1, '', 30)).toEqual([{ dueDate: '', amount: '50,00' }])
  })
})
