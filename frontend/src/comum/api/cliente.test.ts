import { afterEach, describe, expect, it, vi } from 'vitest'
import { api, endereco, ErroDaApi } from './cliente'

const responder = (status: number, corpo: unknown) =>
  vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response(JSON.stringify(corpo), { status }))

describe('cliente da API', () => {
  afterEach(() => { vi.restoreAllMocks() })

  it('monta o endereço com os trechos variáveis e só os filtros preenchidos', () => {
    expect(endereco('/products/{id}', { caminho: { id: 'a b' } })).toBe('/api/products/a%20b')
    expect(endereco('/products', { filtro: { search: 'dipirona 500', categoryId: '', active: undefined, limit: 40 } }))
      .toBe('/api/products?search=dipirona+500&limit=40')
  })

  it('envia o corpo em JSON e devolve a resposta', async () => {
    const chamada = responder(200, { message: 'ok' })
    await expect(api.post('/lots/{id}/discard', { lossReason: 'avaria' }, { caminho: { id: 'l1' } })).resolves.toEqual({ message: 'ok' })
    expect(chamada).toHaveBeenCalledWith('/api/lots/l1/discard', expect.objectContaining({ method: 'POST', body: '{"lossReason":"avaria"}' }))
  })

  it('mostra a mensagem que o servidor mandou', async () => {
    responder(409, { message: 'As campanhas mudaram.' })
    const erro = await api.get('/categories').catch((e: unknown) => e)
    expect(erro).toBeInstanceOf(ErroDaApi)
    expect(erro).toMatchObject({ message: 'As campanhas mudaram.', status: 409 })
  })

  it('explica quando o servidor está desligado', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'))
    await expect(api.get('/categories')).rejects.toThrow('Não foi possível falar com o servidor')
  })

  it('numa gravação sem resposta, pede para conferir antes de repetir', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'))
    await expect(api.post('/lots/{id}/discard', { lossReason: 'avaria' }, { caminho: { id: 'l1' } })).rejects.toThrow('confira se o registro já foi feito')
  })

  it('resposta que não é JSON vira um aviso em português', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response('<html>', { status: 200 }))
    await expect(api.get('/categories')).rejects.toThrow('O servidor respondeu algo que esta tela não entende')
  })
})
