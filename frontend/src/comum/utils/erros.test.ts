import { afterEach, describe, expect, it, vi } from 'vitest'
import { Aviso, mensagemDoErro } from './erros'

describe('mensagem de erro', () => {
  afterEach(() => { vi.restoreAllMocks() })

  it('mostra o aviso como veio', () => {
    expect(mensagemDoErro(new Aviso('Estoque insuficiente.'))).toBe('Estoque insuficiente.')
  })

  it('defeito do programa vira um texto geral, e o detalhe vai para o console', () => {
    const console = vi.spyOn(globalThis.console, 'error').mockImplementation(() => undefined)
    const defeito = new TypeError("Cannot read properties of undefined (reading 'x')")
    expect(mensagemDoErro(defeito, 'Não foi possível carregar os dados.')).toBe('Não foi possível carregar os dados.')
    expect(console).toHaveBeenCalledWith(defeito)
  })
})
