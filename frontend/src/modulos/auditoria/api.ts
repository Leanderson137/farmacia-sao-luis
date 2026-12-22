import { api } from '@/comum/api/cliente'
import type { AuditoriaFiltro } from './tipos'

export const auditoriaApi = {
  listar: (filtro: AuditoriaFiltro = {}) => api.get('/audit', { filtro })
}
