import { api } from '@/comum/api/cliente'
import type { LivroFiltro, ReceitaFiltro } from './tipos'

export const controladosApi = {
  livro: (filtro: LivroFiltro = {}) => api.get('/controlled/ledger', { filtro }),
  receitas: (filtro: ReceitaFiltro = {}) => api.get('/controlled/prescriptions', { filtro }),
  saldos: () => api.get('/controlled/balances')
}
