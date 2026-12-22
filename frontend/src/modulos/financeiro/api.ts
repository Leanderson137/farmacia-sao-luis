import { api } from '@/comum/api/cliente'
import type {
  AjusteRequest, ContaFinanceiraRequest, ContaPagarFiltro, ContaPagarRequest, ContaReceberFiltro, ContaReceberRequest, GastoFixoRequest,
  LancamentoFiltro, LancamentoRequest, PagamentoRequest, Periodo, PlanoDeContasRequest, RecebimentoEmLoteRequest, RecebimentoRequest,
  TaxasRequest
} from './tipos'

export const contasApi = {
  listar: () => api.get('/finance/accounts'),
  cadastrar: (dados: ContaFinanceiraRequest) => api.post('/finance/accounts', dados)
}

export const planoDeContasApi = {
  listar: () => api.get('/finance/chart-of-accounts'),
  cadastrar: (dados: PlanoDeContasRequest) => api.post('/finance/chart-of-accounts', dados)
}

export const contasPagarApi = {
  listar: (filtro: ContaPagarFiltro = {}) => api.get('/finance/payables', { filtro }),
  cadastrar: (dados: ContaPagarRequest) => api.post('/finance/payables', dados),
  ajustar: (id: string, dados: AjusteRequest) => api.patch('/finance/payables/{id}', dados, { caminho: { id } }),
  pagar: (id: string, dados: PagamentoRequest) => api.post('/finance/payables/{id}/pay', dados, { caminho: { id } }),
  cancelar: (id: string, reason: string) => api.post('/finance/payables/{id}/cancel', { reason }, { caminho: { id } })
}

export const contasReceberApi = {
  listar: (filtro: ContaReceberFiltro = {}) => api.get('/finance/receivables', { filtro }),
  cadastrar: (dados: ContaReceberRequest) => api.post('/finance/receivables', dados),
  receber: (id: string, dados: RecebimentoRequest) => api.post('/finance/receivables/{id}/receive', dados, { caminho: { id } }),
  receberVarias: (dados: RecebimentoEmLoteRequest) => api.post('/finance/receivables/receive-many', dados)
}

export const gastosFixosApi = {
  listar: () => api.get('/finance/recurring'),
  cadastrar: (dados: GastoFixoRequest) => api.post('/finance/recurring', dados),
  atualizar: (id: string, dados: GastoFixoRequest) => api.put('/finance/recurring/{id}', dados, { caminho: { id } }),
  ativar: (id: string, active: boolean) => api.post('/finance/recurring/{id}/active', { active }, { caminho: { id } }),
  excluir: (id: string) => api.delete('/finance/recurring/{id}', { caminho: { id } })
}

export const lancamentosApi = {
  listar: (filtro: LancamentoFiltro = {}) => api.get('/finance/transactions', { filtro }),
  cadastrar: (dados: LancamentoRequest) => api.post('/finance/transactions', dados)
}

export const taxasApi = {
  listar: () => api.get('/finance/payment-settings'),
  atualizar: (dados: TaxasRequest) => api.put('/finance/payment-settings', dados)
}

export const fluxoDeCaixaApi = { buscar: (filtro: Periodo) => api.get('/finance/cash-flow', { filtro }) }

export const dreApi = { buscar: (filtro: Periodo) => api.get('/finance/dre', { filtro }) }
