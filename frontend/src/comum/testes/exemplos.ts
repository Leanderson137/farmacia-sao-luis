import type { Esquemas } from '@/comum/api/contrato'

/** Respostas de exemplo da API para os testes. Como têm o tipo do contrato, param de compilar se a API mudar. */

export const umProduto = (dados: Partial<Esquemas['ProdutoResponse']> = {}): Esquemas['ProdutoResponse'] => ({
  id: 'p-dipirona', name: 'Dipirona 500mg 10 comp', activeIngredient: 'Dipirona', concentration: null, presentation: null, manufacturer: null,
  sku: 'FSL-1', barcode: '7891234567895', categoryId: 'c-analgesicos', categoryName: 'Analgésicos', unitOfMeasure: 'UN', lastCost: 3, salePrice: 8.9,
  pmc: null, minimumStock: 5, alertDaysBeforeExpiry: 15, anvisaRegistration: null, drugType: null, tarja: null, controlList: null,
  requiresPrescription: false, retainsPrescription: false, ncm: null, cest: null, taxOrigin: null, active: true,
  createdAt: '2026-12-01T12:00:00.000Z', updatedAt: '2026-12-01T12:00:00.000Z', availableQuantity: 30, expiredQuantity: 0, stockValue: 90,
  averageCost: 3, nextExpiration: '2099-01-01', lotCount: 1, ...dados
})

export const umaCampanha = (dados: Partial<Esquemas['CampanhaResponse']> = {}): Esquemas['CampanhaResponse'] => ({
  id: 'camp', name: 'Semana da saúde', discountPercent: 10, productId: 'p-dipirona', productName: 'Dipirona 500mg 10 comp', categoryId: null,
  categoryName: null, startsAt: '2020-01-01T00:00:00.000Z', endsAt: '2099-01-01T00:00:00.000Z', active: true,
  createdAt: '2026-12-01T12:00:00.000Z', updatedAt: '2026-12-01T12:00:00.000Z', ...dados
})

export const umaVendaRegistrada = (dados: Partial<Esquemas['VendaRegistradaResponse']> = {}): Esquemas['VendaRegistradaResponse'] => ({
  id: 'v1', saleNumber: 1, customerName: null, customerCpf: null, subtotal: 8.9, campaignDiscountTotal: 0, discountTotal: 0, total: 8.9,
  paymentMethod: 'dinheiro', cashReceived: 10, changeGiven: 1.1, soldAt: '2026-12-21T12:00:00.000Z', fiscalStatus: 'pending', ...dados
})

export const umaContaReceber = (dados: Partial<Esquemas['ContaReceberResponse']> = {}): Esquemas['ContaReceberResponse'] => ({
  id: 'r1', description: 'Venda 1', customerId: null, customerName: null, chartAccountId: 'c1', chartAccountName: 'Vendas', method: 'pix',
  competenceDate: '2026-12-21', dueDate: '2026-12-22', grossAmount: 10, feeAmount: 0, amount: 10, receivedAmount: 0, openAmount: 10, overdue: false,
  status: 'open', saleId: 'v1', saleNumber: '1', notes: null, createdAt: '2026-12-21T12:00:00.000Z', ...dados
})
