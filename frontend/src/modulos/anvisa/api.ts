import { api } from '@/comum/api/cliente'
import type { CadastroEmMassaRequest, CatalogoResponse } from './tipos'

export const catalogoApi = {
  situacao: () => api.get('/catalog/status'),
  importar: (arquivo: File, icmsRate: string) =>
    api.enviarArquivo('/catalog/import', arquivo, { filtro: { fileName: arquivo.name, icmsRate } }),
  pesquisar: (q: string) => api.get('/catalog/search', { filtro: { q } }),
  /** null quando o código não está na tabela. */
  buscarPorEan: (ean: string): Promise<CatalogoResponse | null> => api.get('/catalog/ean/{ean}', { caminho: { ean } }),
  cadastrarTodos: (dados: CadastroEmMassaRequest) => api.post('/catalog/register-all', dados),
  /** Preço Fábrica por produto (id do produto → preço). */
  precosFabrica: () => api.get('/catalog/factory-prices')
}
