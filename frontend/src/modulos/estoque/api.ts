import { api } from '@/comum/api/cliente'
import type {
  AlertaFiltro, ContagemRequest, DescarteRequest, InventarioRequest, LoteRequest, MovimentacaoFiltro, MovimentacaoRequest
} from './tipos'

export const lotesApi = {
  atualizar: (id: string, dados: LoteRequest) => api.put('/lots/{id}', dados, { caminho: { id } }),
  descartar: (id: string, dados: DescarteRequest) => api.post('/lots/{id}/discard', dados, { caminho: { id } })
}

export const movimentacoesApi = {
  listar: (filtro: MovimentacaoFiltro = {}) => api.get('/movements', { filtro }),
  registrar: (dados: MovimentacaoRequest) => api.post('/movements', dados)
}

export const alertasApi = {
  listar: (filtro: AlertaFiltro = {}) => api.get('/alerts', { filtro }),
  marcarTodos: () => api.marcar('/alerts/seen/all')
}

export const inventarioApi = {
  listar: () => api.get('/inventory'),
  buscar: (id: string) => api.get('/inventory/{id}', { caminho: { id } }),
  abrir: (dados: InventarioRequest) => api.post('/inventory', dados),
  salvarContagem: (id: string, dados: ContagemRequest) => api.put('/inventory/{id}/counts', dados, { caminho: { id } }),
  encerrar: (id: string, zeroUncounted: boolean) => api.post('/inventory/{id}/close', { zeroUncounted }, { caminho: { id } }),
  cancelar: (id: string) => api.acionar('/inventory/{id}/cancel', { caminho: { id } })
}
