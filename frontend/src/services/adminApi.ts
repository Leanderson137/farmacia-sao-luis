import api from '@/services/api'

/* eslint-disable @typescript-eslint/no-explicit-any */
export type Row = Record<string, any>

const qs = (params: Record<string, string | number | boolean | undefined | null>): string => {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
  }
  const text = search.toString()
  return text ? `?${text}` : ''
}

type Params = Record<string, string | number | boolean | undefined | null>

export const productsApi = {
  list: (params: Params = {}) => api.get<Row[]>(`/products${qs(params)}`),
  summary: (params: Params = {}) => api.get<{ count: number; units: number; value: number }>(`/products/summary${qs(params)}`),
  overview: (params: Params = {}) => api.get<Record<string, number>>(`/products/overview${qs(params)}`),
  get: (id: string) => api.get<Row>(`/products/${id}`),
  byBarcode: (code: string) => api.get<{ product: Row | null }>(`/products/barcode/${encodeURIComponent(code)}`),
  create: (data: Row) => api.post<Row, Row>('/products', data),
  update: (id: string, data: Row) => api.put<Row, Row>(`/products/${id}`, data),
  categories: () => api.get<Array<{ id: string; name: string }>>('/categories')
}

export const lotsApi = {
  update: (id: string, data: Row) => api.put<Row, Row>(`/lots/${id}`, data),
  discard: (id: string, data: Row) => api.post<Row, Row>(`/lots/${id}/discard`, data)
}

export const movementsApi = {
  list: (params: Params = {}) => api.get<Row[]>(`/movements${qs(params)}`),
  create: (data: Row) => api.post<Row, Row>('/movements', data)
}

export const alertsApi = {
  list: (params: Params = {}) => api.get<Row[]>(`/alerts${qs(params)}`),
  seenAll: () => api.patch<Row, Row>('/alerts/seen/all', {})
}

export const salesApi = {
  create: (data: Row) => api.post<Row, Row>('/sales', data),
  list: (params: Params = {}) => api.get<Row[]>(`/sales${qs(params)}`),
  receipt: (saleNumber: number | string) => api.get<Row>(`/sales/${saleNumber}/receipt`),
  createReturn: (saleId: string, data: Row) => api.post<Row, Row>(`/sales/${saleId}/returns`, data)
}

export const campaignsApi = {
  active: () => api.get<Row[]>('/campaigns/active'),
  list: () => api.get<Row[]>('/campaigns'),
  save: (id: string | null, data: Row) => id ? api.put<Row, Row>(`/campaigns/${id}`, data) : api.post<Row, Row>('/campaigns', data),
  remove: (id: string) => api.delete<{ message: string }>(`/campaigns/${id}`)
}

export const customersApi = {
  findByCpf: async (cpf: string) => (await api.get<{ customer: Row | null }>(`/customers/lookup/${cpf.replace(/\D/g, '')}`)).customer,
  create: (data: Row) => api.post<Row, Row>('/customers', data)
}

export const suppliersApi = {
  list: (params: Params = {}) => api.get<Row[]>(`/suppliers${qs(params)}`),
  create: (data: Row) => api.post<Row, Row>('/suppliers', data),
  update: (id: string, data: Row) => api.put<Row, Row>(`/suppliers/${id}`, data)
}

export const purchasesApi = {
  orders: (params: Params = {}) => api.get<Row[]>(`/purchases/orders${qs(params)}`),
  order: (id: string) => api.get<Row>(`/purchases/orders/${id}`),
  saveOrder: (id: string | null, data: Row) =>
    id ? api.put<Row, Row>(`/purchases/orders/${id}`, data) : api.post<Row, Row>('/purchases/orders', data),
  sendOrder: (id: string) => api.post<Row, Row>(`/purchases/orders/${id}/send`, {}),
  cancelOrder: (id: string) => api.post<Row, Row>(`/purchases/orders/${id}/cancel`, {}),
  receipts: (params: Params = {}) => api.get<Row[]>(`/purchases/receipts${qs(params)}`),
  receipt: (id: string) => api.get<Row>(`/purchases/receipts/${id}`),
  createReceipt: (data: Row) => api.post<Row, Row>('/purchases/receipts', data),
  cancelReceipt: (id: string, data: Row) => api.post<Row, Row>(`/purchases/receipts/${id}/cancel`, data)
}

export const inventoryApi = {
  list: () => api.get<Row[]>('/inventory'),
  get: (id: string) => api.get<Row>(`/inventory/${id}`),
  create: (data: Row) => api.post<Row, Row>('/inventory', data),
  saveCounts: (id: string, data: Row) => api.put<Row, Row>(`/inventory/${id}/counts`, data),
  close: (id: string, data: Row) => api.post<Row, Row>(`/inventory/${id}/close`, data),
  cancel: (id: string) => api.post<Row, Row>(`/inventory/${id}/cancel`, {})
}

