import { act, renderHook, waitFor } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { Aviso } from '@/comum/utils/erros'
import { useConsulta } from './useConsulta'

describe('useConsulta', () => {
  it('ignora a resposta atrasada de um filtro que já mudou', async () => {
    const respostas: Record<string, (valor: string) => void> = {}
    const buscar = (filtro: string) => new Promise<string>((resolve) => { respostas[filtro] = resolve })
    const { result, rerender } = renderHook(({ filtro }) => useConsulta(() => buscar(filtro), [filtro]), { initialProps: { filtro: 'antigo' } })
    rerender({ filtro: 'novo' })
    await act(async () => { respostas.novo('resultado novo') })
    await act(async () => { respostas.antigo('resultado antigo') })
    expect(result.current.data).toBe('resultado novo')
    expect(result.current.loading).toBe(false)
  })

  it('guarda o erro e carrega de novo quando pedem', async () => {
    const buscar = vi.fn().mockRejectedValueOnce(new Aviso('Servidor desligado')).mockResolvedValueOnce('ok')
    const { result } = renderHook(() => useConsulta(buscar))
    await waitFor(() => expect(result.current.error).toBe('Servidor desligado'))
    await act(() => result.current.reload())
    expect(result.current).toMatchObject({ data: 'ok', error: '' })
  })
})
