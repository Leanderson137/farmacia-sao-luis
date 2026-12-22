import { api } from '@/comum/api/cliente'
import type { Periodo } from './tipos'

export const relatoriosApi = {
  vendasPorDia: (filtro: Periodo) => api.get('/reports/sales-by-day', { filtro }),
  curvaAbc: (filtro: Periodo) => api.get('/reports/abc', { filtro }),
  giro: (filtro: Periodo) => api.get('/reports/turnover', { filtro }),
  valorDoEstoque: () => api.get('/reports/stock-valuation'),
  perdas: (filtro: Periodo) => api.get('/reports/losses', { filtro }),
  /** Lotes vencidos e a vencer nos próximos dias. */
  aVencer: (days: number) => api.get('/reports/expiring', { filtro: { days } })
}
