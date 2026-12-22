import { describe, expect, it } from 'vitest'
import { formatarData, formatarCnpj, formatarDinheiro, lerDecimal } from './formato'
import { somarDias } from './datas'

describe('formatação', () => {
  it('mostra dinheiro em reais', () => {
    expect(formatarDinheiro(1234.5).replace(/\s/g, ' ')).toBe('R$ 1.234,50')
    expect(formatarDinheiro(null).replace(/\s/g, ' ')).toBe('R$ 0,00')
  })

  it('mostra a data sem mudar o dia por causa do fuso', () => {
    expect(formatarData('2027-03-01')).toBe('01/03/2027')
    expect(formatarData(null)).toBe('—')
  })

  it('soma dias atravessando o mês e o ano', () => {
    expect(somarDias('2027-01-31', 1)).toBe('2027-02-01')
    expect(somarDias('2027-12-31', 1)).toBe('2028-01-01')
    expect(somarDias('2027-03-01', -1)).toBe('2027-02-28')
  })

  it('entende valores digitados no formato brasileiro ou com ponto', () => {
    expect(lerDecimal('1.234,56')).toBe(1234.56)
    expect(lerDecimal('12.5')).toBe(12.5)
    expect(lerDecimal('')).toBe(0)
    expect(lerDecimal('abc')).toBe(0)
  })

  it('formata o CNPJ só quando tem 14 números', () => {
    expect(formatarCnpj('11222333000181')).toBe('11.222.333/0001-81')
    expect(formatarCnpj('123')).toBe('123')
  })
})
