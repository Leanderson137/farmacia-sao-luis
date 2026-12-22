import { api } from '@/comum/api/cliente'
import type { ProdutoFiltro, ProdutoRequest } from './tipos'

export const produtosApi = {
  listar: (filtro: ProdutoFiltro = {}) => api.get('/products', { filtro }),
  /** Quantidade, unidades e valor dos produtos filtrados. */
  resumo: (filtro: ProdutoFiltro = {}) => api.get('/products/summary', { filtro }),
  /** Quantos produtos há em cada situação (abaixo do mínimo, vencidos…). */
  situacoes: (filtro: ProdutoFiltro = {}) => api.get('/products/overview', { filtro }),
  buscar: (id: string) => api.get('/products/{id}', { caminho: { id } }),
  buscarPorCodigo: (code: string) => api.get('/products/barcode/{code}', { caminho: { code } }),
  cadastrar: (dados: ProdutoRequest) => api.post('/products', dados),
  atualizar: (id: string, dados: ProdutoRequest) => api.put('/products/{id}', dados, { caminho: { id } }),
  categorias: () => api.get('/categories')
}
