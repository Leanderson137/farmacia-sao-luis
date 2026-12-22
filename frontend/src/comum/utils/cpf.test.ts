import { describe, expect, it } from 'vitest'
import { formatarCpf, cpfValido, normalizarCpf } from './cpf'

describe('CPF', () => {
  it('formata enquanto a pessoa digita', () => {
    expect(formatarCpf('529')).toBe('529')
    expect(formatarCpf('5299822')).toBe('529.982.2')
    expect(formatarCpf('52998224725')).toBe('529.982.247-25')
    expect(formatarCpf('5299822472599')).toBe('529.982.247-25')
  })

  it('confere os dígitos verificadores', () => {
    expect(cpfValido('529.982.247-25')).toBe(true)
    expect(cpfValido('529.982.247-24')).toBe(false)
    expect(cpfValido('111.111.111-11')).toBe(false)
    expect(cpfValido('123')).toBe(false)
  })

  it('guarda só os números', () => {
    expect(normalizarCpf('529.982.247-25')).toBe('52998224725')
  })
})
