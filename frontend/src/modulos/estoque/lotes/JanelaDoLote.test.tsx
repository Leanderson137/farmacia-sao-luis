import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { movimentacoesApi } from '../api'
import { JanelaDoLote } from './JanelaDoLote'

const lote = { id: 'l1', lotNumber: 'L1', expirationDate: '2099-01-01', quantity: 12, unitCost: 3.5 }

describe('Janela do lote', () => {
  beforeEach(() => { vi.spyOn(movimentacoesApi, 'registrar').mockResolvedValue({ id: 'm1', quantityDelta: -3, balanceAfter: 9 }) })
  afterEach(() => { vi.restoreAllMocks() })

  it('no ajuste envia o novo saldo, sem o campo de quantidade da perda', async () => {
    const user = userEvent.setup()
    const onSaved = vi.fn()
    render(<JanelaDoLote lot={lote} action="adjustment" onClose={vi.fn()} onSaved={onSaved} />)
    const saldo = screen.getByLabelText(/Novo saldo do lote/)
    await user.clear(saldo)
    await user.type(saldo, '9')
    expect(screen.getByText('Diferença registrada: -3')).toBeInTheDocument()
    await user.type(screen.getByLabelText('Motivo do ajuste *'), 'Contagem')
    await user.click(screen.getByRole('button', { name: 'Confirmar' }))
    await waitFor(() => expect(onSaved).toHaveBeenCalled())
    expect(movimentacoesApi.registrar).toHaveBeenCalledWith({ lotId: 'l1', type: 'adjustment', newQuantity: '9', reason: 'Contagem' })
  })

  it('na perda envia a quantidade e o motivo', async () => {
    const user = userEvent.setup()
    render(<JanelaDoLote lot={lote} action="loss" onClose={vi.fn()} onSaved={vi.fn()} />)
    await user.type(screen.getByLabelText('Quantidade *'), '2')
    await user.click(screen.getByRole('button', { name: 'Confirmar' }))
    await waitFor(() => expect(movimentacoesApi.registrar).toHaveBeenCalledWith({ lotId: 'l1', type: 'loss', quantity: '2', lossReason: 'avaria', reason: '' }))
  })
})
