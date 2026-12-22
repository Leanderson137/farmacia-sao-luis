import { describe, expect, it } from 'vitest'
import { umaContaReceber } from '@/comum/testes/exemplos'
import { agruparRecebimentos } from './recebimentos'

describe('próximos recebimentos', () => {
  it('junta as vendas do mesmo dia e da mesma forma, da mais próxima à mais distante', () => {
    expect(agruparRecebimentos([
      umaContaReceber({ dueDate: '2027-01-10', method: 'credito', openAmount: 50 }),
      umaContaReceber({ openAmount: 10 }), umaContaReceber({ openAmount: 5.5 }), umaContaReceber({ method: null, openAmount: 1 })
    ])).toEqual([
      { dueDate: '2026-12-22', method: 'pix', count: 2, total: 15.5 },
      { dueDate: '2026-12-22', method: 'outro', count: 1, total: 1 },
      { dueDate: '2027-01-10', method: 'credito', count: 1, total: 50 }
    ])
  })
})
