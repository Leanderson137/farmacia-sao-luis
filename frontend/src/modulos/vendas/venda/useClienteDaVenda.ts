import { useState } from 'react'
import type { useAcao } from '@/comum/hooks/useAcao'
import { cpfValido, normalizarCpf } from '@/comum/utils/cpf'
import { clientesApi, type ClienteResponse } from '@/modulos/clientes'
import type { ModoDoCliente } from './etapas/etapas'

const clienteNovo = { name: '', phone: '' }

/** Com quem a venda segue: o cliente, null (sem CPF) ou undefined quando a pergunta ainda não foi respondida. */
type Resposta = ClienteResponse | null | undefined

/** A pergunta do cliente: procurar pelo CPF, cadastrar quem não tem cadastro ou seguir sem identificar. */
export const useClienteDaVenda = ({ run, setError }: Pick<ReturnType<typeof useAcao>, 'run' | 'setError'>) => {
  const [mode, setMode] = useState<ModoDoCliente>('cpf')
  const [cpf, setCpf] = useState('')
  const [customer, setCustomer] = useState<ClienteResponse | null>(null)
  const [newCustomer, setNewCustomer] = useState(clienteNovo)

  const trocar = () => { setCustomer(null); setCpf(''); setMode('cpf') }
  const semCliente = (): null => { trocar(); setNewCustomer(clienteNovo); return null }

  const procurar = async (): Promise<Resposta> => {
    if (!normalizarCpf(cpf)) return semCliente() // Enter com o CPF vazio = continuar sem CPF
    if (!cpfValido(cpf)) { setError('CPF inválido. Confira os números.'); return undefined }
    const found = await run(() => clientesApi.buscarPorCpf(cpf))
    if (found) setCustomer(found)
    else if (found === null) setMode('askRegister')
    return found ?? undefined
  }

  const cadastrar = async (): Promise<Resposta> => {
    if (!cpfValido(cpf)) { setError('CPF inválido. Confira os números.'); return undefined }
    if (!newCustomer.name.trim()) { setError('Informe o nome do cliente.'); return undefined }
    const created = await run(() => clientesApi.cadastrar({ name: newCustomer.name.trim(), cpf: normalizarCpf(cpf), phone: newCustomer.phone.trim() || undefined }))
    if (created) setCustomer(created)
    return created
  }

  /** Volta uma pergunta dentro da etapa. Devolve false quando não há para onde voltar. */
  const voltar = (): boolean => {
    if (customer || mode === 'cpf') return false
    setMode(mode === 'register' ? 'askRegister' : 'cpf')
    return true
  }

  return { customer, mode, setMode, cpf, setCpf, newCustomer, setNewCustomer, procurar, cadastrar, semCliente, trocar, voltar }
}
