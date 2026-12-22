import { api } from '@/comum/api/cliente'
import { normalizarCpf } from '@/comum/utils/cpf'
import type { ClienteRequest } from './tipos'

export const clientesApi = {
  /** null quando o CPF não tem cadastro. */
  buscarPorCpf: async (cpf: string) => (await api.get('/customers/lookup/{cpf}', { caminho: { cpf: normalizarCpf(cpf) } })).customer,
  cadastrar: (dados: ClienteRequest) => api.post('/customers', dados)
}
