import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { backupsApi } from '../api'
import { AbaBackup } from './AbaBackup'

const settings = {
  folder: 'C:\\Backups', folderIsDefault: false, automatic: true, dailyTime: '12:00', keepCount: 30, hasPassword: false,
  lastAutomaticAt: null, lastStatus: null, lastMessage: null, nextAutomaticAt: '2099-01-01T15:00:00Z', tools: 'C:\\PostgreSQL\\18\\bin'
}
const arquivo = { name: 'farmacia-sao-luis_2026-12-21_19-47-40_manual.backup', size: 142_000, createdAt: '2026-12-21T22:47:40Z', kind: 'manual', isProtected: false }

describe('Tela de backup', () => {
  beforeEach(() => {
    vi.spyOn(backupsApi, 'listar').mockResolvedValue({ settings, files: [arquivo] })
    vi.spyOn(backupsApi, 'configurar')
    vi.spyOn(backupsApi, 'restaurar').mockResolvedValue({ message: 'Backup restaurado.' })
  })
  afterEach(() => { vi.restoreAllMocks() })

  it('avisa quando os backups estão sem senha', async () => {
    render(<AbaBackup />)
    expect(await screen.findByText(/Os backups estão sem senha/)).toBeInTheDocument()
  })

  it('só restaura depois de digitar RESTAURAR', async () => {
    const user = userEvent.setup()
    render(<AbaBackup />)
    await user.click(await screen.findByRole('button', { name: /Restaurar$/ }))
    const confirmar = screen.getByRole('button', { name: /Restaurar backup/ })
    expect(confirmar).toBeDisabled()

    await user.type(screen.getByLabelText('Para confirmar, digite RESTAURAR'), 'restaurar')
    expect(confirmar).toBeEnabled()
    await user.click(confirmar)
    await waitFor(() => expect(backupsApi.restaurar).toHaveBeenCalledWith(arquivo.name, { confirmation: 'RESTAURAR', password: null }))
    expect(await screen.findByText('Recarregar o sistema')).toBeInTheDocument()
  })

  it('não deixa salvar a senha se a confirmação for diferente', async () => {
    const user = userEvent.setup()
    render(<AbaBackup />)
    await user.type(await screen.findByLabelText(/^Senha dos backups/), 'segredo123')
    await user.type(screen.getByLabelText('Confirme a senha'), 'segredo124')
    await user.click(screen.getByRole('button', { name: 'Salvar configuração' }))
    expect(await screen.findByText('A confirmação não é igual à senha.')).toBeInTheDocument()
    expect(backupsApi.configurar).not.toHaveBeenCalled()
  })
})
