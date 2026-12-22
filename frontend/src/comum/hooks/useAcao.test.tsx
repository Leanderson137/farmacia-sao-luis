import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { Aviso } from '@/comum/utils/erros'
import { useAcao } from './useAcao'

describe('useAcao', () => {
  it('não envia de novo enquanto a primeira ação está no ar', async () => {
    let terminar: (valor: string) => void = () => undefined
    const salvar = vi.fn(() => new Promise<string>((resolve) => { terminar = resolve }))
    const { result } = renderHook(() => useAcao())
    let primeira: Promise<string | undefined> = Promise.resolve(undefined)
    let segunda: string | undefined = 'ainda não rodou'
    await act(async () => { primeira = result.current.run(salvar); segunda = await result.current.run(salvar) })
    expect(result.current.busy).toBe(true)
    expect(segunda).toBeUndefined()
    await act(async () => { terminar('salvo') })
    await expect(primeira).resolves.toBe('salvo')
    expect(salvar).toHaveBeenCalledTimes(1)
    expect(result.current.busy).toBe(false)
  })

  it('guarda o erro e libera para tentar de novo', async () => {
    const salvar = vi.fn().mockRejectedValueOnce(new Aviso('CNPJ repetido.')).mockResolvedValueOnce('ok')
    const { result } = renderHook(() => useAcao())
    await act(async () => { await result.current.run(salvar) })
    expect(result.current).toMatchObject({ busy: false, error: 'CNPJ repetido.' })
    await act(async () => { await result.current.run(salvar) })
    expect(result.current.error).toBe('')
  })
})
