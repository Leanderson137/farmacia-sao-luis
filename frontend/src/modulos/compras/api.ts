import { api } from '@/comum/api/cliente'
import type { FornecedorFiltro, FornecedorRequest, NotaEntradaFiltro, NotaEntradaRequest, PedidoCompraFiltro, PedidoCompraRequest } from './tipos'

export const notasApi = {
  listar: (filtro: NotaEntradaFiltro = {}) => api.get('/purchases/receipts', { filtro }),
  buscar: (id: string) => api.get('/purchases/receipts/{id}', { caminho: { id } }),
  lancar: (dados: NotaEntradaRequest) => api.post('/purchases/receipts', dados),
  estornar: (id: string, reason: string) => api.post('/purchases/receipts/{id}/cancel', { reason }, { caminho: { id } })
}

export const pedidosApi = {
  listar: (filtro: PedidoCompraFiltro = {}) => api.get('/purchases/orders', { filtro }),
  buscar: (id: string) => api.get('/purchases/orders/{id}', { caminho: { id } }),
  cadastrar: (dados: PedidoCompraRequest) => api.post('/purchases/orders', dados),
  atualizar: (id: string, dados: PedidoCompraRequest) => api.put('/purchases/orders/{id}', dados, { caminho: { id } }),
  enviar: (id: string) => api.acionar('/purchases/orders/{id}/send', { caminho: { id } }),
  cancelar: (id: string) => api.acionar('/purchases/orders/{id}/cancel', { caminho: { id } })
}

export const fornecedoresApi = {
  listar: (filtro: FornecedorFiltro = {}) => api.get('/suppliers', { filtro }),
  cadastrar: (dados: FornecedorRequest) => api.post('/suppliers', dados),
  atualizar: (id: string, dados: FornecedorRequest) => api.put('/suppliers/{id}', dados, { caminho: { id } })
}
