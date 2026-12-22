import { api } from '@/comum/api/cliente'
import type { CampanhaRequest, DevolucaoRequest, VendaFiltro, VendaRequest } from './tipos'

export const vendasApi = {
  registrar: (dados: VendaRequest) => api.post('/sales', dados),
  listar: (filtro: VendaFiltro = {}) => api.get('/sales', { filtro }),
  comprovante: (saleNumber: number | string) => api.get('/sales/{saleNumber}/receipt', { caminho: { saleNumber } }),
  devolver: (id: string, dados: DevolucaoRequest) => api.post('/sales/{id}/returns', dados, { caminho: { id } })
}

export const campanhasApi = {
  /** As que valem agora, para o PDV. */
  ativas: () => api.get('/campaigns/active'),
  listar: () => api.get('/campaigns'),
  cadastrar: (dados: CampanhaRequest) => api.post('/campaigns', dados),
  atualizar: (id: string, dados: CampanhaRequest) => api.put('/campaigns/{id}', dados, { caminho: { id } }),
  excluir: (id: string) => api.delete('/campaigns/{id}', { caminho: { id } })
}