export const financeApi = {
  accounts: () => api.get<Row[]>('/finance/accounts'),
  createAccount: (data: Row) => api.post<Row, Row>('/finance/accounts', data),
  chart: () => api.get<Row[]>('/finance/chart-of-accounts'),
  createChart: (data: Row) => api.post<Row, Row>('/finance/chart-of-accounts', data),
  payables: (params: Params = {}) => api.get<Row[]>(`/finance/payables${qs(params)}`),
  createPayable: (data: Row) => api.post<Row, Row>('/finance/payables', data),
  payPayable: (id: string, data: Row) => api.post<Row, Row>(`/finance/payables/${id}/pay`, data),
  cancelPayable: (id: string, data: Row) => api.post<Row, Row>(`/finance/payables/${id}/cancel`, data),
  receivables: (params: Params = {}) => api.get<Row[]>(`/finance/receivables${qs(params)}`),
  createReceivable: (data: Row) => api.post<Row, Row>('/finance/receivables', data),
  receive: (id: string, data: Row) => api.post<Row, Row>(`/finance/receivables/${id}/receive`, data),
  receiveMany: (data: Row) => api.post<Row, Row>('/finance/receivables/receive-many', data),
  transactions: (params: Params = {}) => api.get<Row[]>(`/finance/transactions${qs(params)}`),
  createTransaction: (data: Row) => api.post<Row, Row>('/finance/transactions', data),
  paymentSettings: () => api.get<Row[]>('/finance/payment-settings'),
  savePaymentSettings: (data: Row) => api.put<Row[], Row>('/finance/payment-settings', data),
  cashFlow: (params: Params = {}) => api.get<Row>(`/finance/cash-flow${qs(params)}`),
  dre: (params: Params = {}) => api.get<Row>(`/finance/dre${qs(params)}`),
  recurring: () => api.get<Row>('/finance/recurring'),
  createRecurring: (data: Row) => api.post<Row, Row>('/finance/recurring', data),
  updateRecurring: (id: string, data: Row) => api.put<Row, Row>(`/finance/recurring/${id}`, data),
  setRecurringActive: (id: string, active: boolean) => api.post<Row, Row>(`/finance/recurring/${id}/active`, { active }),
  deleteRecurring: (id: string) => api.delete<Row>(`/finance/recurring/${id}`),
  adjustPayable: (id: string, data: Row) => api.patch<Row, Row>(`/finance/payables/${id}`, data)
}

export const reportsApi = {
  abc: (params: Params = {}) => api.get<Row>(`/reports/abc${qs(params)}`),
  turnover: (params: Params = {}) => api.get<Row>(`/reports/turnover${qs(params)}`),
  stockValuation: () => api.get<Row>('/reports/stock-valuation'),
  salesByDay: (params: Params = {}) => api.get<Row>(`/reports/sales-by-day${qs(params)}`),
  losses: (params: Params = {}) => api.get<Row>(`/reports/losses${qs(params)}`),
  expiring: (params: Params = {}) => api.get<Row[]>(`/reports/expiring${qs(params)}`)
}

export const controlledApi = {
  ledger: (params: Params = {}) => api.get<Row>(`/controlled/ledger${qs(params)}`),
  balances: () => api.get<Row[]>('/controlled/balances'),
  prescriptions: (params: Params = {}) => api.get<Row[]>(`/controlled/prescriptions${qs(params)}`)
}

export const settingsApi = {
  company: () => api.get<Row>('/settings/company'),
  saveCompany: (data: Row) => api.put<Row, Row>('/settings/company', data),
  fiscalDocuments: (params: Params = {}) => api.get<Row>(`/settings/fiscal-documents${qs(params)}`)
}

export const catalogApi = {
  status: () => api.get<Row>('/catalog/status'),
  importFile: (file: File, icmsRate: string) =>
    api.upload<Row>(`/catalog/import${qs({ fileName: file.name, icmsRate })}`, file),
  search: (q: string) => api.get<Row[]>(`/catalog/search${qs({ q })}`),
  byEan: (ean: string) => api.get<Row | null>(`/catalog/ean/${encodeURIComponent(ean)}`),
  registerAll: (data: Row) => api.post<Row, Row>('/catalog/register-all', data),
  factoryPrices: () => api.get<Record<string, { pf: number; icmsRate: number }>>('/catalog/factory-prices')
}

export const auditApi = {
  list: (params: Params = {}) => api.get<Row[]>(`/audit${qs(params)}`)
}

/** Gera e baixa um CSV (separador ;) a partir de linhas e colunas. */
export const downloadCsv = (filename: string, columns: Array<{ key: string; label: string }>, rows: Row[]): void => {
  const escape = (value: unknown): string => {
    const text = value === null || value === undefined ? '' : typeof value === 'number' ? String(value).replace('.', ',') : String(value)
    return /[;"\n]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text
  }
  const lines = [columns.map((column) => escape(column.label)).join(';')]
  for (const row of rows) lines.push(columns.map((column) => escape(row[column.key])).join(';'))
  const blob = new Blob([`﻿${lines.join('\n')}`], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}
